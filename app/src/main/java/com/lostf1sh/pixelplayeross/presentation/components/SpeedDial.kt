package com.lostf1sh.pixelplayeross.presentation.components

import com.lostf1sh.pixelplayeross.ui.theme.LocalChromeNight
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.size.Size
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.data.model.Artist
import com.lostf1sh.pixelplayeross.data.model.Playlist
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.data.preferences.SpeedDialKind
import com.lostf1sh.pixelplayeross.data.preferences.SpeedDialPin
import com.lostf1sh.pixelplayeross.data.preferences.SpeedDialPreferences
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateSafely
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.SpeedDialViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val TILES_PER_PAGE = 9

/** A pin resolved against the library. Pins whose item is gone are skipped. */
sealed interface SpeedDialTile {
    val pin: SpeedDialPin
    val title: String

    data class SongTile(override val pin: SpeedDialPin, val song: Song) : SpeedDialTile {
        override val title get() = song.title
    }

    data class AlbumTile(override val pin: SpeedDialPin, val album: Album) : SpeedDialTile {
        override val title get() = album.title
    }

    data class ArtistTile(
        override val pin: SpeedDialPin,
        val artist: Artist,
        val image: String?,
        val songs: List<Song>,
    ) : SpeedDialTile {
        override val title get() = artist.name
    }

    data class PlaylistTile(
        override val pin: SpeedDialPin,
        val playlist: Playlist,
        val covers: List<String>,
        val songs: List<Song>,
    ) : SpeedDialTile {
        override val title get() = playlist.name
    }
}

private fun resolveTiles(
    pins: List<SpeedDialPin>,
    songs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<Playlist>,
): List<SpeedDialTile> {
    if (pins.isEmpty()) return emptyList()
    val songsById = songs.associateBy { it.id }
    val albumsById = albums.associateBy { it.id.toString() }
    val artistsById = artists.associateBy { it.id.toString() }
    val playlistsById = playlists.associateBy { it.id }
    return pins.mapNotNull { pin ->
        when (pin.kind) {
            SpeedDialKind.Song -> songsById[pin.id]?.let { SpeedDialTile.SongTile(pin, it) }
            SpeedDialKind.Album -> albumsById[pin.id]?.let { SpeedDialTile.AlbumTile(pin, it) }
            SpeedDialKind.Artist -> artistsById[pin.id]?.let { artist ->
                val artistSongs = songs.filter { it.artistId == artist.id }
                SpeedDialTile.ArtistTile(
                    pin = pin,
                    artist = artist,
                    image = artist.customImageUri ?: artist.imageUrl
                        ?: artistSongs.firstNotNullOfOrNull { it.albumArtUriString },
                    songs = artistSongs
                )
            }
            SpeedDialKind.Playlist -> playlistsById[pin.id]?.let { playlist ->
                val playlistSongs = playlist.songIds.mapNotNull { songsById[it] }
                SpeedDialTile.PlaylistTile(
                    pin = pin,
                    playlist = playlist,
                    covers = playlistSongs.mapNotNull { it.albumArtUriString }.distinct().take(4),
                    songs = playlistSongs
                )
            }
        }
    }
}

/**
 * YouTube Music-style speed dial: pinned songs, albums, artists and playlists in pages of
 * nine. Tap a tile to play it, tap the arrow to open it, long-press to move or unpin.
 */
