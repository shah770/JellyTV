package com.shah.jellytv.ui.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.shah.jellytv.core.data.JellyfinService
import com.shah.jellytv.core.session.SessionManager
import com.shah.jellytv.core.session.SessionState
import com.shah.jellytv.ui.theme.JellyTvColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

data class ServerCheckUiState(
    val checking: Boolean = false,
    val availableText: String? = null,
    val errorText: String? = null,
)

class SettingsViewModel(
    private val jellyfinService: JellyfinService,
) : ViewModel() {

    private val _checkState = MutableStateFlow(ServerCheckUiState())
    val checkState: StateFlow<ServerCheckUiState> = _checkState

    fun checkAvailability(serverUrl: String) {
        if (_checkState.value.checking) return
        viewModelScope.launch {
            _checkState.update { ServerCheckUiState(checking = true) }
            try {
                val probe = jellyfinService.checkAvailability(serverUrl)
                _checkState.update {
                    ServerCheckUiState(
                        availableText = buildString {
                            append("Доступен: ${probe.serverName}")
                            probe.version?.let { append(" · Jellyfin $it") }
                            append(" · ${probe.responseTimeMs} мс")
                        },
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _checkState.update {
                    ServerCheckUiState(errorText = "Недоступен: сервер не отвечает (превышено время ожидания)")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _checkState.update {
                    ServerCheckUiState(errorText = "Недоступен: ${JellyfinService.describeError(e)}")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    sessionManager: SessionManager = koinInject(),
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val session by sessionManager.sessionFlow.collectAsState(initial = SessionState.Loading)
    val checkState by viewModel.checkState.collectAsState()
    val scope = rememberCoroutineScope()
    var autoPlayNext by remember { mutableStateOf(true) }
    var preferSubtitles by remember { mutableStateOf(false) }

    val loggedIn = session as? SessionState.LoggedIn

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.height(88.dp))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 64.dp, end = 64.dp, top = 24.dp, bottom = 48.dp),
        ) {
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.displayLarge,
                color = JellyTvColors.TextPrimary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JellyTvColors.Surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                SettingInfo(title = "Сервер", subtitle = loggedIn?.serverUrl ?: "—")
                Spacer(Modifier.height(10.dp))
                SettingInfo(title = "Пользователь", subtitle = loggedIn?.userName ?: "—")
                if (loggedIn?.isDemo == true) {
                    Spacer(Modifier.height(10.dp))
                    SettingInfo(title = "Режим", subtitle = "Демо-контент, сервер не подключён")
                }
            }

            Spacer(Modifier.height(24.dp))

            SettingSwitch(
                title = "Автоплей следующей серии",
                checked = autoPlayNext,
                onCheckedChange = { autoPlayNext = it },
                modifier = Modifier.fillMaxWidth(),
            )

            SettingSwitch(
                title = "Субтитры по умолчанию",
                subtitle = "Включать субтитры при воспроизведении",
                checked = preferSubtitles,
                onCheckedChange = { preferSubtitles = it },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(24.dp))

            if (loggedIn != null && !loggedIn.isDemo) {
                Button(
                    onClick = { viewModel.checkAvailability(loggedIn.serverUrl) },
                    enabled = !checkState.checking,
                ) {
                    Text(if (checkState.checking) "Проверка доступности…" else "Проверить доступность сервера")
                }
                checkState.availableText?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF66BB6A),
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                checkState.errorText?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFF6B6B),
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                Spacer(Modifier.height(24.dp))
            }

            Button(onClick = { scope.launch { sessionManager.clear() } }) {
                Text("Сменить пользователя / выйти")
            }
        }
    }
}

@Composable
private fun SettingInfo(title: String, subtitle: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, color = JellyTvColors.TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = JellyTvColors.TextSecondary)
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.02f else 1f,
        label = "settingScale",
    )
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .padding(vertical = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (focused) 12.dp else 0.dp, shape)
            .clip(shape)
            .background(if (focused) JellyTvColors.FocusSurface else JellyTvColors.Surface)
            .border(
                width = 3.dp,
                color = if (focused) JellyTvColors.Accent else Color.Transparent,
                shape = shape,
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                color = if (focused) JellyTvColors.AccentSoft else JellyTvColors.TextPrimary,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (focused) JellyTvColors.TextPrimary else JellyTvColors.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Spacer(Modifier.width(24.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}
