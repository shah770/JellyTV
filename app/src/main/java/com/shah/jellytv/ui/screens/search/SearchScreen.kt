package com.shah.jellytv.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.shah.jellytv.core.data.ContentRepository
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.ui.components.CardAspect
import com.shah.jellytv.ui.components.JellyTvTextField
import com.shah.jellytv.ui.components.MediaCard
import com.shah.jellytv.ui.theme.JellyTvColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class SearchUiState(
    val query: String = "",
    val results: List<MediaItem> = emptyList(),
    val searching: Boolean = false,
)

class SearchViewModel(private val repository: ContentRepository) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state

    private var searchJob: Job? = null

    fun onQueryChange(query: String) {
        _state.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350) // debounce, чтобы не дёргать сервер на каждую букву
            if (query.isBlank()) {
                _state.update { it.copy(results = emptyList(), searching = false) }
            } else {
                _state.update { it.copy(searching = true) }
                try {
                    val results = repository.search(query)
                    _state.update { it.copy(results = results, searching = false) }
                } catch (e: Exception) {
                    _state.update { it.copy(searching = false) }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    onOpenDetails: (String) -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.height(88.dp))

        JellyTvTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            label = "Поиск",
            placeholder = "Название фильма или сериала",
            modifier = Modifier.padding(horizontal = 64.dp),
        )

        Spacer(Modifier.height(20.dp))

        when {
            state.query.isBlank() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Начни вводить название — результаты появятся сами",
                    style = MaterialTheme.typography.bodyLarge,
                    color = JellyTvColors.TextSecondary,
                )
            }

            !state.searching && state.results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Ничего не нашлось",
                    style = MaterialTheme.typography.bodyLarge,
                    color = JellyTvColors.TextSecondary,
                )
            }

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 170.dp),
                contentPadding = PaddingValues(horizontal = 64.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                items(state.results, key = { it.id }) { item ->
                    MediaCard(
                        item = item,
                        aspect = CardAspect.POSTER,
                        onClick = onOpenDetails,
                    )
                }
            }
        }
    }
}