@Composable
fun SpeedDialSection(
    navController: NavController,
    playerViewModel: PlayerViewModel,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier,
    speedDialViewModel: SpeedDialViewModel = hiltViewModel(),
) {
    val pins by speedDialViewModel.pins.collectAsStateWithLifecycle()
    val playlists by speedDialViewModel.playlists.collectAsStateWithLifecycle()
    val songs by playerViewModel.allSongsFlow.collectAsStateWithLifecycle()
    val albums by playerViewModel.albumsFlow.collectAsStateWithLifecycle()
    val artists by playerViewModel.artistsFlow.collectAsStateWithLifecycle()
    val currentSong by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState.map { it.currentSong }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)

    val tiles by produceState(emptyList<SpeedDialTile>(), pins, songs, albums, artists, playlists) {
        value = withContext(Dispatchers.Default) { resolveTiles(pins, songs, albums, artists, playlists) }
    }

    var showPicker by rememberSaveable { mutableStateOf(false) }
    val canAddMore = pins.size < SpeedDialPreferences.MAX_PINS

    fun playTile(tile: SpeedDialTile) {
        when (tile) {
            is SpeedDialTile.SongTile -> playerViewModel.showAndPlaySong(tile.song)
            is SpeedDialTile.AlbumTile -> playerViewModel.playAlbum(tile.album)
            is SpeedDialTile.ArtistTile -> tile.songs.shuffled().let { shuffled ->
                shuffled.firstOrNull()?.let { playerViewModel.showAndPlaySong(it, shuffled, tile.artist.name) }
            }
            is SpeedDialTile.PlaylistTile -> tile.songs.firstOrNull()?.let {
                playerViewModel.showAndPlaySong(it, tile.songs, tile.playlist.name)
            }
        }
    }

    fun openTile(tile: SpeedDialTile) {
        val route = when (tile) {
            is SpeedDialTile.SongTile -> Screen.AlbumDetail.createRoute(tile.song.albumId)
            is SpeedDialTile.AlbumTile -> Screen.AlbumDetail.createRoute(tile.album.id)
            is SpeedDialTile.ArtistTile -> Screen.ArtistDetail.createRoute(tile.artist.id)
            is SpeedDialTile.PlaylistTile -> Screen.PlaylistDetail.createRoute(tile.playlist.id)
        }
        navController.navigateSafely(route)
    }

    fun isPlaying(tile: SpeedDialTile): Boolean {
        val song = currentSong ?: return false
        return when (tile) {
            is SpeedDialTile.SongTile -> tile.song.id == song.id
            is SpeedDialTile.AlbumTile -> tile.album.id == song.albumId
            is SpeedDialTile.ArtistTile -> tile.artist.id == song.artistId
            is SpeedDialTile.PlaylistTile -> false
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.speed_dial_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onShuffleAll) {
                Icon(Icons.Rounded.Shuffle, stringResource(R.string.speed_dial_cd_shuffle_all))
            }
            FilledTonalIconButton(onClick = { showPicker = true }) {
                Icon(Icons.Rounded.Add, stringResource(R.string.speed_dial_cd_add))
            }
        }
        Spacer(Modifier.height(8.dp))

        // Tiles plus a trailing "add" tile while there is room for more pins.
        val slots: List<SpeedDialTile?> = if (canAddMore) tiles + null else tiles
        val pageCount = ((slots.size + TILES_PER_PAGE - 1) / TILES_PER_PAGE).coerceAtLeast(1)
        val pagerState = rememberPagerState { pageCount }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 12.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
        ) { page ->
            val pageSlots = slots.drop(page * TILES_PER_PAGE).take(TILES_PER_PAGE)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until 3) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (col in 0 until 3) {
                            val slotIndex = row * 3 + col
                            val cellModifier = Modifier.weight(1f).aspectRatio(1f)
                            val slot = pageSlots.getOrNull(slotIndex)
                            if (slotIndex >= pageSlots.size) {
                                Spacer(cellModifier)
                            } else if (slot == null) {
                                AddTile(
                                    showHint = tiles.isEmpty(),
                                    onClick = { showPicker = true },
                                    modifier = cellModifier
                                )
                            } else {
                                val globalIndex = page * TILES_PER_PAGE + slotIndex
                                SpeedDialTileView(
                                    tile = slot,
                                    isPlaying = isPlaying(slot),
                                    canMoveEarlier = globalIndex > 0,
                                    canMoveLater = globalIndex < tiles.lastIndex,
                                    onPlay = { playTile(slot) },
                                    onOpen = { openTile(slot) },
                                    onMove = { delta -> speedDialViewModel.move(slot.pin, delta) },
                                    onUnpin = { speedDialViewModel.unpin(slot.pin) },
                                    modifier = cellModifier
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pageCount > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pageCount) { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == index) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                }
                            )
                    )
                }
            }
        }
    }

    if (showPicker) {
        SpeedDialPicker(
            pins = pins,
            songs = songs,
            albums = albums,
            artists = artists,
            playlists = playlists,
            onToggle = { speedDialViewModel.toggle(it) },
            onDismiss = { showPicker = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpeedDialTileView(
    tile: SpeedDialTile,
    isPlaying: Boolean,
    canMoveEarlier: Boolean,
    canMoveLater: Boolean,
    onPlay: () -> Unit,
    onOpen: () -> Unit,
    onMove: (Int) -> Unit,
    onUnpin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val chromeNight = LocalChromeNight.current
    val shape = RoundedCornerShape(if (chromeNight) 6.dp else 10.dp)
    val hasArrow = tile !is SpeedDialTile.SongTile

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    when {
                        !isPlaying -> Modifier
                        chromeNight -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                        else -> Modifier.border(3.dp, Color.White, shape)
                    }
                )
                .combinedClickable(onClick = onPlay, onLongClick = { menuOpen = true })
        ) {
            TileArtwork(tile)
            // Legibility gradient under the title.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.75f)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 8.dp, bottom = 6.dp, end = if (hasArrow) 0.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tile.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasArrow) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.speed_dial_cd_open, tile.title),
                        tint = Color.White,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpen)
                            .padding(2.dp)
                    )
                }
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.speed_dial_open)) },
                onClick = { menuOpen = false; onOpen() }
            )
            if (canMoveEarlier) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.speed_dial_move_earlier)) },
                    onClick = { menuOpen = false; onMove(-1) }
                )
            }
            if (canMoveLater) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.speed_dial_move_later)) },
                    onClick = { menuOpen = false; onMove(1) }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.speed_dial_unpin)) },
                onClick = { menuOpen = false; onUnpin() }
            )
        }
    }
}

