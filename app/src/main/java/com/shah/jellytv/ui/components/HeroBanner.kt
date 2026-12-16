package com.shah.jellytv.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.ui.theme.JellyTvColors
import com.shah.jellytv.ui.theme.JellyTvTokens

enum class HeroButton { PLAY, DETAILS }

/**
 * Центральный баннер главной: широкоформатный бэкдроп, градиенты слева
 * и снизу, название, метаданные и действия. Высота задаётся родителем —
 * экран сам считает её от доступного пространства.
 */
@Composable
fun HeroBanner(
    item: MediaItem,
    onPlay: (String) -> Unit,
    onDetails: (String) -> Unit,
    modifier: Modifier = Modifier,
    playFocusRequester: FocusRequester? = null,
    detailsFocusRequester: FocusRequester? = null,
    onButtonFocusChange: ((HeroButton, Boolean) -> Unit)? = null,
    onExitUp: (() -> Boolean)? = null,
) {
    Box(modifier = modifier) {
        // Бэкдроп с мягким появлением при смене элемента.
        AnimatedContent(
            targetState = item.backdropUrl ?: item.wideImageUrl ?: item.imageUrl,
            transitionSpec = {
                fadeIn(tween(JellyTvTokens.Motion.crossfadeMs)) togetherWith
                    fadeOut(tween(JellyTvTokens.Motion.crossfadeMs))
            },
            label = "heroBackdrop",
        ) { imageUrl ->
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(JellyTvColors.Surface),
                error = ColorPainter(JellyTvColors.Surface),
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Затемнение снизу и слева — текст всегда читается.
        Box(Modifier.fillMaxSize().background(JellyTvColors.bottomScrim()))
        Box(Modifier.fillMaxSize().background(JellyTvColors.leftScrim))

        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(),
        ) {
            val textMaxWidth = maxWidth * 0.58f
            Column(
                modifier = Modifier
                    .widthIn(max = textMaxWidth)
                    .padding(
                        start = JellyTvTokens.Spacing.screenEdge,
                        end = JellyTvTokens.Spacing.xxl,
                        bottom = JellyTvTokens.Spacing.xxl,
                    ),
            ) {
                AnimatedContent(
                    targetState = item.id,
                    transitionSpec = {
                        fadeIn(tween(JellyTvTokens.Motion.defaultMs)) togetherWith
                            fadeOut(tween(JellyTvTokens.Motion.fastMs))
                    },
                    label = "heroContent",
                ) { _ ->
                    Column {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.displayLarge,
                            color = JellyTvColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        HeroMeta(item)

                        item.overview?.takeIf { it.isNotBlank() }?.let { overview ->
                            Text(
                                text = overview,
                                style = MaterialTheme.typography.bodyLarge,
                                color = JellyTvColors.TextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = JellyTvTokens.Spacing.md),
                            )
                        }

                        Row(modifier = Modifier.padding(top = JellyTvTokens.Spacing.xl)) {
                            HeroActionButton(
                                text = if (item.progress > 0f) "Продолжить" else "Смотреть",
                                primary = true,
                                onClick = { onPlay(item.id) },
                                onFocusChange = { onButtonFocusChange?.invoke(HeroButton.PLAY, it) },
                                onExitUp = onExitUp,
                                modifier = Modifier.then(
                                    if (playFocusRequester != null) {
                                        Modifier.focusRequester(playFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                ),
                            )
                            Spacer(Modifier.width(JellyTvTokens.Spacing.lg))
                            HeroActionButton(
                                text = "Подробнее",
                                primary = false,
                                onClick = { onDetails(item.id) },
                                onFocusChange = { onButtonFocusChange?.invoke(HeroButton.DETAILS, it) },
                                onExitUp = onExitUp,
                                modifier = Modifier.then(
                                    if (detailsFocusRequester != null) {
                                        Modifier.focusRequester(detailsFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Год · возрастной рейтинг · рейтинг · жанры. */
@Composable
private fun HeroMeta(item: MediaItem) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = JellyTvTokens.Spacing.sm),
    ) {
        val parts = mutableListOf<@Composable () -> Unit>()
        item.year?.let { year ->
            parts.add {
                MetaText(
                    text = year.toString(),
                    accent = false,
                )
            }
        }
        item.ageRating?.let { age ->
            parts.add {
                AgeChip(age)
            }
        }
        item.rating?.let { rating ->
            parts.add {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = JellyTvColors.Accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(JellyTvTokens.Spacing.xs))
                    MetaText(text = "%.1f".format(rating), accent = true)
                }
            }
        }
        if (item.genres.isNotEmpty()) {
            parts.add {
                MetaText(text = item.genres.take(3).joinToString(", "), accent = false)
            }
        }

        parts.forEachIndexed { index, part ->
            if (index > 0) {
                MetaDot()
            }
            part()
        }
    }
}

@Composable
private fun MetaText(text: String, accent: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = if (accent) JellyTvColors.AccentSoft else JellyTvColors.TextPrimary,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun MetaDot() {
    Text(
        text = "·",
        style = MaterialTheme.typography.bodyLarge,
        color = JellyTvColors.TextSecondary,
        modifier = Modifier.padding(horizontal = JellyTvTokens.Spacing.sm),
    )
}

/** Возрастной рейтинг рамкой, как у стриминговых сервисов. */
@Composable
private fun AgeChip(age: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, JellyTvColors.TextSecondary, RoundedCornerShape(4.dp))
            .padding(horizontal = JellyTvTokens.Spacing.sm, vertical = 2.dp),
    ) {
        Text(
            text = age,
            style = MaterialTheme.typography.labelMedium,
            color = JellyTvColors.TextSecondary,
            maxLines = 1,
        )
    }
}

/**
 * Кнопка действия баннера: первичная — белая (в фокусе голубая),
 * вторичная — тёмная с обводкой. Состояние фокуса заметно с первого взгляда.
 */
@Composable
private fun HeroActionButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onExitUp: (() -> Boolean)?,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.05f else 1f,
        animationSpec = tween(JellyTvTokens.Motion.defaultMs),
        label = "heroButtonScale",
    )

    val shape = RoundedCornerShape(JellyTvTokens.Radius.button)
    val background = when {
        primary && focused -> JellyTvColors.Accent
        primary -> JellyTvColors.TextPrimary
        focused -> JellyTvColors.SurfaceElevated
        else -> JellyTvColors.SurfaceElevated.copy(alpha = 0.6f)
    }
    val contentColor = when {
        primary && focused -> JellyTvColors.Black
        primary -> JellyTvColors.Background
        else -> JellyTvColors.TextPrimary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .widthIn(min = 176.dp)
            .clip(shape)
            .background(background)
            .then(
                if (!primary && !focused) {
                    Modifier.border(1.dp, JellyTvColors.Divider, shape)
                } else if (!primary) {
                    Modifier.border(1.5.dp, JellyTvColors.TextSecondary.copy(alpha = 0.6f), shape)
                } else {
                    Modifier
                },
            )
            .onFocusChanged { state ->
                focused = state.isFocused
                onFocusChange(state.isFocused)
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                    onExitUp?.invoke() ?: false
                } else {
                    false
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = JellyTvTokens.Spacing.xl, vertical = JellyTvTokens.Spacing.md),
    ) {
        if (primary) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(JellyTvTokens.Spacing.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
            maxLines = 1,
        )
    }
}
