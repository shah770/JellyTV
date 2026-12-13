package com.shah.jellytv.ui.main

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shah.jellytv.core.data.ContentRepository
import com.shah.jellytv.core.model.Library
import com.shah.jellytv.ui.components.TopTabBar
import com.shah.jellytv.ui.screens.browse.BrowseScreen
import com.shah.jellytv.ui.screens.home.HomeScreen
import com.shah.jellytv.ui.screens.search.SearchScreen
import com.shah.jellytv.ui.screens.settings.SettingsScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class MainUiState(
    val libraries: List<Library> = emptyList(),
    val loading: Boolean = true,
)

/**
 * Загружает библиотеки пользователя — из них строятся вкладки.
 * Сервер отдаёт только те папки, к которым у юзера есть доступ.
 */
class MainViewModel(repository: ContentRepository) : ViewModel() {

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state

    init {
        viewModelScope.launch {
            try {
                _state.value = MainUiState(libraries = repository.libraries(), loading = false)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to load libraries", e)
                _state.value = MainUiState(loading = false)
            }
        }
    }
}

/**
 * Главный экран: верхние вкладки поверх контента, как на tvOS.
 * Состав вкладок динамический:
 *   Главная | <библиотеки пользователя с сервера> | Поиск | Настройки
 */
@Composable
fun MainScreen(
    onOpenDetails: (String) -> Unit,
    onOpenPlayer: (String) -> Unit,
    viewModel: MainViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = buildList {
        add("Главная")
        addAll(state.libraries.map { it.title })
        add("Поиск")
        add("Настройки")
    }

    // Если список библиотек изменился — не дать фокусу уйти за границы
    val safeTab = selectedTab.coerceIn(0, tabs.lastIndex)
    if (safeTab != selectedTab) selectedTab = safeTab

    Box(modifier = Modifier.fillMaxSize()) {
        val libraryIndex = selectedTab - 1
        when {
            selectedTab == 0 -> HomeScreen(onOpenDetails = onOpenDetails, onOpenPlayer = onOpenPlayer)
            selectedTab == tabs.lastIndex - 1 -> SearchScreen(onOpenDetails = onOpenDetails)
            selectedTab == tabs.lastIndex -> SettingsScreen()
            libraryIndex in state.libraries.indices -> {
                val library = state.libraries[libraryIndex]
                key(library.id) {
                    BrowseScreen(
                        library = library,
                        onOpenDetails = onOpenDetails,
                    )
                }
            }
        }

        TopTabBar(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}
