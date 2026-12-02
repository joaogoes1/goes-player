package com.goesplayer.presentation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.designsystem.component.LocalUserMessageArea
import com.goesplayer.core.designsystem.component.UserMessageHostState
import com.goesplayer.core.designsystem.component.userMessageArea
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

    private val restorationTester by lazy { StateRestorationTester(composeTestRule) }
    private val userMessageHostState = UserMessageHostState()
    private var barsVisible by mutableStateOf(true)
    private var usesRail by mutableStateOf(false)
    private var miniPlayerHeight by mutableStateOf(MINI_PLAYER_HEIGHT)
    private var hasMessageArea by mutableStateOf(false)
    private var created = 0
    private var remembered = 0
    private var saved = 0

    private fun setScaffold(
        usesNavigationRail: Boolean = false,
        insets: WindowInsetsCompat? = bottomSystemBar(),
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        usesRail = usesNavigationRail
        restorationTester.setContent {
            AppTheme {
                val direction = DeviceConfigurationOverride.LayoutDirection(layoutDirection)
                val override = insets?.let { DeviceConfigurationOverride.WindowInsets(it) then direction } ?: direction
                DeviceConfigurationOverride(override) {
                    AppScaffold(
                        barsVisible = barsVisible,
                        usesNavigationRail = usesRail,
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
                        navigationRail = {
                            Box(Modifier.testTag("rail")) {
                                AppNavigationRail(TopLevelDestination.Start, onSelect = {})
                            }
                        },
                    ) { modifier ->
                        Scaffold(modifier = modifier) { innerPadding ->
                            val rememberedValue = remember { ++created }
                            val savedValue = rememberSaveable { ++created }
                            SideEffect {
                                remembered = rememberedValue
                                saved = savedValue
                            }
                            Box(
                                Modifier
                                    .padding(innerPadding)
                                    .fillMaxSize()
                                    .testTag("content")
                            ) {
                                if (hasMessageArea) {
                                    Box(
                                        Modifier
                                            .padding(start = AREA_LEFT, top = AREA_TOP)
                                            .size(AREA_SIZE)
                                            .testTag("area")
                                            .userMessageArea(LocalUserMessageArea.current)
                                    )
                                }
                            }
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
        advanceFramesWhile { isShown("mini") && isShown("bar") }

        assertFalse(isShown("mini"))
        assertFalse(isShown("bar"))
        val duration = composeTestRule.mainClock.currentTime - start
        assertTrue("$duration", duration in TRANSITION_DURATION_MS..TRANSITION_DURATION_MS + 100L)
    }

    private fun advanceFramesWhile(check: () -> Unit = {}, condition: () -> Boolean) {
        var frames = 0
        while (condition()) {
            assertTrue("still animating after $frames frames", frames++ < MAX_TRANSITION_FRAMES)
            composeTestRule.mainClock.advanceTimeByFrame()
            check()
        }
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
    fun message_withTheBarsHidden_showsAtTheTopBelowTheStatusBar() {
        barsVisible = false
        setScaffold(insets = statusAndBottomSystemBars())

        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }

        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("${message.top}", message.top >= STATUS_BAR)
        assertTrue("${message.bottom}", message.bottom <= STATUS_BAR + MAX_TOP_MESSAGE_HEIGHT)
    }

    @Test
    fun aMessageShowing_movesToTheTopWhenTheBarsHide_andBackWhenTheyShow() {
        setScaffold(insets = statusAndBottomSystemBars())
        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }
        composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed()

        barsVisible = false
        composeTestRule.waitForIdle()

        val atTheTop = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(atTheTop.bottom <= STATUS_BAR + MAX_TOP_MESSAGE_HEIGHT)

        barsVisible = true
        composeTestRule.waitForIdle()

        val atTheBottom = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(atTheBottom.bottom <= bounds("mini").top)
        assertTrue(atTheBottom.top > root().height / 2)
    }

    @Test
    fun aMessageShowing_whenTheBarsHide_keepsItsTimeAndIsNotShownAgain() {
        setScaffold(insets = statusAndBottomSystemBars())
        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }
        composeTestRule.onNodeWithText(MESSAGE).assertExists()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.mainClock.advanceTimeBy(3_000)
        composeTestRule.onNodeWithText(MESSAGE).assertExists()

        barsVisible = false
        composeTestRule.mainClock.advanceTimeBy(1_500)

        composeTestRule.onNodeWithText(MESSAGE).assertDoesNotExist()
        assertEquals(null, userMessageHostState.message)
    }

    @Test
    fun message_withTheBarsHidden_showsAtTheTopOfTheMessageArea_withItsWidth() {
        barsVisible = false
        hasMessageArea = true
        setScaffold(insets = statusAndBottomSystemBars())

        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }

        val area = bounds("area")
        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("$message in $area", message.top >= area.top && message.top < area.top + 24.dp)
        assertTrue("$message in $area", message.left >= area.left && message.right <= area.right)
    }

    @Test
    fun message_whenTheMessageAreaGoes_returnsToTheTop() {
        barsVisible = false
        hasMessageArea = true
        setScaffold(insets = statusAndBottomSystemBars())
        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }

        hasMessageArea = false
        composeTestRule.waitForIdle()

        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("${message.top}", message.top >= STATUS_BAR && message.bottom <= STATUS_BAR + MAX_TOP_MESSAGE_HEIGHT)
    }

    @Test
    fun message_withTheBarsHidden_rightToLeft_staysClearOfTheRightSystemBar() {
        barsVisible = false
        setScaffold(insets = sideSystemBar(right = SYSTEM_BAR), layoutDirection = LayoutDirection.Rtl)

        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }

        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("${message.right}", message.right <= root().right - SYSTEM_BAR)
        assertTrue("${message.top}", message.top >= STATUS_BAR)
    }

    @Test
    fun message_withTheBarsHiddenAndASideSystemBar_staysClearOfIt() {
        barsVisible = false
        setScaffold(insets = sideSystemBar(left = SYSTEM_BAR))

        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }

        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("${message.left}", message.left >= SYSTEM_BAR)
        assertTrue("${message.top}", message.top >= STATUS_BAR)
    }

    @Test
    fun rail_replacesTheBar_andTheMiniPlayerSitsUnderTheContent() {
        setScaffold(usesNavigationRail = true, insets = sideSystemBar(left = SYSTEM_BAR))

        composeTestRule.onNodeWithTag("bar").assertDoesNotExist()
        val rail = bounds("rail")
        assertEquals(0.dp, rail.left)
        assertEquals(0.dp, rail.top)
        assertEquals(root().height, rail.bottom)
        assertEquals(rail.right, bounds("mini").left)
        assertEquals(root().right, bounds("mini").right)
        assertEquals(bounds("content").bottom, bounds("mini").top)
        assertEquals(root().height, bounds("mini").bottom)
    }

    @Test
    fun rail_takesTheSideAndTopInsets_andTheContentDoesNotRepeatThem() {
        setScaffold(usesNavigationRail = true, insets = sideSystemBar(left = SYSTEM_BAR))

        val rail = bounds("rail")
        assertTrue(rail.width >= RAIL_WIDTH + SYSTEM_BAR)
        assertEquals(rail.right, bounds("content").left)
        assertEquals(STATUS_BAR, bounds("content").top)
        val items = railItems()
        assertEquals(TopLevelDestination.entries.size, items.size)
        items.forEach {
            assertTrue(it.left >= SYSTEM_BAR)
            assertTrue(it.top >= STATUS_BAR)
        }
    }

    @Test
    fun rail_rightToLeft_sitsOnTheRight_andTakesTheRightInset() {
        setScaffold(
            usesNavigationRail = true,
            insets = sideSystemBar(right = SYSTEM_BAR),
            layoutDirection = LayoutDirection.Rtl,
        )

        val rail = bounds("rail")
        assertEquals(root().right, rail.right)
        assertTrue(rail.width >= RAIL_WIDTH + SYSTEM_BAR)
        assertEquals(0.dp, bounds("content").left)
        assertEquals(rail.left, bounds("content").right)
        assertEquals(rail.left, bounds("mini").right)
        railItems().forEach { assertTrue(it.right <= root().right - SYSTEM_BAR) }
    }

    @Test
    fun switchingBetweenBarAndRail_keepsTheContentState() {
        setScaffold(insets = null)
        val (rememberedBefore, savedBefore) = remembered to saved

        usesRail = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rail").assertExists()
        composeTestRule.onNodeWithTag("bar").assertDoesNotExist()
        assertEquals(rememberedBefore, remembered)
        assertEquals(savedBefore, saved)

        usesRail = false
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bar").assertExists()
        assertEquals(rememberedBefore, remembered)
        assertEquals(savedBefore, saved)
    }

    @Test
    fun recreatingWithTheOtherNavigation_keepsTheSavedContentState() {
        setScaffold(insets = null)
        val savedInTheBar = saved

        usesRail = true
        restorationTester.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithTag("rail").assertExists()
        assertEquals(savedInTheBar, saved)

        usesRail = false
        restorationTester.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithTag("bar").assertExists()
        assertEquals(savedInTheBar, saved)
    }

    private fun railItems() = composeTestRule.onAllNodes(isSelectable()).fetchSemanticsNodes().map {
        with(composeTestRule.density) {
            it.boundsInRoot.run { DpRect(left.toDp(), top.toDp(), right.toDp(), bottom.toDp()) }
        }
    }

    @Test
    fun rail_withoutASong_contentEndsAboveTheBottomInset() {
        miniPlayerHeight = 0.dp
        setScaffold(usesNavigationRail = true)

        assertContentEndsAbove(SYSTEM_BAR)
        assertEquals(root().height, bounds("rail").bottom)
    }

    @Test
    fun hidingTheBars_hidesTheRailWithTheTransition_andGivesTheSideInsetBackToTheContent() {
        setScaffold(usesNavigationRail = true, insets = sideSystemBar(left = SYSTEM_BAR))
        composeTestRule.mainClock.autoAdvance = false
        val start = composeTestRule.mainClock.currentTime

        barsVisible = false
        advanceFramesWhile(check = { assertTrue(bounds("content").left >= SYSTEM_BAR) }) {
            isShown("rail") || isShown("mini")
        }
        composeTestRule.mainClock.advanceTimeByFrame()

        val duration = composeTestRule.mainClock.currentTime - start
        assertTrue("$duration", duration in TRANSITION_DURATION_MS..TRANSITION_DURATION_MS + 100L)
        assertEquals(SYSTEM_BAR, bounds("content").left)
        assertContentEndsAbove(0.dp)
    }

    @Test
    fun message_withTheRail_showsBesideTheRailAndAboveTheMiniPlayer() {
        setScaffold(usesNavigationRail = true, insets = sideSystemBar(left = SYSTEM_BAR))

        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }

        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(message.left >= bounds("rail").right)
        assertTrue(message.bottom <= bounds("mini").top)
    }

    private fun root() = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()

    private fun Dp.px(): Int = with(composeTestRule.density) { roundToPx() }

    private fun bottomSystemBar(): WindowInsetsCompat = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, SYSTEM_BAR.px()))
        .build()

    private fun statusAndBottomSystemBars(): WindowInsetsCompat = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, SYSTEM_BAR.px()))
        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, STATUS_BAR.px(), 0, 0))
        .build()

    private fun sideSystemBar(left: Dp = 0.dp, right: Dp = 0.dp): WindowInsetsCompat = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(left.px(), 0, right.px(), 0))
        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, STATUS_BAR.px(), 0, 0))
        .build()

    private companion object {
        const val MESSAGE = "Música adicionada"
        val SYSTEM_BAR = 48.dp
        val STATUS_BAR = 24.dp
        val RAIL_WIDTH = 80.dp
        val MAX_TOP_MESSAGE_HEIGHT = 96.dp
        val AREA_LEFT = 40.dp
        val AREA_TOP = 160.dp
        val AREA_SIZE = 300.dp
        const val MAX_TRANSITION_FRAMES = 60
        val MINI_PLAYER_HEIGHT = 56.dp
        val BAR_HEIGHT = 81.dp + SYSTEM_BAR
    }
}
