package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AuthSession
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.nexoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexora_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val AUTO_PLAY = booleanPreferencesKey("auto_play")
        val DATA_SAVER = booleanPreferencesKey("data_saver")
        val CACHE_LIMIT_MB = intPreferencesKey("cache_limit_mb")
    }

    val sessionFlow: Flow<AuthSession?> = context.nexoraDataStore.data.map { prefs ->
        val access = prefs[Keys.ACCESS_TOKEN]
        val refresh = prefs[Keys.REFRESH_TOKEN]
        val userId = prefs[Keys.USER_ID]
        val email = prefs[Keys.USER_EMAIL]
        if (!access.isNullOrBlank() && !refresh.isNullOrBlank() && !userId.isNullOrBlank()) {
            AuthSession(
                accessToken = access,
                refreshToken = refresh,
                userId = userId,
                email = email ?: ""
            )
        } else {
            null
        }
    }

    val settingsFlow: Flow<UserSettings> = context.nexoraDataStore.data.map { prefs ->
        UserSettings(
            autoPlay = prefs[Keys.AUTO_PLAY] ?: true,
            dataSaverMode = prefs[Keys.DATA_SAVER] ?: false,
            cacheLimitMb = prefs[Keys.CACHE_LIMIT_MB] ?: 150
        )
    }

    suspend fun getCurrentSession(): AuthSession? = sessionFlow.first()

    suspend fun saveSession(session: AuthSession) {
        context.nexoraDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.USER_EMAIL] = session.email
        }
    }

    suspend fun clearSession() {
        context.nexoraDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
        }
    }

    suspend fun updateSettings(autoPlay: Boolean, dataSaverMode: Boolean, cacheLimitMb: Int) {
        context.nexoraDataStore.edit { prefs ->
            prefs[Keys.AUTO_PLAY] = autoPlay
            prefs[Keys.DATA_SAVER] = dataSaverMode
            prefs[Keys.CACHE_LIMIT_MB] = cacheLimitMb.coerceIn(50, 500)
        }
    }
}
