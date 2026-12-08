package com.lostf1sh.pixelplayeross.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.size.Size
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Artist
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.data.preferences.SpeedDialKind
import com.lostf1sh.pixelplayeross.data.preferences.SpeedDialPin
import com.lostf1sh.pixelplayeross.presentation.components.ChromeAquaPill
import com.lostf1sh.pixelplayeross.presentation.components.ChromeGhostButton
import com.lostf1sh.pixelplayeross.presentation.components.ChromePlayPauseButton
import com.lostf1sh.pixelplayeross.presentation.components.CoverFlow
import com.lostf1sh.pixelplayeross.presentation.components.FollowPlayingEffect
import com.lostf1sh.pixelplayeross.presentation.components.SmartImage
import com.lostf1sh.pixelplayeross.presentation.components.rememberCoverFlowState
import com.lostf1sh.pixelplayeross.presentation.components.subcomps.EnhancedSongListItem
import com.lostf1sh.pixelplayeross.presentation.viewmodel.ArtistAlbumSection
import com.lostf1sh.pixelplayeross.presentation.viewmodel.SpeedDialViewModel
import com.lostf1sh.pixelplayeross.ui.theme.ChromeNightColors
import com.lostf1sh.pixelplayeross.ui.theme.MichromaFamily

private const val SONGS_PREVIEW = 5

/**
 * The Chrome Night artist page: one plain list instead of the collapsing header. Round portrait
 * with a reflection, the name in Michroma, Shuffle / Play / Pin, the artist's songs, and their
 * albums in a small Cover Flow.
 */
