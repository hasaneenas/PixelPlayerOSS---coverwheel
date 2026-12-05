package com.lostf1sh.pixelplayeross.presentation.screens

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.size.Size
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.presentation.components.SmartImage
import kotlin.math.roundToInt
import kotlin.random.Random

// ---------------------------------------------------------------------------------------------
// Data: the crate, moods and dealing a random set
// ---------------------------------------------------------------------------------------------

/**
 * Moods are matched against the genre tags in your files (the most common genre on each
 * album). Albums without a genre tag only turn up under "Any mood". An album can belong to
 * more than one mood, e.g. "indie pop" is both Moody and Bright.
 */
enum class CrateMood(
    @StringRes val label: Int,
    val icon: ImageVector,
    private val keywords: List<String>,
) {
    Cozy(
        R.string.coverflow_mood_cozy, Icons.Rounded.FreeBreakfast,
        listOf(
            "folk", "acoustic", "singer-songwriter", "singer/songwriter", "jazz", "soul", "r&b",
            "rnb", "lo-fi", "lofi", "bossa", "chill", "ambient", "country", "americana", "blues",
            "easy listening", "classical", "piano", "downtempo", "lounge", "soft rock"
        )
    ),
    Moody(
        R.string.coverflow_mood_moody, Icons.Rounded.NightsStay,
        listOf(
            "indie", "alternative", "alt-", "shoegaze", "dream pop", "dreampop", "trip hop",
            "trip-hop", "triphop", "post-rock", "post rock", "post-punk", "post punk", "darkwave",
            "emo", "slowcore", "sadcore", "goth", "new wave", "art rock", "experimental", "grunge"
        )
    ),
    Bright(
        R.string.coverflow_mood_bright, Icons.Rounded.WbSunny,
        listOf(
            "pop", "funk", "disco", "dance", "house", "reggae", "ska", "afrobeat", "afro",
            "latin", "city pop", "motown", "synthpop", "synth-pop", "tropical", "swing",
            "bossa", "highlife", "j-pop", "k-pop"
        )
    ),
    Intense(
        R.string.coverflow_mood_intense, Icons.Rounded.Whatshot,
        listOf(
            "rock", "metal", "punk", "hardcore", "hip hop", "hip-hop", "hiphop", "rap", "trap",
            "drill", "grime", "drum and bass", "drum & bass", "dnb", "dubstep", "techno",
            "industrial", "grunge", "edm", "breakbeat", "jungle"
        )
    ),
    Anything(R.string.coverflow_mood_any, Icons.Rounded.Shuffle, emptyList());

    fun matches(genre: String?): Boolean {
        if (this == Anything) return true
        val g = genre?.lowercase() ?: return false
        // "Soft rock" is cosy, not intense.
        if (this == Intense && "soft rock" in g) return false
        return keywords.any { it in g }
    }
}

/** One album in the crate with its playable tracks in album order. */
@Immutable
data class CrateEntry(
    val album: Album,
    val songs: List<Song>,
    val durationMs: Long,
    val genre: String?,
)

/** Builds the crate. Heavy on big libraries, so call it off the main thread. */
fun buildCrate(albums: List<Album>, songs: List<Song>): List<CrateEntry> {
    val byAlbum = songs.groupBy { it.albumId }
    return albums.mapNotNull { album ->
        val tracks = byAlbum[album.id].orEmpty()
        if (tracks.isEmpty()) return@mapNotNull null
        val ordered = tracks.sortedWith(
            compareBy<Song> { it.discNumber ?: 1 }
                .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                .thenBy { it.title.lowercase() }
        )
        val genre = tracks
            .mapNotNull { song -> song.genre?.trim()?.takeIf { it.isNotEmpty() } }
            .groupingBy { it.lowercase() }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        CrateEntry(
            album = album,
            songs = ordered,
            durationMs = tracks.sumOf { it.duration.coerceAtLeast(0L) },
            genre = genre
        )
    }
}

@Immutable
data class DealtSet(
    val picks: List<CrateEntry>,
    /** How many picks came from outside the mood because it ran out of albums. */
    val filledFromAnyMood: Int,
)

