package com.lostf1sh.pixelplayeross.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import coil.size.Size
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.presentation.components.CoverFlow
import com.lostf1sh.pixelplayeross.presentation.components.MiniPlayerHeight
import com.lostf1sh.pixelplayeross.presentation.components.SmartImage
import com.lostf1sh.pixelplayeross.presentation.components.rememberCoverFlowState
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlaylistViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val PlaylistBackdrop = Color(0xFF0B0B0C)

/**
 * Cover Flow through every song in a playlist, in the playlist's current order. Tap the
 * centred cover to play the playlist from that song (or pause/resume it if it's playing).
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlaylistCoverFlowScreen(
    playlistId: String,
    navController: NavController,
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel,
) {
    LaunchedEffect(playlistId) { playlistViewModel.loadPlaylistDetails(playlistId) }
    val uiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
    val playlist = uiState.currentPlaylistDetails?.takeIf { it.id == playlistId }
    val songs = if (playlist != null) uiState.currentPlaylistSongs else emptyList()

    val currentSongId by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState.map { it.currentSong?.id }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)

    val flowState = rememberCoverFlowState()
    val scope = rememberCoroutineScope()

    // Start on the song that's playing, if it's in this playlist.
    var positioned by rememberSaveable(playlistId) { mutableStateOf(false) }
    LaunchedEffect(songs.isNotEmpty()) {
        if (!positioned && songs.isNotEmpty()) {
            val playingIndex = songs.indexOfFirst { it.id == currentSongId }
            if (playingIndex >= 0) flowState.snapToIndex(playingIndex)
            positioned = true
        }
    }

    val activeSong = songs.getOrNull(flowState.currentIndex)
    val queueName = playlist?.name ?: stringResource(R.string.coverflow_title)
    val bottomInset = MiniPlayerHeight +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlaylistBackdrop)
    ) {
        AnimatedContent(
            targetState = activeSong?.albumArtUriString,
            transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) },
            label = "playlistBackdrop",
            modifier = Modifier.fillMaxSize()
        ) { art ->
            if (art != null) {
                SmartImage(
                    model = art,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 0.45f }
                        .blur(60.dp),
                    targetSize = Size(200, 200)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to PlaylistBackdrop.copy(alpha = 0.55f),
                        0.5f to PlaylistBackdrop.copy(alpha = 0.75f),
                        1f to PlaylistBackdrop
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = bottomInset)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.coverflow_cd_back),
                        tint = Color.White
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = playlist?.name.orEmpty(),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (songs.isNotEmpty()) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.coverflow_track_count,
                                songs.size,
                                songs.size
                            ),
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                }
                IconButton(
                    enabled = songs.isNotEmpty(),
                    onClick = {
                        // Shuffle play, and glide to the first song of the shuffle.
                        val shuffled = songs.shuffled()
                        shuffled.firstOrNull()?.let { first ->
                            playerViewModel.showAndPlaySong(first, shuffled, queueName)
                            val index = songs.indexOf(first)
                            scope.launch { flowState.animateToIndex(index) }
                        }
                    }
                ) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.coverflow_cd_shuffle_playlist),
                        tint = Color.White
                    )
                }
            }

            if (songs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(
                            if (uiState.isLoading || playlist == null) {
                                R.string.coverflow_loading
                            } else {
                                R.string.coverflow_playlist_empty
                            }
                        ),
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            } else {
                CoverFlow(
                    items = songs,
                    // Duplicate songs in a playlist just share a key; Compose copes with that here.
                    itemKey = { it.id },
                    state = flowState,
                    reflectionColor = PlaylistBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    onActiveItemClick = { index ->
                        val song = songs[index]
                        if (song.id == currentSongId) {
                            playerViewModel.playPause()
                        } else {
                            playerViewModel.showAndPlaySong(song, songs, queueName)
                        }
                    }
                ) { song, _ ->
                    SmartImage(
                        model = song.albumArtUriString,
                        contentDescription = song.title,
                        modifier = Modifier.fillMaxSize(),
                        targetSize = Size(600, 600)
                    )
                }

                AnimatedContent(
                    targetState = activeSong,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 6 })
                    },
                    contentKey = { it?.id },
                    label = "songTitle",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) { song ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (song != null && song.id == currentSongId) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = stringResource(R.string.coverflow_now_playing),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = song?.title.orEmpty(),
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = listOfNotNull(song?.artist, song?.album)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
