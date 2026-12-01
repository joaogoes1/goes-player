package com.goesplayer.home.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.goesplayer.home.StartRoute
import com.goesplayer.home.impl.ui.start.StartRoute

fun NavGraphBuilder.homeGraph() {
    composable<StartRoute> {
        StartRoute()
    }
}
