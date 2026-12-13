package com.shah.jellytv.core.session

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Состояние авторизации в приложении. */
sealed interface SessionState {
    /** Ещё читаем DataStore. */
    data object Loading : SessionState

    /** Сессии нет — показываем экран входа. */
    data object LoggedOut : SessionState

    data class LoggedIn(
        val serverUrl: String,
        val token: String,
        val userId: String,
        val userName: String,
        val isDemo: Boolean,
    ) : SessionState
}

private val Context.sessionStore by preferencesDataStore(name = "jellytv_session")

class SessionManager(private val context: Context) {

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val IS_DEMO = booleanPreferencesKey("is_demo")
    }

    val sessionFlow: Flow<SessionState> = context.sessionStore.data.map { prefs ->
        val server = prefs[Keys.SERVER_URL]
        val token = prefs[Keys.TOKEN]
        if (server == null || token == null) {
            SessionState.LoggedOut
        } else {
            SessionState.LoggedIn(
                serverUrl = server,
                token = token,
                userId = prefs[Keys.USER_ID].orEmpty(),
                userName = prefs[Keys.USER_NAME].orEmpty(),
                isDemo = prefs[Keys.IS_DEMO] ?: false,
            )
        }
    }

    suspend fun current(): SessionState = sessionFlow.first()

    suspend fun save(
        serverUrl: String,
        token: String,
        userId: String,
        userName: String,
        isDemo: Boolean,
    ) {
        context.sessionStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = serverUrl
            prefs[Keys.TOKEN] = token
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USER_NAME] = userName
            prefs[Keys.IS_DEMO] = isDemo
        }
    }

    suspend fun saveDemo() {
        save(
            serverUrl = "demo://local",
            token = "demo",
            userId = "demo-user",
            userName = "Демо",
            isDemo = true,
        )
    }

    suspend fun clear() {
        context.sessionStore.edit { it.clear() }
    }
}
