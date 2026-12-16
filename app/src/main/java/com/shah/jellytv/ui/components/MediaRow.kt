package com.shah.jellytv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.ui.theme.JellyTvColors
import com.shah.jellytv.ui.theme.JellyTvTokens

/**
 * Единый горизонтальный ряд контента: заголовок и ленивый список
 * карточек одинаковой высоты. Фокус плавно перемещается стрелками,
 * список сам догоняет выбранную карточку.
 */
@Composable
fun MediaRow(
    title: String,
    items: List<MediaItem>,
    aspect: CardAspect,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    firstFocusRequester: FocusRequester? = null,
) {
    if (items.isEmpty()) return

    Column(modifier = modifier.padding(bottom = JellyTvTokens.Spacing.xl)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = JellyTvColors.TextPrimary,
            modifier = Modifier.padding(
                start = JellyTvTokens.Spacing.screenEdge,
                bottom = JellyTvTokens.Spacing.md,
            ),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = JellyTvTokens.Spacing.screenEdge),
            horizontalArrangement = Arrangement.spacedBy(JellyTvTokens.Spacing.lg),
        ) {
            itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                MediaCard(
                    item = item,
                    aspect = aspect,
                    onClick = onItemClick,
                    focusRequester = if (index == 0) firstFocusRequester else null,
                )
            }
        }
    }
}
