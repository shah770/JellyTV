package com.shah.jellytv.ui.screens.home

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.shah.jellytv.core.data.ContentRepository
import com.shah.jellytv.core.model.HomeContent
import com.shah.jellytv.ui.components.CardAspect
import com.shah.jellytv.ui.components.FeaturedCarousel
import com.shah.jellytv.ui.components.MediaRow
import com.shah.jellytv.ui.theme.JellyTvColors
import com.shah.jellytv.ui.theme.JellyTvTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class HomeUiState(
    val loading: Boolean = true,
    val content: HomeContent? = null,
    val error: String? = null,
)

class HomeViewModel(private val repository: ContentRepository) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    init {
        viewModelScope.launch {
            try {
                _state.value = HomeUiState(loading = false, content = repository.home())
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to load home content", e)
                _state.value = HomeUiState(
                    loading = false,
                    error = e.message ?: "Не удалось загрузить данные",
                )
            }
        }
    }
}

/**
 * Главная страница: hero-баннер под верхним меню и ленты контента.
 * Высота баннера считается от доступного пространства — экран подстраивается
 * и под Full HD, и под 4K, и под планшет.
 */
@Composable
fun HomeScreen(
    onOpenDetails: (String) -> Unit,
    onOpenPlayer: (String) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
    onExitUp: (() -> Boolean)? = null,
    heroButtonFocusRequester: FocusRequester? = null,
) {
    val state by viewModel.state.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JellyTvColors.Background),
    ) {
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Загрузка…", style = MaterialTheme.typography.titleMedium, color = JellyTvColors.TextSecondary)
            }

            state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Ошибка: ${state.error}",
                    style = MaterialTheme.typography.titleMedium,
                    color = JellyTvColors.TextSecondary,
                )
            }

            else -> {
                val content = state.content ?: return

                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val heroHeight = (
                        maxHeight * JellyTvTokens.Hero.heightFraction
                        ).coerceIn(JellyTvTokens.Hero.minHeight, JellyTvTokens.Hero.maxHeight)

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item(key = "hero") {
                            FeaturedCarousel(
                                items = content.featured,
                                onPlay = onOpenPlayer,
                                onDetails = onOpenDetails,
                                onExitUp = onExitUp,
                                firstButtonFocusRequester = heroButtonFocusRequester,
                                modifier = Modifier
                                    .fillParentMaxWidth()
                                    .height(heroHeight),
                            )
                        }
                        item(key = "resume") {
                            MediaRow(
                                title = "Продолжить просмотр",
                                items = content.resume,
                                aspect = CardAspect.WIDE,
                                onItemClick = onOpenPlayer,
                            )
                        }
                        item(key = "latest") {
                            MediaRow(
                                title = "Недавно добавлено",
                                items = content.latest,
                                aspect = CardAspect.POSTER,
                                onItemClick = onOpenDetails,
                            )
                        }
                        item(key = "popular") {
                            MediaRow(
                                title = "Популярные фильмы",
                                items = content.popularMovies,
                                aspect = CardAspect.POSTER,
                                onItemClick = onOpenDetails,
                            )
                        }
                        item(key = "newSeries") {
                            MediaRow(
                                title = "Новые сериалы",
                                items = content.newSeries,
                                aspect = CardAspect.POSTER,
                                onItemClick = onOpenDetails,
                            )
                        }
                        item(key = "nextUp") {
                            MediaRow(
                                title = "Сериалы: следующие серии",
                                items = content.nextUp,
                                aspect = CardAspect.WIDE,
                                onItemClick = onOpenPlayer,
                            )
                        }
                        item(key = "bottomSpace") {
                            Spacer(Modifier.height(96.dp))
                        }
                    }
                }
            }
        }
    }
}
