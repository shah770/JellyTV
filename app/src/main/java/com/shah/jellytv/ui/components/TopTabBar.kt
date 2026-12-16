package com.shah.jellytv.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.shah.jellytv.ui.theme.JellyTvColors
import com.shah.jellytv.ui.theme.JellyTvTokens

/**
 * Верхняя навигация в стиле tvOS/Netflix: логотип слева, вкладки с тонким
 * голубым индикатором у активной. Конент вкладки переключается уже при
 * получении фокуса. При большом числе библиотек панель прокручивается
 * по горизонтали. Стрелка вниз передаёт фокус контенту экрана.
 */
@Composable
fun TopTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedTabFocusRequester: FocusRequester = remember { FocusRequester() },
    onMoveDown: () -> Boolean = { false },
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        runCatching { selectedTabFocusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(JellyTvTokens.TabBar.height)
            .background(
                Brush.verticalGradient(
                    colors = listOf(JellyTvColors.Background.copy(alpha = 0.88f), Color.Transparent),
                ),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = JellyTvTokens.Spacing.screenEdge)
                .align(Alignment.CenterStart),
            horizontalArrangement = Arrangement.spacedBy(JellyTvTokens.Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Logo()
            Spacer(Modifier.width(JellyTvTokens.Spacing.sm))
            tabs.forEachIndexed { index, title ->
                TabItem(
                    title = title,
                    selected = index == selectedIndex,
                    onActivate = { onSelect(index) },
                    onMoveDown = onMoveDown,
                    modifier = if (index == selectedIndex) {
                        Modifier.focusRequester(selectedTabFocusRequester)
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
}

@Composable
private fun Logo() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Jelly",
            style = MaterialTheme.typography.titleLarge,
            color = JellyTvColors.TextPrimary,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = "TV",
            style = MaterialTheme.typography.titleLarge,
            color = JellyTvColors.Accent,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun TabItem(
    title: String,
    selected: Boolean,
    onActivate: () -> Unit,
    onMoveDown: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val bringIntoView = remember { BringIntoViewRequester() }

    val focusBgAlpha by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(JellyTvTokens.Motion.fastMs),
        label = "tabFocusBg",
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 28.dp else 0.dp,
        animationSpec = tween(JellyTvTokens.Motion.defaultMs),
        label = "tabIndicator",
    )

    LaunchedEffect(focused) {
        if (focused) bringIntoView.bringIntoView()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .bringIntoViewRequester(bringIntoView)
            .clip(RoundedCornerShape(JellyTvTokens.Radius.image))
            .background(JellyTvColors.SurfaceElevated.copy(alpha = 0.85f * focusBgAlpha))
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) onActivate()
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                    onMoveDown()
                } else {
                    false
                }
            }
            .clickable { onActivate() }
            .padding(horizontal = JellyTvTokens.Spacing.lg, vertical = JellyTvTokens.Spacing.sm),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                selected -> JellyTvColors.TextPrimary
                focused -> JellyTvColors.TextPrimary
                else -> JellyTvColors.TextSecondary
            },
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.height(JellyTvTokens.Spacing.xs))
        Box(
            modifier = Modifier
                .width(indicatorWidth)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .alpha(if (selected) 1f else 0f)
                .background(JellyTvColors.Accent),
        )
    }
}
