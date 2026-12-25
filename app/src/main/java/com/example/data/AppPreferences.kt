package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.friendsBookDataStore by preferencesDataStore(name = "friendsbook_prefs")

class AppPreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val searchHistoryKey = stringSetPreferencesKey("search_history")
    private val guestModeKey = booleanPreferencesKey("guest_mode")

    val themeMode: Flow<ThemeMode> = context.friendsBookDataStore.data.map { prefs ->
        val raw = prefs[themeModeKey] ?: ThemeMode.SYSTEM.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val searchHistory: Flow<List<String>> = context.friendsBookDataStore.data.map { prefs ->
        prefs[searchHistoryKey]?.toList()?.sorted() ?: emptyList()
    }

    val isGuestMode: Flow<Boolean> = context.friendsBookDataStore.data.map { prefs ->
        prefs[guestModeKey] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.friendsBookDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.friendsBookDataStore.edit { prefs ->
            prefs[guestModeKey] = enabled
        }
    }

    suspend fun addSearchQuery(query: String) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return
        context.friendsBookDataStore.edit { prefs ->
            val current = prefs[searchHistoryKey]?.toMutableSet() ?: mutableSetOf()
            current.add(cleaned)
            prefs[searchHistoryKey] = current.take(12).toSet()
        }
    }

    suspend fun clearSearchHistory() {
        context.friendsBookDataStore.edit { prefs ->
            prefs.remove(searchHistoryKey)
        }
    }
}
