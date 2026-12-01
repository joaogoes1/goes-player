package com.goesplayer.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.FloatingWindow
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.rememberNavController
import com.goesplayer.home.StartRoute
import com.goesplayer.playback.PlayerRoute

@Stable
internal class AppNavigationState(
    val navController: NavHostController,
    selected: MutableState<TopLevelDestination>,
    barsVisible: MutableState<Boolean>,
) {
    var selected by selected
        private set

    var barsVisible by barsVisible
        private set

    fun onDestinationChanged(destination: NavDestination) {
        if (destination is FloatingWindow) return
        barsVisible = !destination.hasRoute<PlayerRoute>()
        selected = navController.topLevelDestination()
    }

    fun navigateTo(target: TopLevelDestination) {
        if (!barsVisible) return
        val current = navController.currentDestination ?: return
        if (target.isRootOf(current)) return
        if (target == selected && navController.popBackStack(target.route, inclusive = false)) return
        if (target == TopLevelDestination.Start) {
            navController.popBackStack<StartRoute>(inclusive = false, saveState = true)
        } else {
            navController.navigate(target.route) {
                popUpTo<StartRoute> { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
}

private fun NavHostController.topLevelDestination(): TopLevelDestination {
    val backStack = navigatorProvider.getNavigator(ComposeNavigator::class.java).backStack.value
    return backStack.asReversed().firstNotNullOfOrNull { entry ->
        TopLevelDestination.entries.firstOrNull { it.isRootOf(entry.destination) }
    } ?: TopLevelDestination.Start
}

@Composable
internal fun rememberAppNavigationState(
    navController: NavHostController = rememberNavController(),
): AppNavigationState {
    val selected = rememberSaveable { mutableStateOf(TopLevelDestination.Start) }
    val barsVisible = rememberSaveable { mutableStateOf(true) }
    val state = remember(navController) { AppNavigationState(navController, selected, barsVisible) }
    DisposableEffect(state) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            state.onDestinationChanged(destination)
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
    return state
}
