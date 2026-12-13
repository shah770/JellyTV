package com.shah.jellytv.ui.screens.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import coil3.compose.AsyncImage
import com.shah.jellytv.core.data.ContentRepository
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.core.model.MediaType
import com.shah.jellytv.core.model.Season
import com.shah.jellytv.ui.components.CardAspect
import com.shah.jellytv.ui.components.MediaCard
import com.shah.jellytv.ui.theme.JellyTvColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

data class DetailsUiState(
    val loading: Boolean = true,
    val item: MediaItem? = null,
    val error: String? = null,
    val isFavorite: Boolean = false,
    val seasons: List<Season> = emptyList(),
    val selectedSeason: Int = 0,
    val seasonsLoading: Boolean = false,
    val episodesLoading: Boolean = false,
)

class DetailsViewModel(
    private val repository: ContentRepository,
    private val itemId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(DetailsUiState())
    val state: StateFlow<DetailsUiState> = _state

    init {
        viewModelScope.launch {
            try {
                val item = repository.item(itemId)
                _state.update {
                    it.copy(loading = false, item = item, isFavorite = item?.isFavorite == true)
                }
                if (item?.type == MediaType.SERIES) {
                    loadSeasons(item.id)
                }
            } catch (e: Exception) {
                android.util.Log.e("DetailsViewModel", "Failed to load item $itemId", e)
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Не удалось загрузить элемент",
                    )
                }
            }
        }
    }

    private suspend fun loadSeasons(seriesId: String) {
        _state.update { it.copy(seasonsLoading = true) }
        try {
            val seasons = repository.seasons(seriesId)
            _state.update { it.copy(seasons = seasons, seasonsLoading = false) }
            if (seasons.isNotEmpty()) selectSeason(0)
        } catch (e: Exception) {
            android.util.Log.e("DetailsViewModel", "Failed to load seasons for $seriesId", e)
            _state.update { it.copy(seasonsLoading = false) }
        }
    }

    fun selectSeason(index: Int) {
        val current = _state.value
        val seriesId = current.item?.id ?: return
        val season = current.seasons.getOrNull(index) ?: return
        _state.update { it.copy(selectedSeason = index) }
        if (season.episodes.isNotEmpty() || current.episodesLoading) return

        viewModelScope.launch {
            _state.update { it.copy(episodesLoading = true) }
            try {
                val episodes = repository.episodes(seriesId, season.id)
                _state.update { state ->
                    state.copy(
                        episodesLoading = false,
                        seasons = state.seasons.map { s ->
                            if (s.id == season.id) s.copy(episodes = episodes) else s
                        },
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("DetailsViewModel", "Failed to load episodes for ${season.id}", e)
                _state.update { it.copy(episodesLoading = false) }
            }
        }
    }

    fun toggleFavorite() {
        // TODO: вызвать api.userLibraryApi.markFavoriteItem / unmarkFavoriteItem
        _state.update { it.copy(isFavorite = !it.isFavorite) }
    }
}

@Composable
fun DetailsScreen(
    itemId: String,
    onOpenPlayer: (String) -> Unit,
    viewModel: DetailsViewModel = koinViewModel { parametersOf(itemId) },
) {
    val state by viewModel.state.collectAsState()
    val playFocus = remember { FocusRequester() }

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

        state.item == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Элемент не найден", style = MaterialTheme.typography.titleMedium, color = JellyTvColors.TextSecondary)
        }

        else -> {
            val item = state.item!!

            LaunchedEffect(item.id) { playFocus.requestFocus() }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item(key = "header") {
                    DetailsHeader(
                        item = item,
                        isFavorite = state.isFavorite,
                        onPlay = {
                            when (item.type) {
                                MediaType.SERIES -> {
                                    val allEpisodes = state.seasons.flatMap { it.episodes }
                                    val firstEpisode = allEpisodes
                                        .firstOrNull { it.progress in 0.01f..0.99f }
                                        ?: state.seasons.firstOrNull()?.episodes?.firstOrNull()
                                    firstEpisode?.let { onOpenPlayer(it.id) }
                                }

                                else -> onOpenPlayer(item.id)
                            }
                        },
                        onToggleFavorite = viewModel::toggleFavorite,
                        playFocusRequester = playFocus,
                    )
                }

                if (item.type == MediaType.SERIES) {
                    when {
                        state.seasons.isNotEmpty() -> {
                            item(key = "seasons") {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.padding(start = 64.dp, top = 8.dp, bottom = 4.dp),
                                ) {
                                    state.seasons.forEachIndexed { index, season ->
                                        SeasonChip(
                                            title = season.title,
                                            selected = index == state.selectedSeason,
                                            onClick = { viewModel.selectSeason(index) },
                                        )
                                    }
                                }
                            }
                            item(key = "episodes") {
                                val episodes = state.seasons
                                    .getOrNull(state.selectedSeason)
                                    ?.episodes.orEmpty()
                                if (episodes.isEmpty() && state.episodesLoading) {
                                    Text(
                                        text = "Загрузка серий…",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = JellyTvColors.TextSecondary,
                                        modifier = Modifier.padding(start = 64.dp, top = 20.dp),
                                    )
                                } else {
                                    LazyRow(
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 64.dp),
                                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                                        modifier = Modifier.padding(vertical = 12.dp),
                                    ) {
                                        items(episodes, key = { it.id }) { episode ->
                                            MediaCard(
                                                item = episode,
                                                aspect = CardAspect.WIDE,
                                                onClick = onOpenPlayer,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        state.seasonsLoading -> item(key = "seasonsLoading") {
                            Text(
                                text = "Загрузка сезонов…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = JellyTvColors.TextSecondary,
                                modifier = Modifier.padding(start = 64.dp, top = 20.dp),
                            )
                        }
                    }
                }

                if (item.cast.isNotEmpty()) {
                    item(key = "castTitle") {
                        Text(
                            text = "В ролях",
                            style = MaterialTheme.typography.titleMedium,
                            color = JellyTvColors.TextPrimary,
                            modifier = Modifier.padding(start = 64.dp, top = 20.dp, bottom = 12.dp),
                        )
                    }
                    item(key = "cast") {
                        LazyRow(
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 64.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            items(item.cast, key = { it.name }) { member ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(110.dp),
                                ) {
                                    AsyncImage(
                                        model = member.avatarUrl,
                                        contentDescription = member.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(CircleShape)
                                            .background(JellyTvColors.SurfaceVariant),
                                    )
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = JellyTvColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    Text(
                                        text = member.role,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JellyTvColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottomSpace") { Spacer(Modifier.height(96.dp)) }
            }
        }
    }
}

@Composable
private fun DetailsHeader(
    item: MediaItem,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    playFocusRequester: FocusRequester,
) {
    Box(modifier = Modifier.fillMaxWidth().height(470.dp)) {
        AsyncImage(
            model = item.backdropUrl ?: item.imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            JellyTvColors.Background.copy(alpha = 0.25f),
                            JellyTvColors.Background,
                        ),
                        startY = 250f,
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 64.dp, end = 64.dp, bottom = 12.dp),
        ) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(170.dp)
                    .height(255.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(JellyTvColors.SurfaceVariant),
            )

            Column(modifier = Modifier.padding(start = 32.dp)) {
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
                        modifier = Modifier.padding(top = 12.dp, end = 320.dp),
                    )
                }

                Row(modifier = Modifier.padding(top = 20.dp)) {
                    Button(
                        onClick = onPlay,
                        modifier = Modifier.focusRequester(playFocusRequester),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (item.progress > 0f) "Продолжить" else "Смотреть")
                    }
                    Spacer(Modifier.width(16.dp))
                    OutlinedButton(onClick = onToggleFavorite) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isFavorite) "В избранном" else "В избранное")
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonChip(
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
                    else -> JellyTvColors.Surface
                },
            )
            .then(
                if (focused) Modifier.border(2.dp, JellyTvColors.FocusBorder, shape) else Modifier,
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
