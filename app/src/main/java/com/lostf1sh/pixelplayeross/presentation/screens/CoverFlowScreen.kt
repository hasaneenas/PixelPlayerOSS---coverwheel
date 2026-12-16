package com.lostf1sh.pixelplayeross.presentation.screens

import com.lostf1sh.pixelplayeross.presentation.viewmodel.ToListenViewModel
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import com.lostf1sh.pixelplayeross.ui.theme.ChromeNightColors
import com.lostf1sh.pixelplayeross.ui.theme.MichromaFamily
import com.lostf1sh.pixelplayeross.presentation.navigation.LocalMusicLinks
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.presentation.components.CoverFlow
import com.lostf1sh.pixelplayeross.presentation.components.MiniPlayerHeight
import com.lostf1sh.pixelplayeross.presentation.components.SmartImage
import com.lostf1sh.pixelplayeross.presentation.components.VinylSleeve
import com.lostf1sh.pixelplayeross.presentation.components.rememberCoverFlowState
import com.lostf1sh.pixelplayeross.presentation.components.FollowPlayingEffect
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateSafely
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlin.math.abs

private val Backdrop = Color(0xFF0B0B0C)

/**
 * Full-screen album browser: Cover Flow across the library, and a record that slides out
 * of its sleeve when you open an album. The record spins while that album is playing.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun CoverFlowScreen(
    navController: NavController,
    playerViewModel: PlayerViewModel,
    toListenViewModel: ToListenViewModel = hiltViewModel(),
) {
    val albums by playerViewModel.albumsFlow.collectAsStateWithLifecycle()
    val toListenAlbums by toListenViewModel.albums.collectAsStateWithLifecycle()
    val toListenIds by toListenViewModel.albumIds.collectAsStateWithLifecycle()
    var showToListen by rememberSaveable { mutableStateOf(false) }
    val playingAlbumId by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState.map { it.currentSong?.albumId }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    // Crate for random sets: albums with their tracks, running time and main genre.
    val allSongs by playerViewModel.allSongsFlow.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { playerViewModel.loadSongsIfNeeded() }
    val crate by produceState(initialValue = emptyList<CrateEntry>(), albums, allSongs) {
        value = withContext(Dispatchers.Default) { buildCrate(albums, allSongs) }
    }
    val moodAlbumCounts = remember(crate) {
        CrateMood.entries.associateWith { mood -> crate.count { mood.matches(it.genre) } }
    }

    // Shelf order: artist, then year, then title. The To listen shelf keeps newest-tagged first.
    val libraryShelf = remember(albums) {
        albums.sortedWith(
            compareBy<Album>(
                { (it.albumArtist?.takeIf(String::isNotBlank) ?: it.artist).lowercase() },
                { it.year },
                { it.title.lowercase() }
            )
        )
    }

    val shelf = if (showToListen) toListenAlbums else libraryShelf

    val flowState = rememberCoverFlowState()
    // A new shelf starts at its first record (the follow effect then finds the playing one).
    LaunchedEffect(showToListen) { flowState.snapToIndex(0) }
    val scope = rememberCoroutineScope()
    var openAlbumId by rememberSaveable { mutableStateOf<Long?>(null) }
    val openAlbum = remember(openAlbumId, libraryShelf, toListenAlbums) {
        libraryShelf.firstOrNull { it.id == openAlbumId } ?: toListenAlbums.firstOrNull { it.id == openAlbumId }
    }

    BackHandler(enabled = openAlbum != null) { openAlbumId = null }

    // Random set ("dig"): pick a mood and a number of records, flip through the crate,
    // then change any record or play the whole set.
    var showDigPanel by remember { mutableStateOf(false) }
    var digMood by rememberSaveable { mutableStateOf(CrateMood.Anything) }
    var digCount by rememberSaveable { mutableIntStateOf(3) }
    var digging by remember { mutableStateOf(false) }
    var dugSoFar by remember { mutableStateOf<List<CrateEntry>>(emptyList()) }
    var dealt by remember { mutableStateOf<DealtSet?>(null) }
    var dealtMood by remember { mutableStateOf(CrateMood.Anything) }
    var digJob by remember { mutableStateOf<Job?>(null) }
    val averageAlbumMs = remember(crate, digMood) {
        val pool = crate.filter { digMood.matches(it.genre) }.ifEmpty { crate }
        if (pool.isEmpty()) 0L else pool.sumOf { it.durationMs } / pool.size
    }
    val setQueueName = stringResource(R.string.coverflow_set_queue_name)

    fun startDig() {
        if (crate.isEmpty()) return
        showDigPanel = false
        dealt = null
        digJob?.cancel()
        val mood = digMood
        val count = digCount.coerceIn(1, crate.size)
        digJob = scope.launch {
            digging = true
            dugSoFar = emptyList()
            try {
                val result = dealSet(crate, mood, count)
                for (entry in result.picks) {
                    // Flip through the crate to the record, then pull it out.
                    val target = shelf.indexOfFirst { it.id == entry.album.id }
                    if (target >= 0) {
                        val distance = abs(target - flowState.currentIndex)
                        flowState.animateToIndex(
                            target,
                            tween(
                                durationMillis = (550 + distance * 18).coerceAtMost(1600),
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                    delay(220)
                    dugSoFar = dugSoFar + entry
                    delay(420)
                }
                delay(300)
                dealtMood = mood
                dealt = result
            } finally {
                digging = false
                dugSoFar = emptyList()
            }
        }
    }

    // Keep the playing album centred (not while a dig is flipping through the crate).
    val playingShelfIndex = remember(playingAlbumId, shelf) {
        shelf.indexOfFirst { it.id == playingAlbumId }
    }
    FollowPlayingEffect(flowState, playingShelfIndex, enabled = !digging)

    BackHandler(enabled = showDigPanel || digging || dealt != null) {
        when {
            digging -> digJob?.cancel()
            dealt != null -> dealt = null
            else -> showDigPanel = false
        }
    }

    val activeAlbum = shelf.getOrNull(flowState.currentIndex)
    val bottomInset = MiniPlayerHeight +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Backdrop)
    ) {
        // Blurred art of the centred album as an ambient backdrop (blur needs Android 12+;
        // on Android 11 the art is just dimmed).
        AnimatedContent(
            targetState = activeAlbum?.albumArtUriString,
            transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) },
            label = "backdrop",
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
                        0f to Backdrop.copy(alpha = 0.55f),
                        0.5f to Backdrop.copy(alpha = 0.75f),
                        1f to Backdrop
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
                Text(
                    text = stringResource(R.string.coverflow_title),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = crate.isNotEmpty() && !digging,
                    onClick = { showDigPanel = !showDigPanel }
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.coverflow_cd_random_set),
                        tint = Color.White
                    )
                }
                IconButton(
                    enabled = shelf.isNotEmpty() && !digging,
                    onClick = {
                        scope.launch { flowState.animateToIndex(shelf.indices.random()) }
                    }
                ) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.coverflow_cd_random),
                        tint = Color.White
                    )
                }
            }

            ShelfTabs(
                showToListen = showToListen,
                toListenCount = toListenIds.size,
                enabled = !digging,
                onSelect = { showToListen = it }
            )

            if (shelf.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(
                            if (showToListen) R.string.to_listen_empty else R.string.coverflow_empty
                        ),
                        color = Color.White.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    )
                }
            } else {
                CoverFlow(
                    items = shelf,
                    itemKey = { it.id },
                    state = flowState,
                    reflectionColor = Backdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    onActiveItemClick = { index -> openAlbumId = shelf[index].id }
                ) { album, _ ->
                    SmartImage(
                        model = album.albumArtUriString,
                        contentDescription = album.title,
                        modifier = Modifier.fillMaxSize(),
                        targetSize = Size(600, 600)
                    )
                }

                AnimatedContent(
                    targetState = activeAlbum,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 6 })
                    },
                    contentKey = { it?.id },
                    label = "albumTitle",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) { album ->
                    val musicLinks = LocalMusicLinks.current
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = musicLinks != null && album != null) {
                                album?.let { musicLinks?.openAlbum(it.id) }
                            }
                    ) {
                        Text(
                            text = album?.title.orEmpty(),
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = album?.artist.orEmpty(),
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

        // Opened album: the record slides out of its sleeve.
        AnimatedVisibility(
            visible = openAlbum != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            // Keep showing the last album while the exit animation runs.
            var shown by remember { mutableStateOf<Album?>(null) }
            if (openAlbum != null) shown = openAlbum
            shown?.let { album ->
                OpenAlbumOverlay(
                    album = album,
                    isThisAlbumPlaying = playingAlbumId == album.id && isPlaying,
                    isThisAlbumLoaded = playingAlbumId == album.id,
                    isToListen = album.id in toListenIds,
                    onToggleToListen = { toListenViewModel.toggle(album.id) },
                    bottomInset = bottomInset,
                    onDismiss = { openAlbumId = null },
                    onPlay = { playerViewModel.playAlbum(album) },
                    onPlayPause = { playerViewModel.playPause() },
                    onOpenAlbum = {
                        openAlbumId = null
                        navController.navigateSafely(Screen.AlbumDetail.createRoute(album.id))
                    }
                )
            }
        }

        // Mood + record-count panel, under the top bar.
        AnimatedVisibility(
            visible = showDigPanel,
            enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.92f, transformOrigin = TransformOrigin(1f, 0f)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.92f, transformOrigin = TransformOrigin(1f, 0f)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showDigPanel = false }
                    )
            ) {
                DigPanel(
                    mood = digMood,
                    onMoodChange = { digMood = it },
                    count = digCount.coerceIn(1, crate.size.coerceIn(1, MaxSetSize)),
                    onCountChange = { digCount = it },
                    maxCount = crate.size,
                    moodAlbumCounts = moodAlbumCounts,
                    averageAlbumMs = averageAlbumMs,
                    onDig = { startDig() },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 56.dp, end = 12.dp, start = 12.dp)
                )
            }
        }

        // While digging: block touches (a drag would cancel the dig) and show the pulls.
        if (digging) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    }
            )
            DigTray(
                picked = dugSoFar,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 60.dp)
            )
        }

        // The dealt set.
        AnimatedVisibility(
            visible = dealt != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            var shownSet by remember { mutableStateOf<DealtSet?>(null) }
            if (dealt != null) shownSet = dealt
            shownSet?.let { set ->
                RandomSetOverlay(
                    set = set.picks,
                    mood = dealtMood,
                    filledFromAnyMood = set.filledFromAnyMood,
                    canChange = crate.size > set.picks.size,
                    bottomInset = bottomInset,
                    onChange = { index ->
                        val current = dealt ?: return@RandomSetOverlay
                        val fresh = swapPick(crate, dealtMood, current.picks) ?: return@RandomSetOverlay
                        dealt = current.copy(
                            picks = current.picks.toMutableList().also { it[index] = fresh }
                        )
                    },
                    onPlay = {
                        val songs = set.picks.flatMap { it.songs }
                        if (songs.isNotEmpty()) {
                            playerViewModel.showAndPlaySong(songs.first(), songs, setQueueName)
                        }
                        dealt = null
                    },
                    onDigAgain = { startDig() },
                    onClose = { dealt = null }
                )
            }
        }
    }
}

@Composable
private fun OpenAlbumOverlay(
    album: Album,
    isThisAlbumPlaying: Boolean,
    isThisAlbumLoaded: Boolean,
    isToListen: Boolean,
    onToggleToListen: () -> Unit,
    bottomInset: androidx.compose.ui.unit.Dp,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPlayPause: () -> Unit,
    onOpenAlbum: () -> Unit,
) {
    // Slide the record out a moment after the sleeve lands, like pulling it from a crate.
    var recordOut by remember(album.id) { mutableStateOf(false) }
    val entrance = remember(album.id) { Animatable(0.88f) }
    LaunchedEffect(album.id) {
        launch { entrance.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 300f)) }
        delay(260)
        recordOut = true
    }
    val trackCount = pluralStringResource(R.plurals.coverflow_track_count, album.songCount, album.songCount)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Backdrop.copy(alpha = 0.92f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = bottomInset),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth().padding(8.dp)) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.coverflow_cd_close),
                        tint = Color.White
                    )
                }
            }
            Spacer(Modifier.weight(1f))

            VinylSleeve(
                artModel = album.albumArtUriString,
                contentDescription = album.title,
                recordOut = recordOut,
                spinning = isThisAlbumPlaying,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        scaleX = entrance.value
                        scaleY = entrance.value
                    }
                    // Tap the record to drop the needle (or lift it).
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (isThisAlbumLoaded) onPlayPause() else onPlay() }
                    )
            )

            Spacer(Modifier.height(28.dp))
            Text(
                text = album.title,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(4.dp))
            val details = buildList {
                add(album.artist)
                if (album.year > 0) add(album.year.toString())
                add(trackCount)
            }.joinToString(" · ")
            Text(
                text = details,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(Modifier.height(24.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { if (isThisAlbumLoaded) onPlayPause() else onPlay() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(
                        if (isThisAlbumPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        stringResource(
                            if (isThisAlbumPlaying) R.string.coverflow_pause else R.string.coverflow_play
                        )
                    )
                }
                OutlinedButton(
                    onClick = onOpenAlbum,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.coverflow_open_album))
                }
                IconButton(onClick = onToggleToListen) {
                    Icon(
                        if (isToListen) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = stringResource(
                            if (isToListen) R.string.to_listen_remove else R.string.to_listen_add
                        ),
                        tint = if (isToListen) ChromeNightColors.Accent else Color.White
                    )
                }
            }
            Spacer(Modifier.weight(1.2f))
        }
    }
}

/** ALL / TO LISTEN switch under the title: spaced Michroma labels, aqua bar under the current one. */
@Composable
private fun ShelfTabs(
    showToListen: Boolean,
    toListenCount: Int,
    enabled: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        ShelfTab(stringResource(R.string.coverflow_shelf_all), !showToListen, enabled) { onSelect(false) }
        ShelfTab(
            if (toListenCount > 0) stringResource(R.string.coverflow_shelf_to_listen_count, toListenCount)
            else stringResource(R.string.coverflow_shelf_to_listen),
            showToListen,
            enabled
        ) { onSelect(true) }
    }
}

@Composable
private fun ShelfTab(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontFamily = MichromaFamily,
            fontSize = 11.sp,
            letterSpacing = 2.2.sp,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.45f)
        )
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .size(width = 18.dp, height = 2.dp)
                .background(if (selected) ChromeNightColors.Accent else Color.Transparent)
        )
    }
}
