package com.goesplayer.library.impl.ui.library

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.goesplayer.library.impl.R
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.designsystem.Spacing
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h640dp-mdpi")
class LibraryScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val restorationTester by lazy { StateRestorationTester(composeTestRule) }

    private fun setScreen() {
        restorationTester.setContent {
            AppTheme {
                LibraryScreen { section ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .testTag("page")
                    ) {
                        Text(content(section))
                    }
                }
            }
        }
    }

    private fun content(section: LibrarySection) = "content of ${section.name}"

    private fun chip(section: LibrarySection) =
        composeTestRule.onNode(isSelectable() and hasText(composeTestRule.activity.getString(section.title)))

    private fun assertOnlySelected(selected: LibrarySection) {
        LibrarySection.entries.forEach { section ->
            if (section == selected) chip(section).assertIsSelected() else chip(section).assertIsNotSelected()
        }
    }

    private fun assertOnlyPage(shown: LibrarySection) {
        composeTestRule.onNodeWithText(content(shown)).assertIsDisplayed()
        LibrarySection.entries.filter { it != shown }.forEach { section ->
            composeTestRule.onNodeWithText(content(section)).assertDoesNotExist()
        }
    }

    @Test
    fun startsOnTheSongs() {
        setScreen()

        assertOnlySelected(LibrarySection.Songs)
        assertOnlyPage(LibrarySection.Songs)
    }

    @Test
    fun title_isAHeading() {
        setScreen()

        val title = composeTestRule.activity.getString(R.string.library_title)
        composeTestRule.onNode(hasText(title) and isHeading()).assertIsDisplayed()
    }

    @Test
    fun clickingAChip_showsItsSection() {
        setScreen()

        listOf(LibrarySection.Folders, LibrarySection.Albums, LibrarySection.Genres).forEach { section ->
            chip(section).performScrollTo().performClick()

            assertOnlySelected(section)
            assertOnlyPage(section)
        }
    }

    @Test
    fun swiping_movesTheChipSelection() {
        setScreen()

        composeTestRule.onNodeWithTag("page").performTouchInput { swipeLeft() }
        composeTestRule.onNodeWithTag("page").performTouchInput { swipeLeft() }

        assertOnlySelected(LibrarySection.Artists)
        assertOnlyPage(LibrarySection.Artists)

        composeTestRule.onNodeWithTag("page").performTouchInput { swipeRight() }

        assertOnlySelected(LibrarySection.Albums)
        assertOnlyPage(LibrarySection.Albums)
    }

    @Test
    fun recreating_keepsTheSection_andItsChipInView() {
        setScreen()
        chip(LibrarySection.Folders).performScrollTo().performClick()

        restorationTester.emulateSavedInstanceStateRestore()

        assertOnlySelected(LibrarySection.Folders)
        assertOnlyPage(LibrarySection.Folders)
        assertFullyVisible(LibrarySection.Folders)
    }

    @Test
    fun theLastChip_startsOutOfView() {
        setScreen()

        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        assertTrue(chip(LibrarySection.Folders).getUnclippedBoundsInRoot().right > root.right)
    }

    @Test
    fun swipingToTheLastSection_bringsItsChipIntoView() {
        setScreen()

        repeat(LibrarySection.entries.size - 1) {
            composeTestRule.onNodeWithTag("page").performTouchInput { swipeLeft() }
        }
        assertFullyVisible(LibrarySection.Folders)

        repeat(LibrarySection.entries.size - 1) {
            composeTestRule.onNodeWithTag("page").performTouchInput { swipeRight() }
        }
        assertFullyVisible(LibrarySection.Songs)
    }

    @Test
    @Config(fontScale = 2f)
    fun withALargeFont_theSelectedChipIsInView() {
        setScreen()

        repeat(LibrarySection.entries.size - 1) {
            composeTestRule.onNodeWithTag("page").performTouchInput { swipeLeft() }
        }

        assertFullyVisible(LibrarySection.Folders)
    }

    @Test
    fun chips_areTabsInASelectableGroup_withTouchTargetsOf48Dp() {
        setScreen()

        val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        LibrarySection.entries.forEach { section ->
            chip(section).performScrollTo().assert(tab)
            val bounds = chip(section).fetchSemanticsNode().touchBoundsInRoot
            assertTrue(bounds.height >= 48f)
        }
        val group = SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)
        composeTestRule.onNode(group and hasAnyDescendant(tab)).assertExists()
    }

    private fun assertFullyVisible(section: LibrarySection) {
        composeTestRule.waitForIdle()
        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val chip = chip(section).getUnclippedBoundsInRoot()
        assertTrue("$chip", chip.left >= Spacing.medium && chip.right <= root.right - Spacing.medium)
    }
}
