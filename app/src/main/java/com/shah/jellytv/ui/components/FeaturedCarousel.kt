package com.shah.jellytv.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.ui.theme.JellyTvColors
import com.shah.jellytv.ui.theme.JellyTvTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val AUTO_SCROLL_MS = 10_000L

/**
 * Карусель избранного на «Главной»: автопрокрутка каждые 10 секунд,
 * переключение стрелками влево/вправо при фокусе на кнопках баннера.
 * Высоту задаёт родитель — она считается от доступного пространства экрана.
 */
@Composable
fun FeaturedCarousel(
    items: List<MediaItem>,
    onPlay: (String) -> Unit,
    onDetails: (String) -> Unit,
    modifier: Modifier = Modifier,
    onExitUp: (() -> Boolean)? = null,
    firstButtonFocusRequester: FocusRequester? = null,
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })
    val scope = rememberCoroutineScope()
    val pageFocusRequesters = remember { mutableMapOf<Int, Pair<FocusRequester, FocusRequester>>() }
    var focusedButton by remember { mutableStateOf<HeroButton?>(null) }
    var flipJob by remember { mutableStateOf<Job?>(null) }

    fun flipPage(direction: Int) {
        if (items.size <= 1) return
        val buttonToRestore = focusedButton
        val target = (pagerState.targetPage + direction + items.size) % items.size
        flipJob?.cancel()
        flipJob = scope.launch {
            pagerState.animateScrollToPage(target)
            val (playFocus, detailsFocus) = pageFocusRequesters[target] ?: return@launch
            when (buttonToRestore) {
                HeroButton.PLAY -> playFocus.requestFocus()
                HeroButton.DETAILS -> detailsFocus.requestFocus()
                null -> Unit
            }
        }
    }

    // Автопрокрутка каждые 10 секунд после последней смены страницы
    LaunchedEffect(pagerState.settledPage, items.size) {
        if (items.size <= 1) return@LaunchedEffect
        delay(AUTO_SCROLL_MS)
        if (!pagerState.isScrollInProgress) {
            flipPage(1)
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            key = { items[it].id },
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> {
                            if (focusedButton == HeroButton.DETAILS) {
                                pageFocusRequesters[pagerState.settledPage]?.first?.requestFocus()
                            } else {
                                flipPage(-1)
                            }
                            true
                        }

                        Key.DirectionRight -> {
                            if (focusedButton == HeroButton.PLAY) {
                                pageFocusRequesters[pagerState.settledPage]?.second?.requestFocus()
                            } else {
                                flipPage(1)
                            }
                            true
                        }

                        else -> false
                    }
                },
        ) { page ->
            val playFocus = remember { FocusRequester() }
            val detailsFocus = remember { FocusRequester() }
            pageFocusRequesters[page] = playFocus to detailsFocus

            HeroBanner(
                item = items[page],
                onPlay = onPlay,
                onDetails = onDetails,
                playFocusRequester = if (page == 0) {
                    firstButtonFocusRequester ?: playFocus
                } else {
                    playFocus
                },
                detailsFocusRequester = detailsFocus,
                onButtonFocusChange = { button, isFocused ->
                    if (isFocused) {
                        focusedButton = button
                    } else if (focusedButton == button) {
                        focusedButton = null
                    }
                },
                onExitUp = onExitUp,
            )
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = JellyTvTokens.Spacing.screenEdge, bottom = JellyTvTokens.Spacing.xl),
                horizontalArrangement = Arrangement.spacedBy(JellyTvTokens.Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, _ ->
                    val active = index == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 22.dp else 6.dp,
                        animationSpec = tween(JellyTvTokens.Motion.defaultMs),
                        label = "carouselDotWidth",
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (active) {
                                    JellyTvColors.Accent
                                } else {
                                    JellyTvColors.TextSecondary.copy(alpha = 0.4f)
                                },
                            ),
                    )
                }
            }
        }
    }
}
