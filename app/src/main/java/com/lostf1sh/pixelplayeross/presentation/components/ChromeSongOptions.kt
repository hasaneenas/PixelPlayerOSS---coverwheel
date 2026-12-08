package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.ui.theme.ChromeHairline
import com.lostf1sh.pixelplayeross.ui.theme.ChromeNightColors

/** Delete in Chrome Night: a muted red, readable on black, no filled container. */
private val DangerRed = Color(0xFFFF7A7A)

/**
 * Chrome Night "Options" page of the song sheet: Play pill with heart and share beside it,
 * then a flat list of actions instead of the stack of big tonal buttons.
 */
@Composable
internal fun ChromeSongOptions(
    isFavorite: Boolean,
    deleteLabel: String,
    deleteIcon: ImageVector,
    isDelete: Boolean,
    showRingtone: Boolean,
    sourceUrlAvailable: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onGoToArtist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onOpenSource: () -> Unit,
    onSetAsSound: () -> Unit,
    onMusicBrainz: () -> Unit,
    onDeleteOrDownload: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChromeAquaPill(onClick = onPlay, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.chrome_play), fontSize = 14.sp)
                }
                ChromeGhostButton(onClick = onToggleFavorite, active = isFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(
                            if (isFavorite) R.string.cd_remove_from_favorites else R.string.cd_add_to_favorites
                        ),
                        tint = if (isFavorite) ChromeNightColors.Accent else ChromeNightColors.Text,
                        modifier = Modifier.size(20.dp)
                    )
                }
                ChromeGhostButton(onClick = onShare) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.cd_share_song_file),
                        tint = ChromeNightColors.Text,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        item { ActionRow(stringResource(R.string.action_add_to_queue), rememberVectorPainter(Icons.AutoMirrored.Rounded.QueueMusic), onAddToQueue) }
        item { ActionRow(stringResource(R.string.action_queue_next), rememberVectorPainter(Icons.AutoMirrored.Filled.QueueMusic), onPlayNext) }
        item { ActionRow(stringResource(R.string.shortcut_playlist_short), rememberVectorPainter(Icons.AutoMirrored.Rounded.PlaylistAdd), onAddToPlaylist) }
        item { ActionRow(stringResource(R.string.chrome_go_to_artist), rememberVectorPainter(Icons.Rounded.Person), onGoToArtist) }
        item { ActionRow(stringResource(R.string.chrome_go_to_album), rememberVectorPainter(Icons.Rounded.Album), onGoToAlbum) }
        if (sourceUrlAvailable) {
            item { ActionRow(stringResource(R.string.song_info_open_source), rememberVectorPainter(Icons.Rounded.Link), onOpenSource) }
        }
        if (showRingtone) {
            item {
                ActionRow(
                    stringResource(R.string.song_info_choose_tone),
                    painterResource(R.drawable.rounded_notifications_active_24),
                    onSetAsSound
                )
            }
        }
        item { ActionRow(stringResource(R.string.musicbrainz_lookup), rememberVectorPainter(Icons.Rounded.TravelExplore), onMusicBrainz) }
        item {
            ActionRow(
                label = deleteLabel,
                icon = rememberVectorPainter(deleteIcon),
                onClick = onDeleteOrDownload,
                tint = if (isDelete) DangerRed else ChromeNightColors.Accent,
                textColor = if (isDelete) DangerRed else ChromeNightColors.Text
            )
        }
    }
}

@Composable
private fun ActionRow(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    tint: Color = ChromeNightColors.Accent,
    textColor: Color = ChromeNightColors.Text,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .then(ChromeHairline)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            Icon(painter = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
