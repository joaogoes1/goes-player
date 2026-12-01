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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.presentation.components.UserMessageHostState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class AppScaffoldTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val userMessageHostState = UserMessageHostState()
    private var barsVisible by mutableStateOf(true)
    private var miniPlayerHeight by mutableStateOf(MINI_PLAYER_HEIGHT)

    private fun setScaffold() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, SYSTEM_BAR.value.toInt()))
            .build()
        composeTestRule.setContent {
            AppTheme {
                DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                    AppScaffold(
                        barsVisible = barsVisible,
                        userMessageHostState = userMessageHostState,
                        miniPlayer = {
                            Box(
                                Modifier
                                    .testTag("mini")
                                    .fillMaxWidth()
                                    .height(miniPlayerHeight)
                            )
                        },
                        navigationBar = {
                            Box(Modifier.testTag("bar")) {
                                AppNavigationBar(TopLevelDestination.Start, onSelect = {})
                            }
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

    private fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    @Test
    fun miniPlayer_sitsOnTheNavigationBar_andContentEndsAtItsTop() {
        setScaffold()

        composeTestRule.onNodeWithTag("mini").assertHeightIsEqualTo(MINI_PLAYER_HEIGHT)
        composeTestRule.onNodeWithTag("bar").assertHeightIsEqualTo(BAR_HEIGHT)
        assertEquals(bounds("bar").top, bounds("mini").bottom)
        assertContentEndsAbove(MINI_PLAYER_HEIGHT + BAR_HEIGHT)
    }

    @Test
    fun withoutASong_contentEndsAtTheNavigationBar() {
        miniPlayerHeight = 0.dp
        setScaffold()

        assertContentEndsAbove(BAR_HEIGHT)
    }

    @Test
    fun withTheBarsHidden_contentEndsAboveTheSystemBar() {
        barsVisible = false
        setScaffold()

        composeTestRule.onNodeWithTag("mini").assertDoesNotExist()
        composeTestRule.onNodeWithTag("bar").assertDoesNotExist()
        assertContentEndsAbove(SYSTEM_BAR)
    }

    @Test
    fun hidingTheBars_neverLetsTheContentUnderTheSystemBar() {
        setScaffold()
        composeTestRule.mainClock.autoAdvance = false

        barsVisible = false
        repeat(30) {
            composeTestRule.mainClock.advanceTimeByFrame()
            val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
            assertTrue(bounds("content").bottom <= root.height - SYSTEM_BAR)
        }

        assertContentEndsAbove(SYSTEM_BAR)
    }

    @Test
    fun hidingTheBars_takesAsLongAsTheTransition() {
        setScaffold()
        composeTestRule.mainClock.autoAdvance = false
        val start = composeTestRule.mainClock.currentTime

        barsVisible = false
        while (isShown("mini") && isShown("bar")) composeTestRule.mainClock.advanceTimeByFrame()

        assertFalse(isShown("mini"))
        assertFalse(isShown("bar"))
        val duration = composeTestRule.mainClock.currentTime - start
        assertTrue("$duration", duration in TRANSITION_DURATION_MS..TRANSITION_DURATION_MS + 100L)
    }

    private fun isShown(tag: String) =
        composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun message_showsAboveTheMiniPlayer() {
        setScaffold()

        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }

        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(message.bottom <= bounds("mini").top)
    }

    @Test
    fun message_withTheBarsHidden_showsAboveTheSystemBar() {
        barsVisible = false
        setScaffold()

        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }

        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(message.bottom <= root.height - SYSTEM_BAR)
    }

    private companion object {
        const val MESSAGE = "Música adicionada"
        val SYSTEM_BAR = 48.dp
        val MINI_PLAYER_HEIGHT = 56.dp
        val BAR_HEIGHT = 81.dp + SYSTEM_BAR
    }
}
