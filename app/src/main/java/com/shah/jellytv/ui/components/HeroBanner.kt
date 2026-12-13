package com.shah.jellytv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import coil3.compose.AsyncImage
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.ui.theme.JellyTvColors

enum class HeroButton { PLAY, DETAILS }

/** Полноэкранный hero-баннер в духе tvOS: бэкдроп, градиент, кнопки действий. */
@Composable
fun HeroBanner(
    item: MediaItem,
    onPlay: (String) -> Unit,
    onDetails: (String) -> Unit,
    modifier: Modifier = Modifier,
    playFocusRequester: FocusRequester? = null,
    detailsFocusRequester: FocusRequester? = null,
    onButtonFocusChange: ((HeroButton, Boolean) -> Unit)? = null,
) {
    Box(modifier = modifier.fillMaxWidth().height(520.dp)) {
        AsyncImage(
            model = item.backdropUrl ?: item.imageUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Градиент снизу — чтобы текст читался
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, JellyTvColors.Background),
                        startY = 300f,
                    ),
                ),
        )
        // Градиент слева
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            JellyTvColors.Background.copy(alpha = 0.9f),
                            JellyTvColors.Background.copy(alpha = 0.35f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 64.dp, bottom = 40.dp, end = 420.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.displayLarge,
                color = JellyTvColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val meta = buildList {
                item.year?.let { add(it.toString()) }
                item.rating?.let { add("★ ${"%.1f".format(it)}") }
                item.durationSec?.takeIf { it > 0 }?.let { add("${it / 60} мин") }
                addAll(item.genres)
            }.joinToString("  ·  ")

            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyLarge,
                    color = JellyTvColors.AccentSoft,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            item.overview?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = JellyTvColors.TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            Row(modifier = Modifier.padding(top = 24.dp)) {
                Button(
                    onClick = { onPlay(item.id) },
                    modifier = Modifier
                        .then(
                            if (playFocusRequester != null) {
                                Modifier.focusRequester(playFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .onFocusChanged { onButtonFocusChange?.invoke(HeroButton.PLAY, it.isFocused) },
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (item.progress > 0f) "Продолжить" else "Смотреть")
                }
                Spacer(Modifier.width(16.dp))
                OutlinedButton(
                    onClick = { onDetails(item.id) },
                    modifier = Modifier
                        .then(
                            if (detailsFocusRequester != null) {
                                Modifier.focusRequester(detailsFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .onFocusChanged { onButtonFocusChange?.invoke(HeroButton.DETAILS, it.isFocused) },
                ) {
                    Text("Подробнее")
                }
            }
        }
    }
}
