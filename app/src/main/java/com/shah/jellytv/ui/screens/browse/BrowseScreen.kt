package com.shah.jellytv.ui.screens.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.shah.jellytv.core.data.ContentRepository
import com.shah.jellytv.core.model.Library
import com.shah.jellytv.core.model.LibraryKind
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.ui.components.CardAspect
import com.shah.jellytv.ui.components.MediaCard
import com.shah.jellytv.ui.theme.JellyTvColors
import com.shah.jellytv.ui.theme.JellyTvTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

data class BrowseUiState(
    val loading: Boolean = true,
    val items: List<MediaItem> = emptyList(),
    val sortIndex: Int = 0,
    val error: String? = null,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
)

class BrowseViewModel(
    private val repository: ContentRepository,
    private val library: Library,
) : ViewModel() {

    private val _state = MutableStateFlow(BrowseUiState())
    val state: StateFlow<BrowseUiState> = _state

    private var rawItems: List<MediaItem> = emptyList()

    init {
        viewModelScope.launch {
            try {
                val page = repository.libraryItems(library, startIndex = 0, limit = PAGE_SIZE)
                rawItems = page
                _state.update { it.copy(endReached = page.size < PAGE_SIZE) }
                applySort(_state.value.sortIndex)
            } catch (e: Exception) {
                android.util.Log.e("BrowseViewModel", "Failed to load library ${library.title}", e)
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Не удалось загрузить библиотеку",
                    )
                }
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.loadingMore || current.endReached) return
        viewModelScope.launch {
            _state.update { it.copy(loadingMore = true) }
            try {
                val page = repository.libraryItems(
                    library,
                    startIndex = rawItems.size,
                    limit = PAGE_SIZE,
                )
                rawItems = (rawItems + page).distinctBy { it.id }
                _state.update { it.copy(loadingMore = false, endReached = page.size < PAGE_SIZE) }
                applySort(_state.value.sortIndex)
            } catch (e: Exception) {
                android.util.Log.e("BrowseViewModel", "Failed to load more items", e)
                _state.update { it.copy(loadingMore = false) }
            }
        }
    }

    fun setSort(index: Int) = applySort(index)

    // Сортировка применяется к загруженным страницам; при прокрутке подгружаются следующие.
    private fun applySort(index: Int) {
        val sorted = when (index) {
            1 -> rawItems.sortedByDescending { it.rating ?: 0f }
            2 -> rawItems.sortedByDescending { it.year ?: 0 }
            else -> rawItems.sortedBy { it.title }
        }
        _state.update { it.copy(loading = false, items = sorted, sortIndex = index) }
    }

    private companion object {
        const val PAGE_SIZE = 60
    }
}

private val sortOptions = listOf("По названию", "По рейтингу", "По году")

/** Экран одной библиотеки: сетка постеров + сортировка. */
@Composable
fun BrowseScreen(
    library: Library,
    onOpenDetails: (String) -> Unit,
    viewModel: BrowseViewModel = koinViewModel(key = "browse_${library.id}") { parametersOf(library) },
    contentFocusRequester: FocusRequester? = null,
) {
    val state by viewModel.state.collectAsState()
    val gridState = rememberLazyGridState()

    LaunchedEffect(gridState, viewModel) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .filter { lastIndex -> lastIndex >= viewModel.state.value.items.size - 12 }
            .collect { viewModel.loadMore() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.height(JellyTvTokens.TabBar.height + JellyTvTokens.Spacing.lg))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(start = 64.dp, bottom = 12.dp),
        ) {
            sortOptions.forEachIndexed { index, title ->
                SortChip(
                    title = title,
                    selected = index == state.sortIndex,
                    onClick = { viewModel.setSort(index) },
                )
            }
        }

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Загрузка…",
                    style = MaterialTheme.typography.titleMedium,
                    color = JellyTvColors.TextSecondary,
                )
            }

            state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Ошибка: ${state.error}",
                    style = MaterialTheme.typography.titleMedium,
                    color = JellyTvColors.TextSecondary,
                )
            }

            else -> {
                // Каналы Эфира — широкие карточки под логотипы/экраны каналов.
                val aspect = if (library.kind == LibraryKind.LIVETV) CardAspect.WIDE else CardAspect.POSTER
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = if (aspect == CardAspect.WIDE) 300.dp else 170.dp),
                    contentPadding = PaddingValues(horizontal = JellyTvTokens.Spacing.screenEdge, vertical = JellyTvTokens.Spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(JellyTvTokens.Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(JellyTvTokens.Spacing.xxl),
                ) {
                    itemsIndexed(state.items, key = { _, item -> item.id }) { index, item ->
                        MediaCard(
                            item = item,
                            aspect = aspect,
                            onClick = onOpenDetails,
                            focusRequester = if (index == 0) contentFocusRequester else null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SortChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)

    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                when {
                    selected -> JellyTvColors.Accent
                    focused -> JellyTvColors.SurfaceVariant
                    else -> JellyTvColors.Surface
                },
            )
            .then(
                if (focused) {
                    Modifier.border(2.dp, JellyTvColors.FocusBorder, shape)
                } else {
                    Modifier
                },
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) {
                androidx.compose.ui.graphics.Color.Black
            } else {
                JellyTvColors.TextPrimary
            },
        )
    }
}