fun dealSet(crate: List<CrateEntry>, mood: CrateMood, count: Int, random: Random = Random): DealtSet {
    val picks = crate.filter { mood.matches(it.genre) }.shuffled(random).take(count)
    if (picks.size >= count) return DealtSet(picks, 0)
    val taken = picks.mapTo(HashSet()) { it.album.id }
    val fill = crate.filter { it.album.id !in taken }.shuffled(random).take(count - picks.size)
    return DealtSet(picks + fill, fill.size)
}

/** A fresh album for one slot, avoiding everything already in the set. */
fun swapPick(
    crate: List<CrateEntry>,
    mood: CrateMood,
    current: List<CrateEntry>,
    random: Random = Random,
): CrateEntry? {
    val taken = current.mapTo(HashSet()) { it.album.id }
    val fresh = crate.filter { it.album.id !in taken }
    return (fresh.filter { mood.matches(it.genre) }.ifEmpty { fresh }).randomOrNull(random)
}

@Composable
fun durationLabel(durationMs: Long): String {
    // Round to the nearest 5 minutes, like "about 2 h" or "about 1 h 25 min".
    val totalMinutes = ((durationMs / 60_000.0) / 5.0).roundToInt() * 5
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0 -> stringResource(R.string.coverflow_about_minutes, totalMinutes.coerceAtLeast(5))
        minutes == 0 -> stringResource(R.string.coverflow_about_hours, hours)
        else -> stringResource(R.string.coverflow_about_hours_minutes, hours, minutes)
    }
}

// ---------------------------------------------------------------------------------------------
// UI: mood panel, dig tray, and the dealt set
// ---------------------------------------------------------------------------------------------

private val PanelColor = Color(0xF21C1C1E)
private val TileColor = Color(0xFF2C2C2E)
private val TileSelected = Color(0xFFEDE6DA)

/** Mood tiles, a record-count slider with a running-time estimate, and the Dig button. */
@Composable
fun DigPanel(
    mood: CrateMood,
    onMoodChange: (CrateMood) -> Unit,
    count: Int,
    onCountChange: (Int) -> Unit,
    maxCount: Int,
    moodAlbumCounts: Map<CrateMood, Int>,
    averageAlbumMs: Long,
    onDig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = 380.dp)
            .shadow(24.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(PanelColor)
            // Swallow taps so they don't close the panel underneath.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MoodTile(CrateMood.Cozy, mood, moodAlbumCounts, onMoodChange, Modifier.weight(1f))
            MoodTile(CrateMood.Moody, mood, moodAlbumCounts, onMoodChange, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MoodTile(CrateMood.Bright, mood, moodAlbumCounts, onMoodChange, Modifier.weight(1f))
            MoodTile(CrateMood.Intense, mood, moodAlbumCounts, onMoodChange, Modifier.weight(1f))
        }
        MoodTile(CrateMood.Anything, mood, moodAlbumCounts, onMoodChange, Modifier.fillMaxWidth())

        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pluralStringResource(R.plurals.coverflow_record_count, count, count),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = durationLabel(averageAlbumMs * count),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 13.sp
            )
        }
        val sliderMax = maxCount.coerceIn(1, MaxSetSize)
        if (sliderMax > 1) {
            Slider(
                value = count.toFloat(),
                onValueChange = { onCountChange(it.roundToInt().coerceIn(1, sliderMax)) },
                valueRange = 1f..sliderMax.toFloat(),
                steps = (sliderMax - 2).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = TileSelected,
                    inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                )
            )
        }
        Button(
            onClick = onDig,
            enabled = maxCount > 0,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black
            )
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.coverflow_dig))
        }
    }
}

const val MaxSetSize = 6

