package com.goesplayer.presentation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.goesplayer.R
import com.goesplayer.home.StartRoute
import com.goesplayer.library.LibraryRoute
import com.goesplayer.playlists.PlaylistsRoute

internal enum class TopLevelDestination(
    val route: Any,
    @StringRes val label: Int,
    val icon: ImageVector,
) {
    Start(StartRoute, R.string.start_title, Icons.Filled.Home),
    Library(LibraryRoute, R.string.library_title, Icons.Filled.LibraryMusic),
    Playlists(PlaylistsRoute, R.string.playlists_title, Icons.AutoMirrored.Filled.QueueMusic);

    fun isRootOf(destination: NavDestination): Boolean = destination.hasRoute(route::class)
}
