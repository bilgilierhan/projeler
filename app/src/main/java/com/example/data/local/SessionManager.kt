package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "haberai_session")

class SessionManager(private val context: Context) {
    private val keyLoggedInUserId = stringPreferencesKey("logged_in_user_id")
    private val keyDarkMode = booleanPreferencesKey("dark_mode")
    private val keyUseSystemTheme = booleanPreferencesKey("use_system_theme")

    val loggedInUserIdFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[keyLoggedInUserId]?.takeIf { it.isNotBlank() }
    }

    val darkThemePreferenceFlow: Flow<Boolean?> = context.sessionDataStore.data.map { prefs ->
        val useSystem = prefs[keyUseSystemTheme] ?: true
        if (useSystem) null else (prefs[keyDarkMode] ?: false)
    }

    suspend fun setLoggedInUserId(userId: String?) {
        context.sessionDataStore.edit { prefs ->
            if (userId.isNullOrBlank()) {
                prefs.remove(keyLoggedInUserId)
            } else {
                prefs[keyLoggedInUserId] = userId
            }
        }
    }

    suspend fun setDarkThemeOverride(darkMode: Boolean?) {
        context.sessionDataStore.edit { prefs ->
            if (darkMode == null) {
                prefs[keyUseSystemTheme] = true
            } else {
                prefs[keyUseSystemTheme] = false
                prefs[keyDarkMode] = darkMode
            }
        }
    }
}
