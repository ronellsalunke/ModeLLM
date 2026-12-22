package dev.ronellsalunke.modellm.data.settings

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

val Context.recentSearchesDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "recent_searches")

private const val MaxRecentSearches = 10
private const val Tag = "RecentSearchesRepo"

class RecentSearchesRepository(private val dataStore: DataStore<Preferences>) {

    val recentSearches: Flow<List<String>> =
        dataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .map { preferences -> decode(preferences[RECENT_SEARCHES]) }

    suspend fun add(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        editSafely { preferences ->
            val current = decode(preferences[RECENT_SEARCHES])
            val updated =
                buildList(MaxRecentSearches) {
                    add(trimmed)
                    current
                        .filterNot { it.equals(trimmed, ignoreCase = true) }
                        .take(MaxRecentSearches - 1)
                        .forEach(::add)
                }
            preferences[RECENT_SEARCHES] = Json.encodeToString(updated)
        }
    }

    suspend fun remove(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        editSafely { preferences ->
            val updated =
                decode(preferences[RECENT_SEARCHES])
                    .filterNot { it.equals(trimmed, ignoreCase = true) }
            if (updated.isEmpty()) {
                preferences.remove(RECENT_SEARCHES)
            } else {
                preferences[RECENT_SEARCHES] = Json.encodeToString(updated)
            }
        }
    }

    private suspend fun editSafely(transform: (MutablePreferences) -> Unit) {
        try {
            dataStore.edit(transform)
        } catch (error: IOException) {
            Log.w(Tag, "Failed to update recent searches", error)
        }
    }

    private fun decode(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private companion object {
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
    }
}
