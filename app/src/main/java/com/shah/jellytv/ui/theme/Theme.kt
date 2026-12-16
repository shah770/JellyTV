package com.shah.jellytv.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme

/**
 * Палитра JellyTV: почти чёрный фон, серые поверхности, один голубой акцент.
 * Голубой — только для активной навигации, индикаторов и мелких акцентов.
 */
object JellyTvColors {
    val Background = Color(0xFF090B10)
    val Surface = Color(0xFF171A21)
    val SurfaceElevated = Color(0xFF20232C)
    val Accent = Color(0xFF00A4DC)
    val AccentSoft = Color(0xFF7CCBF0)
    val TextPrimary = Color(0xFFF4F5F7)
    val TextSecondary = Color(0xFFA5AAB5)
    val Divider = Color(0xFF30343D)
    val Black = Color(0xFF000000)

    // Состояния поверхностей и фокуса — общие для всех экранов.
    val FocusSurface = Color(0xFF20232C)
    val FocusBorder = TextPrimary

    // Служебные поверхности для градиентов и скримов.
    val ScrimTop = Background.copy(alpha = 0.85f)
    val ScrimBottom = Background.copy(alpha = 0.92f)

    // Обратная совместимость для экранов, которые ещё не переведены на токены.
    val SurfaceVariant = SurfaceElevated

    /** Градиент снизу поверх бэкдропов: из прозрачного в фон. */
    fun bottomScrim(heightFraction: Float = 1f) = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.Transparent,
            (1f - heightFraction * 0.55f).coerceIn(0f, 1f) to Background.copy(alpha = 0.25f),
            (1f - heightFraction * 0.25f).coerceIn(0f, 1f) to Background.copy(alpha = 0.75f),
            1.0f to ScrimBottom,
        ),
    )

    /** Затемнение слева для читаемости текста на широком баннере. */
    val leftScrim: Brush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to Background.copy(alpha = 0.92f),
            0.4f to Background.copy(alpha = 0.55f),
            0.75f to Background.copy(alpha = 0.15f),
            1.0f to Color.Transparent,
        ),
    )
}

/**
 * Единые размеры и ритм интерфейса. Компоненты не должны
 * дублировать эти значения литералами.
 */
object JellyTvTokens {
    object Spacing {
        val xs: Dp = 4.dp
        val sm: Dp = 8.dp
        val md: Dp = 12.dp
        val lg: Dp = 16.dp
        val xl: Dp = 24.dp
        val xxl: Dp = 32.dp
        val xxxl: Dp = 48.dp

        /** Базовый боковой отступ контента от края экрана. */
        val screenEdge: Dp = 64.dp
    }

    object Radius {
        val card: Dp = 10.dp
        val image: Dp = 8.dp
        val button: Dp = 8.dp
        val chip: Dp = 20.dp
    }

    /** Карточки контента: компактные, одинаковой высоты внутри ленты. */
    object Cards {
        val posterWidth: Dp = 140.dp
        val posterHeight: Dp = 210.dp // 2:3
        val wideWidth: Dp = 280.dp
        val wideHeight: Dp = 158.dp // 16:9
    }

    object Focus {
        const val scale = 1.06f
        val borderWidth: Dp = 3.dp
        val haloWidth: Dp = 6.dp
    }

    object Motion {
        val fastMs = 150
        val defaultMs = 250
        val slowMs = 400
        val crossfadeMs = 350
        val easing = FastOutSlowInEasing
    }

    object Hero {
        /** Доля высоты экрана под баннер (вместе с зоной верхнего меню). */
        const val heightFraction = 0.66f
        val minHeight: Dp = 360.dp
        val maxHeight: Dp = 600.dp
    }

    object TabBar {
        val height: Dp = 64.dp
    }
}

private val DarkScheme = darkColorScheme(
    primary = JellyTvColors.Accent,
    onPrimary = Color.Black,
    secondary = JellyTvColors.AccentSoft,
    background = JellyTvColors.Background,
    onBackground = JellyTvColors.TextPrimary,
    surface = JellyTvColors.Surface,
    onSurface = JellyTvColors.TextPrimary,
    surfaceVariant = JellyTvColors.SurfaceElevated,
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
    surfaceVariant = JellyTvColors.SurfaceElevated,
    onSurfaceVariant = JellyTvColors.TextSecondary,
    outline = JellyTvColors.Divider,
)

private val JellyTvTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 48.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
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