@Composable
private fun TileArtwork(tile: SpeedDialTile) {
    when (tile) {
        is SpeedDialTile.SongTile -> SmartImage(
            model = tile.song.albumArtUriString,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            targetSize = Size(360, 360)
        )
        is SpeedDialTile.AlbumTile -> SmartImage(
            model = tile.album.albumArtUriString,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            targetSize = Size(360, 360)
        )
        is SpeedDialTile.ArtistTile -> Box(Modifier.fillMaxSize().padding(10.dp)) {
            SmartImage(
                model = tile.image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                targetSize = Size(360, 360)
            )
        }
        is SpeedDialTile.PlaylistTile -> {
            val custom = tile.playlist.coverImageUri
            if (custom != null || tile.covers.size < 4) {
                SmartImage(
                    model = custom ?: tile.covers.firstOrNull(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    targetSize = Size(360, 360)
                )
            } else {
                // 2×2 mosaic of the first four distinct covers.
                Column(Modifier.fillMaxSize()) {
                    for (r in 0 until 2) {
                        Row(Modifier.weight(1f)) {
                            for (c in 0 until 2) {
                                SmartImage(
                                    model = tile.covers[r * 2 + c],
                                    contentDescription = null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    targetSize = Size(180, 180)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddTile(showHint: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(if (showHint) R.string.speed_dial_add_hint else R.string.speed_dial_add),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

private data class PickerRow(
    val pin: SpeedDialPin,
    val title: String,
    val subtitle: String,
    val image: String?,
    val round: Boolean,
)

/** Search the library and pin or unpin songs, albums, artists and playlists. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpeedDialPicker(
    pins: List<SpeedDialPin>,
    songs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<Playlist>,
    onToggle: (SpeedDialPin) -> Unit,
    onDismiss: () -> Unit,
) {
    var kind by rememberSaveable { mutableStateOf(SpeedDialKind.Playlist) }
    var query by rememberSaveable { mutableStateOf("") }
    val pinned = remember(pins) { pins.toSet() }
    val full = pins.size >= SpeedDialPreferences.MAX_PINS

    val rows by produceState(emptyList<PickerRow>(), kind, query, songs, albums, artists, playlists) {
        value = withContext(Dispatchers.Default) {
            val q = query.trim().lowercase()
            fun String.hit() = q.isEmpty() || lowercase().contains(q)
            when (kind) {
                SpeedDialKind.Song -> songs.asSequence()
                    .filter { it.title.hit() || it.artist.hit() || it.album.hit() }
                    .take(300)
                    .map { PickerRow(SpeedDialPin(kind, it.id), it.title, it.artist, it.albumArtUriString, false) }
                    .toList()
                SpeedDialKind.Album -> albums.asSequence()
                    .filter { it.title.hit() || it.artist.hit() }
                    .take(300)
                    .map { PickerRow(SpeedDialPin(kind, it.id.toString()), it.title, it.artist, it.albumArtUriString, false) }
                    .toList()
                SpeedDialKind.Artist -> artists.asSequence()
                    .filter { it.name.hit() }
                    .take(300)
                    .map { artist ->
                        PickerRow(
                            SpeedDialPin(kind, artist.id.toString()),
                            artist.name,
                            "",
                            artist.customImageUri ?: artist.imageUrl,
                            true
                        )
                    }
                    .toList()
                SpeedDialKind.Playlist -> playlists.asSequence()
                    .filter { it.name.hit() }
                    .take(300)
                    .map { PickerRow(SpeedDialPin(kind, it.id), it.name, "", it.coverImageUri, false) }
                    .toList()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.speed_dial_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${pins.size}/${SpeedDialPreferences.MAX_PINS}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.speed_dial_search)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SpeedDialKind.entries.toList()) { option ->
                    FilterChip(
                        selected = option == kind,
                        onClick = { kind = option },
                        label = {
                            Text(
                                stringResource(
                                    when (option) {
                                        SpeedDialKind.Song -> R.string.speed_dial_kind_songs
                                        SpeedDialKind.Album -> R.string.speed_dial_kind_albums
                                        SpeedDialKind.Artist -> R.string.speed_dial_kind_artists
                                        SpeedDialKind.Playlist -> R.string.speed_dial_kind_playlists
                                    }
                                )
                            )
                        }
                    )
                }
            }
            if (full) {
                Text(
                    text = pluralStringResource(
                        R.plurals.speed_dial_full,
                        SpeedDialPreferences.MAX_PINS,
                        SpeedDialPreferences.MAX_PINS
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(rows, key = { it.pin.encode() }) { row ->
                    val isPinned = row.pin in pinned
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isPinned || !full) { onToggle(row.pin) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmartImage(
                            model = row.image,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            shape = if (row.round) CircleShape else RoundedCornerShape(6.dp),
                            targetSize = Size(150, 150)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                row.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (row.subtitle.isNotEmpty()) {
                                Text(
                                    row.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            if (isPinned) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = stringResource(
                                if (isPinned) R.string.speed_dial_unpin else R.string.speed_dial_pin
                            ),
                            tint = if (isPinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}
