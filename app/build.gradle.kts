plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.shah.jellytv"
    compileSdk = 37
    compileSdkMinor = 0

    defaultConfig {
        applicationId = "com.shah.jellytv"
        minSdk = 24
        targetSdk = 36
        versionCode = (project.findProperty("appVersionCode") as? String)?.toIntOrNull() ?: 2
        versionName = (project.findProperty("appVersionName") as? String) ?: "0.2.0"
        buildConfigField(
            "String",
            "GITHUB_API_BASE_URL",
            "\"${(project.findProperty("githubApiBaseUrl") as? String) ?: "https://api.github.com"}\"",
        )
    }

    val signingKeystore = project.findProperty("signingKeystore") as? String
    if (signingKeystore != null) {
        signingConfigs.create("release") {
            storeFile = rootProject.file(signingKeystore)
            storePassword = project.findProperty("signingStorePassword") as? String
            keyAlias = project.findProperty("signingKeyAlias") as? String
            keyPassword = project.findProperty("signingKeyPassword") as? String
        }
    }

    buildTypes {
        release {
            if (signingKeystore != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Compose for TV
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.tv.foundation)

    // Навигация
    implementation(libs.androidx.navigation.compose)

    // Хранение сессии
    implementation(libs.androidx.datastore.preferences)

    // Плеер
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.ui)

    // Jellyfin API
    implementation(libs.jellyfin.core)
    implementation(libs.slf4j.api)
    implementation(libs.slf4j.simple)

    implementation(libs.okhttp)

    // Загрузка изображений
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // DI
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    implementation(libs.kotlinx.serialization.json)
}
