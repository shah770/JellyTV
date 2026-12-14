package com.shah.jellytv.core.data

import android.content.Context
import android.net.Uri
import com.shah.jellytv.BuildConfig
import com.shah.jellytv.core.session.SessionManager
import com.shah.jellytv.core.session.SessionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.jellyfin.sdk.Jellyfin
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.HttpClientOptions
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.api.client.exception.InvalidContentException
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.client.exception.SecureConnectionException
import org.jellyfin.sdk.api.client.exception.TimeoutException
import org.jellyfin.sdk.api.client.extensions.authenticationApi
import org.jellyfin.sdk.api.client.extensions.systemApi
import org.jellyfin.sdk.createJellyfin
import org.jellyfin.sdk.model.ClientInfo
import org.jellyfin.sdk.model.api.AuthenticateUserByName
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlin.time.Duration.Companion.seconds

class JellyfinService(
    context: Context,
    private val sessionManager: SessionManager,
) {
    private val jellyfin: Jellyfin = createJellyfin {
        clientInfo = ClientInfo(name = "JellyTV", version = BuildConfig.VERSION_NAME)
        this.context = context
    }

    private var cachedApi: ApiClient? = null

    /** API-клиент для конкретного сервера (кэшируется). */
    fun api(serverUrl: String, token: String? = null): ApiClient {
        val cached = cachedApi
        if (cached != null &&
            cached.baseUrl == serverUrl &&
            (token == null || cached.accessToken == token)
        ) {
            return cached
        }
        val created = jellyfin.createApi(
            baseUrl = serverUrl,
            accessToken = token,
            httpClientOptions = HttpClientOptions(
                connectTimeout = 6.seconds,
                requestTimeout = 60.seconds,
                socketTimeout = 12.seconds,
            ),
        )
        cachedApi = created
        return created
    }

    data class ServerProbe(
        val serverUrl: String,
        val serverName: String,
        val version: String?,
        val responseTimeMs: Long,
    )

    /** Проверяет доступность сервера через публичную информацию о версии. */
    suspend fun checkAvailability(rawUrl: String): ServerProbe = withContext(Dispatchers.IO) {
        val url = normalizeServerUrl(rawUrl)
        withTimeout(12_000) {
            val start = System.nanoTime()
            val client = api(url)
            val info = client.systemApi.getPublicSystemInfo().content
            val elapsedMs = (System.nanoTime() - start) / 1_000_000

            if (!info.productName.isNullOrBlank() && info.productName != "Jellyfin Server") {
                throw IllegalArgumentException("По этому адресу отвечает не Jellyfin (${info.productName})")
            }
            if (info.version.isNullOrBlank()) {
                throw IllegalArgumentException("Сервер не вернул версию Jellyfin")
            }

            ServerProbe(
                serverUrl = url,
                serverName = info.serverName?.takeIf { it.isNotBlank() } ?: "Jellyfin",
                version = info.version,
                responseTimeMs = elapsedMs,
            )
        }
    }

    /** Вход по логину/паролю. При успехе сохраняет сессию. */
    suspend fun login(serverUrl: String, username: String, password: String): SessionState.LoggedIn =
        withContext(Dispatchers.IO) {
            val url = normalizeServerUrl(serverUrl)
            withTimeout(15_000) {
                val api = api(url)
                if (api.accessToken != null) api.update(accessToken = null)
                val auth = try {
                    api.authenticationApi
                        .authenticateUserByName(AuthenticateUserByName(username = username, pw = password))
                        .content
                } catch (e: InvalidStatusException) {
                    if (e.status == 400 || e.status == 401 || e.status == 403) {
                        throw IllegalArgumentException("Неверный логин или пароль")
                    }
                    throw e
                }
                val token = auth.accessToken ?: error("Сервер не вернул токен доступа")
                val user = auth.user ?: error("Сервер не вернул данные пользователя")
                api.update(accessToken = token)

                val session = SessionState.LoggedIn(
                    serverUrl = url,
                    token = token,
                    userId = user.id.toString(),
                    userName = user.name ?: username,
                    isDemo = false,
                )
                sessionManager.save(url, token, session.userId, session.userName, false)
                session
            }
        }

    companion object {
        fun normalizeServerUrl(raw: String): String {
            var url = raw.trim().trimEnd('/')
            require(url.isNotEmpty()) { "Введите адрес сервера" }
            if (!url.startsWith("http://", ignoreCase = true) &&
                !url.startsWith("https://", ignoreCase = true)
            ) {
                url = "http://$url"
            }
            val uri = Uri.parse(url)
            require((uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()) {
                "Некорректный адрес сервера"
            }
            return url
        }

        fun describeError(error: Throwable): String = when (error) {
            is CancellationException -> throw error
            is IllegalArgumentException -> error.message ?: "Некорректный адрес сервера"
            is TimeoutCancellationException,
            is SocketTimeoutException,
            is TimeoutException,
            -> "Сервер не отвечает (превышено время ожидания)"
            is UnknownHostException -> "Сервер не найден — проверьте адрес"
            is ConnectException -> "Не удалось подключиться — сервер выключен или порт закрыт"
            is SecureConnectionException,
            is SSLException,
            -> "Ошибка защищенного соединения (SSL)"
            is InvalidStatusException -> when (error.status) {
                401, 403 -> "Доступ запрещен (HTTP ${error.status})"
                404 -> "Jellyfin не найден по этому адресу (HTTP 404)"
                else -> "Ошибка сервера (HTTP ${error.status})"
            }
            is InvalidContentException -> "Сервер ответил в неожиданном формате — проверьте адрес и порт"
            is ApiClientException -> "Ошибка соединения с сервером — попробуйте ещё раз"
            else -> error.message?.takeIf { it.isNotBlank() } ?: "Не удалось подключиться к серверу"
        }
    }
}
