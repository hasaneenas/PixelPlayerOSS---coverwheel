package com.lostf1sh.pixelplayeross.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.speedDialDataStore: DataStore<Preferences> by preferencesDataStore(name = "speed_dial")

/** What a speed dial tile points at. */
enum class SpeedDialKind(val prefix: String) {
    Song("song"),
    Album("album"),
    Artist("artist"),
    Playlist("playlist");

    companion object {
        fun fromPrefix(prefix: String): SpeedDialKind? = entries.firstOrNull { it.prefix == prefix }
    }
}

/** One pinned item. [id] is the library id as a string (songs and playlists use strings). */
data class SpeedDialPin(val kind: SpeedDialKind, val id: String) {
    fun encode(): String = "${kind.prefix}:$id"

    companion object {
        fun decode(raw: String): SpeedDialPin? {
            val colon = raw.indexOf(':')
            if (colon <= 0 || colon == raw.lastIndex) return null
            val kind = SpeedDialKind.fromPrefix(raw.substring(0, colon)) ?: return null
            return SpeedDialPin(kind, raw.substring(colon + 1))
        }
    }
}

/**
 * Pins for the Home speed dial, in display order. Kept in their own store because the ids
 * belong to this device's library.
 */
@Singleton
class SpeedDialPreferences internal constructor(
    private val dataStore: DataStore<Preferences>,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.speedDialDataStore)

    private val pinsKey = stringPreferencesKey("speed_dial_pins_v1")
    private val json = Json { ignoreUnknownKeys = true }

    val pins: Flow<List<SpeedDialPin>> = dataStore.data.map { prefs -> decode(prefs[pinsKey]) }

    suspend fun update(transform: (List<SpeedDialPin>) -> List<SpeedDialPin>) {
        dataStore.edit { prefs ->
            val next = transform(decode(prefs[pinsKey])).distinct().take(MAX_PINS)
            prefs[pinsKey] = json.encodeToString(next.map { it.encode() })
        }
    }

    private fun decode(raw: String?): List<SpeedDialPin> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }
            .getOrDefault(emptyList())
            .mapNotNull(SpeedDialPin::decode)
    }

    companion object {
        /** Three pages of nine, like YouTube Music. */
        const val MAX_PINS = 27
    }
}
