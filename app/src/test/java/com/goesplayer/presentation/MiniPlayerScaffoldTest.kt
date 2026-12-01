package com.goesplayer.presentation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class MiniPlayerScaffoldTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var miniPlayerVisible by mutableStateOf(true)
    private var miniPlayerHeight by mutableStateOf(MINI_PLAYER_HEIGHT)

    private fun setScaffold() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, NAVIGATION_BAR.value.toInt()))
            .build()
        composeTestRule.setContent {
            AppTheme {
                DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                    MiniPlayerScaffold(
                        miniPlayerVisible = miniPlayerVisible,
                        miniPlayer = {
                            Box(
                                Modifier
                                    .testTag("mini")
                                    .fillMaxWidth()
                                    .height(miniPlayerHeight)
                            )
                        },
                    ) { modifier ->
                        Scaffold(modifier = modifier) { innerPadding ->
                            Box(
                                Modifier
                                    .padding(innerPadding)
                                    .fillMaxSize()
                                    .testTag("content")
                            )
                        }
                    }
                }
            }
        }
    }

    private fun assertContentEndsAbove(space: Dp) {
        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val content = composeTestRule.onNodeWithTag("content").getUnclippedBoundsInRoot()
        assertEquals(root.height - space, content.bottom)
    }

    @Test
    fun withTheMiniPlayer_contentEndsAtItsTop() {
        setScaffold()

        composeTestRule.onNodeWithTag("mini").assertHeightIsEqualTo(MINI_PLAYER_HEIGHT)
        assertContentEndsAbove(MINI_PLAYER_HEIGHT)
    }

    @Test
    fun withoutASong_contentEndsAboveTheNavigationBar() {
        miniPlayerHeight = 0.dp
        setScaffold()

        assertContentEndsAbove(NAVIGATION_BAR)
    }

    @Test
    fun withTheMiniPlayerHidden_contentEndsAboveTheNavigationBar() {
        miniPlayerVisible = false
        setScaffold()

        assertContentEndsAbove(NAVIGATION_BAR)
    }

    @Test
    fun hidingTheMiniPlayer_neverLetsTheContentUnderTheNavigationBar() {
        setScaffold()
        composeTestRule.mainClock.autoAdvance = false

        miniPlayerVisible = false
        repeat(30) {
            composeTestRule.mainClock.advanceTimeByFrame()
            val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
            val content = composeTestRule.onNodeWithTag("content").getUnclippedBoundsInRoot()
            assertTrue(content.bottom <= root.height - NAVIGATION_BAR)
        }

        assertContentEndsAbove(NAVIGATION_BAR)
    }

    private companion object {
        val NAVIGATION_BAR = 48.dp
        val MINI_PLAYER_HEIGHT = 104.dp
    }
}
