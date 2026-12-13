package com.shah.jellytv.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.shah.jellytv.core.data.JellyfinService
import com.shah.jellytv.core.session.SessionManager
import com.shah.jellytv.ui.components.JellyTvTextField
import com.shah.jellytv.ui.theme.JellyTvColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

sealed interface AuthStatus {
    data object Idle : AuthStatus
    data object Checking : AuthStatus
    data class Available(
        val serverName: String,
        val version: String?,
        val responseTimeMs: Long,
    ) : AuthStatus

    data class Unavailable(val message: String) : AuthStatus
}

data class AuthUiState(
    val serverUrl: String = "",
    val status: AuthStatus = AuthStatus.Idle,
    val username: String = "",
    val password: String = "",
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
)

class AuthViewModel(
    private val jellyfinService: JellyfinService,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state

    fun onUrlChange(value: String) = _state.update {
        it.copy(serverUrl = value, status = AuthStatus.Idle, loginError = null)
    }

    fun onUsernameChange(value: String) = _state.update { it.copy(username = value, loginError = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, loginError = null) }

    fun checkAvailability() {
        if (_state.value.status == AuthStatus.Checking) return
        viewModelScope.launch {
            _state.update { it.copy(status = AuthStatus.Checking, loginError = null) }
            try {
                val probe = jellyfinService.checkAvailability(_state.value.serverUrl)
                _state.update {
                    it.copy(
                        serverUrl = probe.serverUrl,
                        status = AuthStatus.Available(
                            serverName = probe.serverName,
                            version = probe.version,
                            responseTimeMs = probe.responseTimeMs,
                        ),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _state.update {
                    it.copy(status = AuthStatus.Unavailable(TIMEOUT_MESSAGE))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update {
                    it.copy(status = AuthStatus.Unavailable(JellyfinService.describeError(e)))
                }
            }
        }
    }

    fun login() {
        val s = _state.value
        if (s.isLoggingIn || s.username.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isLoggingIn = true, loginError = null) }
            try {
                jellyfinService.login(s.serverUrl, s.username, s.password)
            } catch (e: TimeoutCancellationException) {
                _state.update {
                    it.copy(isLoggingIn = false, loginError = TIMEOUT_MESSAGE)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        isLoggingIn = false,
                        loginError = JellyfinService.describeError(e),
                    )
                }
            }
        }
    }

    fun demo() {
        viewModelScope.launch { sessionManager.saveDemo() }
    }

    private companion object {
        const val TIMEOUT_MESSAGE = "Сервер не отвечает (превышено время ожидания)"
    }
}

private enum class AuthField { URL, USERNAME, PASSWORD }

private class FieldScrollState {
    val requester: BringIntoViewRequester = BringIntoViewRequester()
    var size: IntSize = IntSize.Zero
}

@Composable
fun AuthScreen(viewModel: AuthViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    val urlFocus = remember { FocusRequester() }
    val usernameFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    var focusedField by remember { mutableStateOf<AuthField?>(null) }
    val urlScroll = remember { FieldScrollState() }
    val usernameScroll = remember { FieldScrollState() }
    val passwordScroll = remember { FieldScrollState() }
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    // Некоторые ТВ-клавиатуры (Gboard на Android TV) перекрывают нижнюю часть
    // экрана, но сообщают нулевой IME-inset — резервируем место под них вручную.
    val extraRevealPx = with(density) {
        if (imeBottom > 0) 16.dp.roundToPx() else 300.dp.roundToPx()
    }

    LaunchedEffect(focusedField, extraRevealPx) {
        val helper = when (focusedField) {
            AuthField.URL -> urlScroll
            AuthField.USERNAME -> usernameScroll
            AuthField.PASSWORD -> passwordScroll
            null -> return@LaunchedEffect
        }
        withFrameNanos { }
        withFrameNanos { }
        if (helper.size != IntSize.Zero) {
            helper.requester.bringIntoView(
                Rect(
                    left = 0f,
                    top = 0f,
                    right = helper.size.width.toFloat(),
                    bottom = helper.size.height + extraRevealPx.toFloat(),
                ),
            )
        }
    }

    fun fieldModifier(field: AuthField, helper: FieldScrollState): Modifier =
        Modifier
            .onSizeChanged { helper.size = it }
            .bringIntoViewRequester(helper.requester)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    focusedField = field
                } else if (focusedField == field) {
                    focusedField = null
                }
            }

    LaunchedEffect(Unit) { urlFocus.requestFocus() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 48.dp)
                .heightIn(min = (maxHeight - 96.dp).coerceAtLeast(0.dp))
                .width(560.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "JellyTV",
                style = MaterialTheme.typography.displayLarge,
                color = JellyTvColors.Accent,
            )
            Text(
                text = "Клиент Jellyfin для Android TV",
                style = MaterialTheme.typography.bodyLarge,
                color = JellyTvColors.TextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
            )

            JellyTvTextField(
                value = state.serverUrl,
                onValueChange = viewModel::onUrlChange,
                label = "Адрес сервера",
                placeholder = "http://192.168.1.10:8096",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.checkAvailability() }),
                modifier = Modifier
                    .focusRequester(urlFocus)
                    .then(fieldModifier(AuthField.URL, urlScroll)),
            )

            Spacer(Modifier.height(14.dp))

            val checking = state.status == AuthStatus.Checking
            Button(
                onClick = viewModel::checkAvailability,
                enabled = state.serverUrl.isNotBlank() && !checking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (checking) "Проверка доступности…" else "Проверить доступность")
            }

            when (val status = state.status) {
                is AuthStatus.Unavailable -> Text(
                    text = "Сервер недоступен: ${status.message}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFF6B6B),
                    modifier = Modifier.padding(top = 12.dp),
                )

                is AuthStatus.Available -> {
                    Text(
                        text = "Сервер доступен: ${status.serverName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF66BB6A),
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    Text(
                        text = buildString {
                            status.version?.let { append("Jellyfin $it") }
                            if (isNotEmpty()) append("  ·  ")
                            append("${status.responseTimeMs} мс")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = JellyTvColors.TextSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
                    )

                    LaunchedEffect(Unit) { usernameFocus.requestFocus() }

                    JellyTvTextField(
                        value = state.username,
                        onValueChange = viewModel::onUsernameChange,
                        label = "Имя пользователя",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = { passwordFocus.requestFocus() },
                        ),
                        modifier = Modifier
                            .focusRequester(usernameFocus)
                            .then(fieldModifier(AuthField.USERNAME, usernameScroll)),
                    )
                    Spacer(Modifier.height(10.dp))
                    JellyTvTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Пароль",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { viewModel.login() }),
                        modifier = Modifier
                            .focusRequester(passwordFocus)
                            .then(fieldModifier(AuthField.PASSWORD, passwordScroll)),
                    )
                    state.loginError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFF6B6B),
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = viewModel::login,
                        enabled = !state.isLoggingIn && state.username.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (state.isLoggingIn) "Входим…" else "Войти")
                    }
                }

                else -> Unit
            }

            Spacer(Modifier.height(28.dp))
            OutlinedButton(
                onClick = viewModel::demo,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Демо-режим (без сервера)")
            }
            Spacer(Modifier.height(if (focusedField != null) 280.dp else 24.dp))
        }
    }
}
