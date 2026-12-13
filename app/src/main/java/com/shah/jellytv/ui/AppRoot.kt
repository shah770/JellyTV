package com.shah.jellytv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.shah.jellytv.core.session.SessionManager
import com.shah.jellytv.core.session.SessionState
import com.shah.jellytv.ui.main.MainScreen
import com.shah.jellytv.ui.screens.auth.AuthScreen
import com.shah.jellytv.ui.screens.details.DetailsScreen
import com.shah.jellytv.ui.screens.player.PlayerScreen
import com.shah.jellytv.ui.theme.JellyTvColors
import org.koin.compose.koinInject

object Routes {
    const val AUTH = "auth"
    const val MAIN = "main"
    const val DETAILS = "details/{itemId}"
    const val PLAYER = "player/{itemId}"

    fun details(itemId: String) = "details/$itemId"
    fun player(itemId: String) = "player/$itemId"
}

/**
 * Корень навигации. Стартовый экран зависит от сессии:
 * есть сессия -> main, нет -> auth. При входе/выходе NavHost
 * пересоздаётся через key(session).
 */
@Composable
fun AppRoot(
    sessionManager: SessionManager = koinInject(),
) {
    val session by sessionManager.sessionFlow.collectAsState(initial = SessionState.Loading)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JellyTvColors.Background),
    ) {
        when (session) {
            SessionState.Loading -> {
                Text(
                    text = "JellyTV",
                    style = MaterialTheme.typography.displayLarge,
                    color = JellyTvColors.Accent,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            else -> key(session) {
                val navController = rememberNavController()
                val start = if (session is SessionState.LoggedIn) Routes.MAIN else Routes.AUTH

                NavHost(navController = navController, startDestination = start) {
                    composable(Routes.AUTH) {
                        AuthScreen()
                    }
                    composable(Routes.MAIN) {
                        MainScreen(
                            onOpenDetails = { id -> navController.navigate(Routes.details(id)) },
                            onOpenPlayer = { id -> navController.navigate(Routes.player(id)) },
                        )
                    }
                    composable(Routes.DETAILS) { backStackEntry ->
                        DetailsScreen(
                            itemId = backStackEntry.arguments?.getString("itemId").orEmpty(),
                            onOpenPlayer = { id -> navController.navigate(Routes.player(id)) },
                        )
                    }
                    composable(Routes.PLAYER) { backStackEntry ->
                        PlayerScreen(
                            itemId = backStackEntry.arguments?.getString("itemId").orEmpty(),
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
