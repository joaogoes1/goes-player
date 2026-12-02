package com.goesplayer.playback.impl.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlayerRoute
import com.goesplayer.playback.impl.ui.player.PlayerRoute

fun NavGraphBuilder.playerGraph(
    onBack: () -> Unit,
    onOpenCollection: (SongCollection) -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
    transitionDurationMs: Int,
) {
    composable<PlayerRoute>(
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(transitionDurationMs))
        },
    ) {
        PlayerRoute(
            onBack = onBack,
            onOpenCollection = onOpenCollection,
            onOpenAddToPlaylist = onOpenAddToPlaylist,
        )
    }
}
