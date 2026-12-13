package com.shah.jellytv.ui.components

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.shah.jellytv.ui.theme.JellyTvColors

/**
 * Верхняя панель вкладок в стиле tvOS: контент вкладки переключается
 * уже при наведении фокуса, активная подчёркнута акцентом.
 * При большом числе библиотек панель прокручивается по горизонтали.
 */
@Composable
fun TopTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedTabFocus = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        selectedTabFocus.requestFocus()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(JellyTvColors.ScrimTop, Color.Transparent),
                ),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 48.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "JellyTV",
                style = MaterialTheme.typography.titleLarge,
                color = JellyTvColors.Accent,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(16.dp))
            tabs.forEachIndexed { index, title ->
                TabItem(
                    title = title,
                    selected = index == selectedIndex,
                    onActivate = { onSelect(index) },
                    modifier = if (index == selectedIndex) {
                        Modifier.focusRequester(selectedTabFocus)
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    title: String,
    selected: Boolean,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val bringIntoView = remember { BringIntoViewRequester() }

    LaunchedEffect(focused) {
        if (focused) bringIntoView.bringIntoView()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .bringIntoViewRequester(bringIntoView)
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) JellyTvColors.SurfaceVariant else Color.Transparent)
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) onActivate()
            }
            .clickable { onActivate() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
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
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(3.dp)
                .background(if (selected) JellyTvColors.Accent else Color.Transparent),
        )
    }
}
