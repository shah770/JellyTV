# Правила для релизной сборки (minifyEnabled пока выключен)

# Jellyfin SDK / kotlinx.serialization
-keepattributes *Annotation*, InnerClasses, Signature
-keep class org.jellyfin.sdk.model.** { *; }
-dontwarn kotlinx.serialization.**
-dontwarn org.slf4j.**
-dontwarn io.ktor.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
