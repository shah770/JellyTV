package com.shah.jellytv.ui.main

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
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

private sealed interface MainTab {
    val key: String
    val title: String

    data object Home : MainTab {
        override val key = "home"
        override val title = "Главная"
    }

    data class LibraryTab(val library: Library) : MainTab {
        override val key = "library_${library.id}"
        override val title = library.title
    }

    data object Search : MainTab {
        override val key = "search"
        override val title = "Поиск"
    }

    data object Settings : MainTab {
        override val key = "settings"
        override val title = "Настройки"
    }
}

/**
 * Главный экран: верхние вкладки поверх контента, как на tvOS.
 * Выбор вкладки хранится по стабильному ключу, чтобы подгрузка библиотек
 * не сдвигала активную вкладку.
 */
@Composable
fun MainScreen(
    onOpenDetails: (String) -> Unit,
    onOpenPlayer: (String) -> Unit,
    viewModel: MainViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var selectedTabKey by rememberSaveable { mutableStateOf(MainTab.Home.key) }

    // Фокус-якоря для навигации пультом: меню <-> контент выбранной вкладки.
    val selectedTabFocusRequester = remember { FocusRequester() }
    val homeFocusRequester = remember { FocusRequester() }
    val browseFocusRequester = remember { FocusRequester() }

    val tabs = buildList {
        add(MainTab.Home)
        addAll(state.libraries.map { MainTab.LibraryTab(it) })
        add(MainTab.Search)
        add(MainTab.Settings)
    }
    val selectedTab = tabs.firstOrNull { it.key == selectedTabKey } ?: MainTab.Home
    val selectedIndex = tabs.indexOf(selectedTab)

    fun moveFocusDown(): Boolean = when (selectedTab) {
        MainTab.Home -> runCatching { homeFocusRequester.requestFocus() }.isSuccess
        is MainTab.LibraryTab -> runCatching { browseFocusRequester.requestFocus() }.isSuccess
        else -> false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val tab = selectedTab) {
            MainTab.Home -> HomeScreen(
                onOpenDetails = onOpenDetails,
                onOpenPlayer = onOpenPlayer,
                onExitUp = { runCatching { selectedTabFocusRequester.requestFocus() }.isSuccess },
                heroButtonFocusRequester = homeFocusRequester,
            )

            MainTab.Search -> SearchScreen(onOpenDetails = onOpenDetails)
            MainTab.Settings -> SettingsScreen()
            is MainTab.LibraryTab -> key(tab.library.id) {
                BrowseScreen(
                    library = tab.library,
                    onOpenDetails = onOpenDetails,
                    contentFocusRequester = browseFocusRequester,
                )
            }
        }

        TopTabBar(
            tabs = tabs.map { it.title },
            selectedIndex = selectedIndex,
            onSelect = { selectedTabKey = tabs[it].key },
            selectedTabFocusRequester = selectedTabFocusRequester,
            onMoveDown = ::moveFocusDown,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}
