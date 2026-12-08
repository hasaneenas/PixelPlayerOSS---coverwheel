package com.lostf1sh.pixelplayeross.presentation.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavController

/**
 * App-wide "open this artist / album" links, so any name shown anywhere can be tapped without
 * every screen threading its own callbacks through. Null outside the main UI (previews, widgets).
 */
@Stable
class MusicLinks(private val navController: NavController) {
    fun openArtist(artistId: Long) {
        if (artistId <= 0L || isShowing("artist_detail/", "artistId", artistId)) return
        navController.navigateSafely(Screen.ArtistDetail.createRoute(artistId))
    }

    fun openAlbum(albumId: Long) {
        if (albumId <= 0L || isShowing("album_detail/", "albumId", albumId)) return
        navController.navigateSafely(Screen.AlbumDetail.createRoute(albumId))
    }

    /** True when that exact page is already on top, so a tap doesn't stack a copy of it. */
    private fun isShowing(routePrefix: String, argName: String, id: Long): Boolean {
        val entry = navController.currentBackStackEntry ?: return false
        if (entry.destination.route?.startsWith(routePrefix) != true) return false
        val current = entry.arguments?.let { args ->
            if (args.containsKey(argName)) args.get(argName)?.toString() else null
        }
        return current == id.toString()
    }
}

val LocalMusicLinks = staticCompositionLocalOf<MusicLinks?> { null }
