package com.goesplayer.presentation.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class HomeTab(val icon: ImageVector) {
    Start(Icons.Filled.Home),
    Playlists(Icons.AutoMirrored.Filled.PlaylistPlay),
    Songs(Icons.Filled.MusicNote),
    Artists(Icons.Filled.Person),
    Albums(Icons.Filled.Album),
    Genres(Icons.Filled.LibraryMusic),
    Folders(Icons.Filled.Folder),
}
