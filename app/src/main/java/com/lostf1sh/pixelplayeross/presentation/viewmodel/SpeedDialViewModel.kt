package com.lostf1sh.pixelplayeross.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lostf1sh.pixelplayeross.data.model.Playlist
import com.lostf1sh.pixelplayeross.data.preferences.PlaylistPreferencesRepository
import com.lostf1sh.pixelplayeross.data.preferences.SpeedDialPin
import com.lostf1sh.pixelplayeross.data.preferences.SpeedDialPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SpeedDialViewModel @Inject constructor(
    private val speedDialPreferences: SpeedDialPreferences,
    playlistPreferencesRepository: PlaylistPreferencesRepository,
) : ViewModel() {

    val pins: StateFlow<List<SpeedDialPin>> = speedDialPreferences.pins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<Playlist>> = playlistPreferencesRepository.userPlaylistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggle(pin: SpeedDialPin) = viewModelScope.launch {
        speedDialPreferences.update { current -> if (pin in current) current - pin else current + pin }
    }

    fun unpin(pin: SpeedDialPin) = viewModelScope.launch {
        speedDialPreferences.update { it - pin }
    }

    /** Moves a pin one place towards the start ([delta] = -1) or the end (+1). */
    fun move(pin: SpeedDialPin, delta: Int) = viewModelScope.launch {
        speedDialPreferences.update { current ->
            val from = current.indexOf(pin)
            val to = from + delta
            if (from < 0 || to !in current.indices) {
                current
            } else {
                current.toMutableList().apply { add(to, removeAt(from)) }
            }
        }
    }
}