@Composable
private fun MoodTile(
    tileMood: CrateMood,
    selected: CrateMood,
    moodAlbumCounts: Map<CrateMood, Int>,
    onSelect: (CrateMood) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSelected = tileMood == selected
    val albumCount = moodAlbumCounts[tileMood] ?: 0
    val contentColor = if (isSelected) Color.Black else Color.White
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) TileSelected else TileColor)
            .clickable { onSelect(tileMood) }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            tileMood.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(tileMood.label),
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = pluralStringResource(R.plurals.coverflow_album_count, albumCount, albumCount),
            color = contentColor.copy(alpha = 0.6f),
            fontSize = 11.sp
        )
    }
}

/** Records pulled so far, shown while the dig is running. */
@Composable
fun DigTray(picked: List<CrateEntry>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
    ) {
        picked.forEach { entry ->
            androidx.compose.runtime.key(entry.album.id) {
                // Starts hidden so each record animates in as it is pulled.
                val appear = remember { MutableTransitionState(false).apply { targetState = true } }
                androidx.compose.animation.AnimatedVisibility(
                    visibleState = appear,
                    enter = scaleIn(initialScale = 1.6f) + fadeIn() +
                        slideInVertically(tween(320)) { -it }
                ) {
                    SmartImage(
                        model = entry.album.albumArtUriString,
                        contentDescription = entry.album.title,
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(8.dp, RoundedCornerShape(4.dp)),
                        shape = RoundedCornerShape(4.dp),
                        targetSize = Size(200, 200)
                    )
                }
            }
        }
    }
}

/**
 * The dealt set: one card per record with Change, plus Play the set. A note explains when
 * the mood ran short and was topped up from the whole library.
 */
@Composable
fun RandomSetOverlay(
    set: List<CrateEntry>,
    mood: CrateMood,
    filledFromAnyMood: Int,
    canChange: Boolean,
    bottomInset: Dp,
    onChange: (index: Int) -> Unit,
    onPlay: () -> Unit,
    onDigAgain: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF00B0B0C))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = bottomInset),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.coverflow_cd_close),
                        tint = Color.White
                    )
                }
                Text(
                    text = if (mood == CrateMood.Anything) {
                        stringResource(R.string.coverflow_set_title)
                    } else {
                        stringResource(R.string.coverflow_set_title_mood, stringResource(mood.label))
                    },
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDigAgain) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.coverflow_dig_again), color = Color.White)
                }
            }

            Spacer(Modifier.weight(1f))

            // Up to three cards fit across a phone; more scroll sideways.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
            ) {
                set.forEachIndexed { index, entry ->
                    SetCard(
                        entry = entry,
                        canChange = canChange,
                        onChange = { onChange(index) },
                        modifier = Modifier.width(if (set.size <= 2) 150.dp else 108.dp)
                    )
                }
            }

            if (filledFromAnyMood > 0) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.coverflow_filled_note,
                        filledFromAnyMood,
                        filledFromAnyMood,
                        stringResource(mood.label)
                    ),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.coverflow_play_set))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = durationLabel(set.sumOf { it.durationMs }),
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
            Spacer(Modifier.weight(1.3f))
        }
    }
}

@Composable
private fun SetCard(
    entry: CrateEntry,
    canChange: Boolean,
    onChange: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // The new record drops in from above as the old one slides out underneath.
        AnimatedContent(
            targetState = entry,
            contentKey = { it.album.id },
            transitionSpec = {
                (slideInVertically(tween(320)) { -it / 2 } + fadeIn(tween(320))) togetherWith
                    (slideOutVertically(tween(240)) { it / 2 } + fadeOut(tween(240)))
            },
            label = "setCard"
        ) { shown ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SmartImage(
                    model = shown.album.albumArtUriString,
                    contentDescription = shown.album.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .shadow(10.dp, RoundedCornerShape(4.dp))
                        .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(4.dp)),
                    shape = RoundedCornerShape(4.dp),
                    targetSize = Size(400, 400)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = shown.album.artist,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = shown.album.title,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
        TextButton(onClick = onChange, enabled = canChange) {
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (canChange) 0.85f else 0.3f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.coverflow_change),
                color = Color.White.copy(alpha = if (canChange) 0.85f else 0.3f),
                fontSize = 12.sp
            )
        }
    }
}
