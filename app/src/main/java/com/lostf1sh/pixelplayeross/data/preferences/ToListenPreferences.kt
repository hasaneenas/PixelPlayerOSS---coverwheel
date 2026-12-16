package com.lostf1sh.pixelplayeross.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.toListenDataStore: DataStore<Preferences> by preferencesDataStore(name = "to_listen")

/** Albums tagged "To listen", newest first. Stored as comma-separated album ids. */
@Singleton
class ToListenPreferences internal constructor(
    private val dataStore: DataStore<Preferences>,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.toListenDataStore)

    private val key = stringPreferencesKey("to_listen_album_ids_v1")

    val albumIds: Flow<List<Long>> = dataStore.data
        .map { prefs -> decode(prefs[key]) }
        .distinctUntilChanged()

    /** Adds the album at the front, or removes it if it is already tagged. */
    suspend fun toggle(albumId: Long) {
        dataStore.edit { prefs ->
            val current = decode(prefs[key])
            val next = if (albumId in current) current - albumId else listOf(albumId) + current
            prefs[key] = next.joinToString(",")
        }
    }

    private fun decode(raw: String?): List<Long> =
        raw?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.distinct().orEmpty()
}
