package com.lostf1sh.pixelplayeross.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.data.preferences.ToListenPreferences
import com.lostf1sh.pixelplayeross.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The "To listen" list. Albums are looked up by id rather than taken from the library list,
 * so a tagged album still shows even when the complete-albums filter hides it there.
 */
@HiltViewModel
class ToListenViewModel @Inject constructor(
    private val toListenPreferences: ToListenPreferences,
    musicRepository: MusicRepository,
) : ViewModel() {

    val albumIds: StateFlow<List<Long>> = toListenPreferences.albumIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val albums: StateFlow<List<Album>> = toListenPreferences.albumIds
        .flatMapLatest { ids ->
            if (ids.isEmpty()) {
                flowOf(emptyList())
            } else {
                // Deleted albums resolve to null and simply drop out.
                combine(ids.map(musicRepository::getAlbumById)) { found -> found.filterNotNull() }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggle(albumId: Long) {
        viewModelScope.launch { toListenPreferences.toggle(albumId) }
    }
}
