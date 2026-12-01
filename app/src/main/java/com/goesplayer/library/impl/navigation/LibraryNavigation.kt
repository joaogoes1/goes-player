package com.goesplayer.library.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.goesplayer.library.CollectionRoute
import com.goesplayer.library.LibraryRoute
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.collection.CollectionRoute
import com.goesplayer.library.impl.ui.library.LibraryRoute

fun NavGraphBuilder.libraryGraph(
    onBack: () -> Unit,
    onOpenCollection: (SongCollection) -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
) {
    composable<LibraryRoute> {
        LibraryRoute(
            onOpenCollection = onOpenCollection,
            onOpenAddToPlaylist = onOpenAddToPlaylist,
        )
    }
    composable<CollectionRoute> {
        CollectionRoute(
            onBack = onBack,
            onOpenCollection = onOpenCollection,
            onOpenAddToPlaylist = onOpenAddToPlaylist,
        )
    }
}
