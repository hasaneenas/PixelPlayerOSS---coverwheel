package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.size.Size
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.ui.theme.LocalChromeNight
import com.lostf1sh.pixelplayeross.ui.theme.MichromaFamily

private val ChromeCoverShape = RoundedCornerShape(3.dp)
private val DefaultCoverShape = RoundedCornerShape(12.dp)
private val CoverSize = 124.dp

/** Home row of albums tagged "To listen", newest first. Tapping a cover opens the album. */
@Composable
fun ToListenShelf(
    albums: List<Album>,
    onOpenAlbum: (Album) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chromeNight = LocalChromeNight.current
    Column(modifier.fillMaxWidth()) {
        Text(
            text = if (chromeNight) {
                stringResource(R.string.to_listen_title).uppercase()
            } else {
                stringResource(R.string.to_listen_title)
            },
            style = if (chromeNight) {
                MaterialTheme.typography.labelMedium.copy(
                    fontFamily = MichromaFamily,
                    letterSpacing = 2.6.sp
                )
            } else {
                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            },
            color = if (chromeNight) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(albums, key = { it.id }) { album ->
                Column(
                    modifier = Modifier
                        .width(CoverSize)
                        .clickable { onOpenAlbum(album) }
                ) {
                    SmartImage(
                        model = album.albumArtUriString,
                        contentDescription = album.title,
                        shape = if (chromeNight) ChromeCoverShape else DefaultCoverShape,
                        targetSize = Size(360, 360),
                        modifier = Modifier.size(CoverSize)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = album.albumArtist?.takeIf(String::isNotBlank) ?: album.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
