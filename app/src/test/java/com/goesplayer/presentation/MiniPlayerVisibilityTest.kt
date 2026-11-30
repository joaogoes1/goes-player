package com.goesplayer.presentation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.testing.TestNavHostController
import com.goesplayer.playback.PlayerRoute
import com.goesplayer.presentation.home.HomeDestination
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MiniPlayerVisibilityTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun miniPlayer_isHiddenOnlyOnThePlayer() {
        lateinit var navController: TestNavHostController
        composeTestRule.setContent {
            navController = TestNavHostController(composeTestRule.activity).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            NavHost(navController = navController, startDestination = HomeDestination) {
                composable<HomeDestination> {}
                composable<PlayerRoute> {}
            }
        }

        composeTestRule.runOnIdle { assertTrue(navController.currentDestination.showsMiniPlayer()) }
        composeTestRule.runOnIdle { navController.navigate(PlayerRoute) }
        composeTestRule.runOnIdle { assertFalse(navController.currentDestination.showsMiniPlayer()) }
        composeTestRule.runOnIdle { navController.popBackStack() }
        composeTestRule.runOnIdle { assertTrue(navController.currentDestination.showsMiniPlayer()) }
    }
}