@Composable
internal fun ChromeArtistContent(
    artist: Artist,
    imageUrl: String?,
    songs: List<Song>,
    playCounts: Map<String, Int>,
    albumSections: List<ArtistAlbumSection>,
    currentSongId: String?,
    currentAlbumId: Long?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onShuffle: () -> Unit,
    onPlayPause: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenAlbum: (ArtistAlbumSection) -> Unit,
    speedDialViewModel: SpeedDialViewModel = hiltViewModel(),
) {
    val pins by speedDialViewModel.pins.collectAsStateWithLifecycle()
    val pin = remember(artist.id) { SpeedDialPin(SpeedDialKind.Artist, artist.id.toString()) }
    val isPinned = pin in pins

    val albums = remember(albumSections) { albumSections.filter { it.songs.isNotEmpty() } }
    val isPlayingHere = isPlaying && songs.any { it.id == currentSongId }
    var showAllSongs by rememberSaveable(artist.id) { mutableStateOf(false) }
    // Most-played first (all-time plays); unplayed songs keep their library order after them.
    val hasPlays = remember(songs, playCounts) { songs.any { (playCounts[it.id] ?: 0) > 0 } }
    val rankedSongs = remember(songs, playCounts) {
        if (hasPlays) songs.sortedByDescending { playCounts[it.id] ?: 0 } else songs
    }
    val shownSongs = if (showAllSongs) rankedSongs else rankedSongs.take(SONGS_PREVIEW)

    val flowState = rememberCoverFlowState()
    val playingAlbumIndex = remember(albums, currentAlbumId) { albums.indexOfFirst { it.albumId == currentAlbumId } }
    FollowPlayingEffect(flowState, playingAlbumIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp)
    ) {
        item(key = "chrome_artist_header", contentType = "chrome_artist_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ChromeGhostButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.coverflow_cd_back),
                            tint = ChromeNightColors.Text,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    ChromeGhostButton(onClick = { speedDialViewModel.toggle(pin) }) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = stringResource(
                                if (isPinned) R.string.speed_dial_unpin else R.string.speed_dial_pin
                            ),
                            tint = if (isPinned) ChromeNightColors.Accent else ChromeNightColors.Text,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Portrait with a short reflection fading into the background.
                Box(Modifier.padding(top = 4.dp).size(132.dp)) {
                    SmartImage(
                        model = imageUrl,
                        contentDescription = artist.name,
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                        targetSize = Size(400, 400)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 132.dp, height = 34.dp)
                        .clipToBounds()
                ) {
                    SmartImage(
                        model = imageUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .wrapContentSize(Alignment.TopCenter, unbounded = true)
                            .size(132.dp)
                            .graphicsLayer {
                                scaleY = -1f
                                alpha = 0.22f
                            },
                        shape = CircleShape,
                        targetSize = Size(400, 400)
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to ChromeNightColors.Void.copy(alpha = 0.3f),
                                    1f to ChromeNightColors.Void
                                )
                            )
                    )
                }

                Text(
                    text = stringResource(R.string.chrome_artist_label),
                    fontFamily = MichromaFamily,
                    fontSize = 10.sp,
                    letterSpacing = 3.sp,
                    color = ChromeNightColors.Muted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = artist.name,
                    fontFamily = MichromaFamily,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    letterSpacing = 1.sp,
                    color = ChromeNightColors.Text,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = buildList {
                        add(pluralStringResource(R.plurals.coverflow_track_count, songs.size, songs.size))
                        if (albums.isNotEmpty()) {
                            add(pluralStringResource(R.plurals.coverflow_album_count, albums.size, albums.size))
                        }
                    }.joinToString(" · "),
                    fontSize = 12.sp,
                    color = ChromeNightColors.Muted
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChromeAquaPill(onClick = onShuffle, enabled = songs.isNotEmpty()) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.chrome_shuffle), fontSize = 14.sp)
                    }
                    ChromePlayPauseButton(
                        isPlaying = isPlayingHere,
                        onClick = onPlayPause,
                        enabled = songs.isNotEmpty()
                    )
                }
                Spacer(Modifier.height(22.dp))
            }
        }

        if (songs.isNotEmpty()) {
            item(key = "chrome_artist_songs_label", contentType = "chrome_label") {
                SectionLabel(
                    text = stringResource(if (hasPlays) R.string.chrome_top_songs_label else R.string.chrome_songs_label),
                    action = if (songs.size > SONGS_PREVIEW) {
                        stringResource(if (showAllSongs) R.string.chrome_show_less else R.string.chrome_see_all)
                    } else null,
                    onAction = { showAllSongs = !showAllSongs }
                )
            }
            itemsIndexed(shownSongs, key = { _, song -> "chrome_artist_song_${song.id}" }, contentType = { _, _ -> "song" }) { index, song ->
                val plays = playCounts[song.id] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (plays > 0) "${index + 1}" else "",
                        fontFamily = MichromaFamily,
                        fontSize = 12.sp,
                        color = ChromeNightColors.Accent,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(30.dp)
                    )
                EnhancedSongListItem(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    song = song,
                    isPlaying = isPlaying,
                    isCurrentSong = song.id == currentSongId,
                    onMoreOptionsClick = { onSongMore(it) },
                    onClick = { onSongClick(song) }
                )
                }
            }
        }

        if (albums.isNotEmpty()) {
            item(key = "chrome_artist_albums", contentType = "chrome_albums") {
                Column(Modifier.fillMaxWidth().padding(top = 22.dp)) {
                    SectionLabel(text = stringResource(R.string.chrome_albums_label))
                    CoverFlow(
                        items = albums,
                        itemKey = { it.albumId },
                        state = flowState,
                        maxItemSize = 140.dp,
                        reflectionColor = ChromeNightColors.Void,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        onActiveItemClick = { index -> albums.getOrNull(index)?.let(onOpenAlbum) }
                    ) { section, _ ->
                        SmartImage(
                            model = section.albumArtUriString ?: section.songs.firstOrNull()?.albumArtUriString,
                            contentDescription = section.title,
                            modifier = Modifier.fillMaxSize(),
                            targetSize = Size(420, 420)
                        )
                    }
                    val centred = albums.getOrNull(flowState.currentIndex)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = centred != null) { centred?.let(onOpenAlbum) }
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = centred?.title.orEmpty(),
                            fontSize = 15.sp,
                            color = ChromeNightColors.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = centred?.year?.takeIf { it > 0 }?.toString().orEmpty(),
                            fontSize = 12.sp,
                            color = ChromeNightColors.Muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontFamily = MichromaFamily,
            fontSize = 10.sp,
            letterSpacing = 2.8.sp,
            color = ChromeNightColors.Muted,
            modifier = Modifier.weight(1f)
        )
        if (action != null) {
            TextButton(onClick = onAction) {
                Text(action, fontSize = 12.sp, color = ChromeNightColors.Accent)
            }
        }
    }
}
