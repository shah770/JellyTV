package com.shah.jellytv.core.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.shah.jellytv.BuildConfig
import com.shah.jellytv.core.session.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data class UpToDate(val message: String, val isWarning: Boolean = false) : UpdateStatus

    data class Available(
        val version: String,
        val notes: String?,
        val apkName: String,
        val apkAssetApiUrl: String,
        val apkDownloadUrl: String,
    ) : UpdateStatus

    data class Downloading(val version: String, val progressPercent: Int?) : UpdateStatus
    data class ReadyToInstall(val version: String, val apkFile: File) : UpdateStatus
    data class Error(val message: String, val retryTarget: Available? = null) : UpdateStatus
}

/**
 * Проверяет GitHub Releases репозитория, скачивает APK и проверяет его подпись
 * перед передачей системному установщику. Для приватного репозитория
 * используется необязательный GitHub-токен из настроек.
 */
class AppUpdateManager(
    private val context: Context,
    private val sessionManager: SessionManager,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val currentVersionName: String get() = BuildConfig.VERSION_NAME
    val currentVersionCode: Int get() = BuildConfig.VERSION_CODE

    @Serializable
    private data class GitHubRelease(
        @SerialName("tag_name") val tagName: String,
        val name: String? = null,
        val body: String? = null,
        val assets: List<GitHubAsset> = emptyList(),
    )

    @Serializable
    private data class GitHubAsset(
        val id: Long,
        val name: String,
        val url: String,
        @SerialName("browser_download_url") val browserDownloadUrl: String,
    )

    suspend fun checkForUpdates(): UpdateStatus = withContext(Dispatchers.IO) {
        val token = sessionManager.currentGithubToken()
        val request = Request.Builder()
            .url("${BuildConfig.GITHUB_API_BASE_URL}/repos/$REPO_OWNER/$REPO_NAME/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "JellyTV-Android")
            .apply {
                if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
            }
            .build()

        try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 401 -> return@withContext UpdateStatus.Error(
                        "Неверный GitHub-токен (HTTP 401)",
                    )

                    response.code == 404 -> return@withContext UpdateStatus.UpToDate(
                        message = if (token.isNullOrBlank()) {
                            "Опубликованные релизы не найдены. Для приватного репозитория укажите GitHub-токен."
                        } else {
                            "В репозитории пока нет опубликованных релизов"
                        },
                        isWarning = true,
                    )

                    !response.isSuccessful -> return@withContext UpdateStatus.Error(
                        "GitHub ответил ошибкой (HTTP ${response.code})",
                    )
                }

                val release = json.decodeFromString<GitHubRelease>(response.body.string())
                val version = release.tagName.trim().removePrefix("v").removePrefix("V")
                val asset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

                if (!isNewerVersion(release.tagName, BuildConfig.VERSION_NAME)) {
                    return@withContext UpdateStatus.UpToDate(
                        "У вас последняя версия (${BuildConfig.VERSION_NAME})",
                    )
                }
                if (asset == null) {
                    return@withContext UpdateStatus.Error(
                        "В релизе ${release.tagName} нет APK-файла для установки",
                    )
                }

                UpdateStatus.Available(
                    version = version,
                    notes = release.body?.takeIf { it.isNotBlank() } ?: release.name,
                    apkName = asset.name,
                    apkAssetApiUrl = asset.url,
                    apkDownloadUrl = asset.browserDownloadUrl,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UpdateStatus.Error(e.message?.takeIf { it.isNotBlank() } ?: "Не удалось проверить обновления")
        }
    }

    suspend fun downloadApk(
        update: UpdateStatus.Available,
        onProgress: (Int?) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val token = sessionManager.currentGithubToken()
        val useApi = !token.isNullOrBlank()
        val request = Request.Builder()
            .url(if (useApi) update.apkAssetApiUrl else update.apkDownloadUrl)
            .header("User-Agent", "JellyTV-Android")
            .apply {
                if (useApi) {
                    header("Authorization", "Bearer $token")
                    header("Accept", "application/octet-stream")
                    header("X-GitHub-Api-Version", "2022-11-28")
                }
            }
            .build()

        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(dir, "jellytv-${update.version}.apk")
        if (outFile.exists()) outFile.delete()

        executeApkDownload(request).use { response ->
            if (!response.isSuccessful) {
                throw IOException("Ошибка скачивания APK (HTTP ${response.code})")
            }
            val body = response.body
            val total = body.contentLength()
            var downloaded = 0L
            var lastPercent = -1

            outFile.outputStream().use { output ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        } else {
                            onProgress(null)
                        }
                    }
                }
            }
        }

        try {
            verifyApk(outFile)
        } catch (e: Throwable) {
            outFile.delete()
            throw e
        }
        outFile
    }

    private fun executeApkDownload(initial: Request): okhttp3.Response {
        val noRedirectClient = client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        var request = initial
        var redirects = 0
        while (true) {
            val response = noRedirectClient.newCall(request).execute()
            if (response.code !in REDIRECT_CODES) return response
            val location = response.header("Location")
            val code = response.code
            response.close()
            if (location.isNullOrBlank() || ++redirects > MAX_REDIRECTS) {
                throw IOException("Ошибка перенаправления при скачивании (HTTP $code)")
            }
            request = Request.Builder()
                .url(location)
                .header("User-Agent", "JellyTV-Android")
                .build()
        }
    }

    fun canRequestInstalls(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun unknownSourcesSettingsIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        )

    fun installApkIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun verifyApk(file: File) {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = context.packageManager.getPackageArchiveInfo(file.absolutePath, flags)
            ?: throw IllegalArgumentException("Скачанный файл не является корректным APK")

        if (archiveInfo.packageName != context.packageName) {
            throw IllegalArgumentException("APK предназначен для другого приложения (${archiveInfo.packageName})")
        }

        val installedInfo = context.packageManager.getPackageInfo(context.packageName, flags)
        val archiveCerts = archiveInfo.signingCertificatesSha256()
        val installedCerts = installedInfo.signingCertificatesSha256()
        if (archiveCerts.isEmpty() || archiveCerts != installedCerts) {
            throw IllegalArgumentException(
                "Подпись APK не совпадает с установленной версией — обновление удалило бы данные входа. Установка отменена.",
            )
        }
    }

    private fun PackageInfo.signingCertificatesSha256(): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            signatures
        }
        val digest = MessageDigest.getInstance("SHA-256")
        return sigs.orEmpty().map { sig ->
            digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    companion object {
        const val REPO_OWNER = "shah770"
        const val REPO_NAME = "JellyTV"
        private const val MAX_REDIRECTS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val remote = versionNumbers(remoteTag)
            val current = versionNumbers(currentVersion)
            if (remote.isEmpty() || current.isEmpty()) {
                return remoteTag.trimStart('v', 'V') != currentVersion.trimStart('v', 'V')
            }
            val maxLen = maxOf(remote.size, current.size)
            for (i in 0 until maxLen) {
                val r = remote.getOrElse(i) { 0 }
                val c = current.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        private fun versionNumbers(value: String): List<Int> =
            Regex("\\d+").findAll(value).mapNotNull { it.value.toIntOrNull() }.toList()
    }
}
