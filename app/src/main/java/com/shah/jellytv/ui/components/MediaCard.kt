package com.shah.jellytv.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.ui.theme.JellyTvColors
import com.shah.jellytv.ui.theme.JellyTvTokens

/** Соотношения карточек: постер 2:3 — фильмы и сериалы, широкий 16:9 — серии и «продолжить». */
enum class CardAspect(val width: Dp, val height: Dp) {
    POSTER(JellyTvTokens.Cards.posterWidth, JellyTvTokens.Cards.posterHeight),
    WIDE(JellyTvTokens.Cards.wideWidth, JellyTvTokens.Cards.wideHeight),
}

/**
 * Карточка контента: постер с мягкой тенью, увеличение и голубая рамка
 * в фокусе, индикатор прогресса просмотра снизу изображения.
 */
@Composable
fun MediaCard(
    item: MediaItem,
    aspect: CardAspect,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) JellyTvTokens.Focus.scale else 1f,
        animationSpec = tween(JellyTvTokens.Motion.defaultMs),
        label = "cardScale",
    )
    val elevation by animateDpAsState(
        targetValue = if (focused) 16.dp else 4.dp,
        animationSpec = tween(JellyTvTokens.Motion.defaultMs),
        label = "cardElevation",
    )

    val shape = RoundedCornerShape(JellyTvTokens.Radius.card)
    val imageUrl = if (aspect == CardAspect.WIDE) {
        item.wideImageUrl ?: item.backdropUrl ?: item.imageUrl
    } else {
        item.imageUrl
    }

    Column(modifier = modifier.width(aspect.width)) {
        Box(
            modifier = Modifier
                .width(aspect.width)
                .height(aspect.height)
                .zIndex(if (focused) 1f else 0f),
        ) {
            // Тень под карточкой — визуальное отделение от фона.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .shadow(elevation, shape, clip = false)
                    .background(Color.Transparent),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(shape)
                    .background(JellyTvColors.SurfaceElevated)
                    .then(
                        if (focused) {
                            Modifier.border(
                                JellyTvTokens.Focus.borderWidth,
                                JellyTvColors.Accent,
                                shape,
                            )
                        } else {
                            Modifier.border(1.dp, JellyTvColors.Divider.copy(alpha = 0.6f), shape)
                        },
                    )
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { focused = it.isFocused }
                    .clickable { onClick(item.id) },
            ) {
                if (imageUrl != null) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        placeholder = ColorPainter(JellyTvColors.SurfaceElevated),
                        error = ColorPainter(JellyTvColors.SurfaceElevated),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    // Нет изображения — аккуратная заглушка с иконкой, не серый квадрат.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(JellyTvColors.Surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Movie,
                            contentDescription = null,
                            tint = JellyTvColors.TextSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxSize(0.35f),
                        )
                    }
                }

                if (item.progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color.Black.copy(alpha = 0.55f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(item.progress.coerceIn(0f, 1f))
                                .background(JellyTvColors.Accent),
                        )
                    }
                }
            }
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (focused) JellyTvColors.TextPrimary else JellyTvColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = JellyTvTokens.Spacing.sm),
        )
        item.subtitle?.let { subtitle ->
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = JellyTvColors.TextSecondary.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
