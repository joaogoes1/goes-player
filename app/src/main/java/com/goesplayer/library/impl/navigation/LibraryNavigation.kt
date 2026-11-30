package com.goesplayer.library.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.goesplayer.library.CollectionRoute
import com.goesplayer.library.impl.ui.collection.CollectionRoute

fun NavGraphBuilder.libraryGraph(
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    composable<CollectionRoute> {
        CollectionRoute(onBack = onBack, onOpenPlayer = onOpenPlayer)
    }
}
