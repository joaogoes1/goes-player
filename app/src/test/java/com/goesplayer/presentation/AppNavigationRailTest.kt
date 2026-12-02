package com.goesplayer.presentation

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w640dp-h360dp-land-mdpi")
class AppNavigationRailTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<TopLevelDestination>()

    private fun setRail() {
        composeTestRule.setContent {
            AppTheme { AppNavigationRail(selected = TopLevelDestination.Library, onSelect = { clicks += it }) }
        }
    }

    private fun label(destination: TopLevelDestination) =
        composeTestRule.onNodeWithText(composeTestRule.activity.getString(destination.label), useUnmergedTree = true)

    private fun item(destination: TopLevelDestination) =
        composeTestRule.onNodeWithText(composeTestRule.activity.getString(destination.label))

    private fun layoutOf(destination: TopLevelDestination): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        label(destination).fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)
            ?.action?.invoke(results)
        return results.single()
    }

    @Test
    fun clicks_reachTheirDestination() {
        setRail()

        TopLevelDestination.entries.forEach { label(it).performClick() }

        assertEquals(TopLevelDestination.entries.toList(), clicks)
    }

    @Test
    fun theSelectedItem_isSelected_andItsLabelIsBold() {
        setRail()

        TopLevelDestination.entries.forEach {
            if (it == TopLevelDestination.Library) item(it).assertIsSelected() else item(it).assertIsNotSelected()
            val weight = layoutOf(it).layoutInput.style.fontWeight
            assertEquals(it == TopLevelDestination.Library, weight == FontWeight.Bold)
        }
    }

    @Test
    fun labels_areAlwaysShown_andTheItemsAreLargeTargets() {
        setRail()

        assertLabelsFit()
        val items = composeTestRule.onAllNodes(isSelectable()).fetchSemanticsNodes()
        assertEquals(TopLevelDestination.entries.size, items.size)
        items.forEach {
            val size = with(composeTestRule.density) { it.size.toSize().toDpSize() }
            assertTrue("$size", size.width >= 48.dp && size.height >= 48.dp)
        }
    }

    @Test
    @Config(fontScale = 2f)
    fun labels_fitWithALargeFont_withoutShrinking() {
        setRail()

        assertLabelsFit()
        TopLevelDestination.entries.forEach {
            val input = layoutOf(it).layoutInput
            assertEquals(12.sp, input.style.fontSize)
            assertEquals(2f, input.density.fontScale)
        }
    }

    @Test
    fun railHeight_followsTheLabelHeight() {
        assertEquals(184.dp, navigationRailHeight(labelHeight = 16.dp))
        assertEquals(232.dp, navigationRailHeight(labelHeight = 32.dp))
    }

    @Test
    @Config(qualifiers = "w700dp-h190dp-land-mdpi")
    fun aLowWideWindow_usesTheRail_whenTheItemsFit() {
        assertEquals(true, usesRail(fontScale = 1f))
    }

    @Test
    @Config(qualifiers = "w700dp-h190dp-land-mdpi")
    fun aLowWideWindow_usesTheBar_whenALargeFontDoesNotFitTheRail() {
        assertEquals(false, usesRail(fontScale = 2f))
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-mdpi")
    fun aPhoneInLandscape_keepsTheRail_withALargeFont() {
        assertEquals(true, usesRail(fontScale = 2f))
    }

    private fun usesRail(fontScale: Float): Boolean? {
        var usesRail: Boolean? = null
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                AppTheme { usesRail = usesNavigationRailWindow() }
            }
        }
        composeTestRule.waitForIdle()
        return usesRail
    }

    private fun assertLabelsFit() {
        TopLevelDestination.entries.forEach {
            val layout = layoutOf(it)
            assertFalse(it.name, layout.isCut)
            assertEquals(it.name, 1, layout.lineCount)
            val label = label(it).getUnclippedBoundsInRoot()
            val item = item(it).getUnclippedBoundsInRoot()
            assertTrue(it.name, label.left >= item.left + 4.dp && label.right <= item.right - 4.dp)
        }
    }
}
