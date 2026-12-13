package com.shah.jellytv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme

/** Тёмная «кинотеатральная» тема с одним акцентом. */
object JellyTvColors {
    val Background = Color(0xFF0A0A0E)
    val Surface = Color(0xFF14141A)
    val SurfaceVariant = Color(0xFF1F1F28)
    val FocusSurface = Color(0xFF25313D)

    val Accent = Color(0xFF00A4DC)
    val AccentSoft = Color(0xFF5AC8FA)

    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9BA0A8)

    val ScrimTop = Color(0xCC0A0A0E)
    val FocusBorder = Color(0xFFF5F5F7)
}

private val DarkScheme = darkColorScheme(
    primary = JellyTvColors.Accent,
    onPrimary = Color.Black,
    secondary = JellyTvColors.AccentSoft,
    background = JellyTvColors.Background,
    onBackground = JellyTvColors.TextPrimary,
    surface = JellyTvColors.Surface,
    onSurface = JellyTvColors.TextPrimary,
    surfaceVariant = JellyTvColors.SurfaceVariant,
    onSurfaceVariant = JellyTvColors.TextSecondary,
)

private val MobileDarkScheme = androidx.compose.material3.darkColorScheme(
    primary = JellyTvColors.Accent,
    onPrimary = Color.Black,
    secondary = JellyTvColors.AccentSoft,
    background = JellyTvColors.Background,
    onBackground = JellyTvColors.TextPrimary,
    surface = JellyTvColors.Surface,
    onSurface = JellyTvColors.TextPrimary,
    surfaceVariant = JellyTvColors.SurfaceVariant,
    onSurfaceVariant = JellyTvColors.TextSecondary,
    outline = JellyTvColors.TextSecondary,
)

private val JellyTvTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
    ),
)

@Composable
fun JellyTvTheme(content: @Composable () -> Unit) {
    androidx.compose.material3.MaterialTheme(colorScheme = MobileDarkScheme) {
        MaterialTheme(
            colorScheme = DarkScheme,
            typography = JellyTvTypography,
            content = content,
        )
    }
}
