package com.goesplayer.presentation

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.goesplayer.core.designsystem.AppTheme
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
@Config(qualifiers = "w320dp-h640dp-xhdpi")
class AppNavigationBarTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<TopLevelDestination>()

    private fun setBar() {
        composeTestRule.setContent {
            AppTheme { AppNavigationBar(selected = TopLevelDestination.Library, onSelect = { clicks += it }) }
        }
    }

    private fun label(destination: TopLevelDestination) =
        composeTestRule.onNodeWithText(composeTestRule.activity.getString(destination.label), useUnmergedTree = true)

    private fun layoutOf(destination: TopLevelDestination): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        label(destination).fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)
            ?.action?.invoke(results)
        return results.single()
    }

    @Test
    fun clicks_reachTheirDestination() {
        setBar()

        TopLevelDestination.entries.forEach { label(it).performClick() }

        assertEquals(TopLevelDestination.entries.toList(), clicks)
    }

    @Test
    fun theSelectedLabel_isBold() {
        setBar()

        TopLevelDestination.entries.forEach {
            val weight = layoutOf(it).layoutInput.style.fontWeight
            assertEquals(it == TopLevelDestination.Library, weight == FontWeight.Bold)
        }
    }

    @Test
    fun labels_keepTheirSize_withTheDefaultFont() {
        setBar()

        assertLabelsFit()
        TopLevelDestination.entries.forEach {
            assertEquals(12f, layoutOf(it).layoutInput.style.fontSize.value, 0.01f)
        }
    }

    @Test
    @Config(fontScale = 2f)
    fun labels_fitWithALargeFont() {
        setBar()

        assertLabelsFit()
        val items = composeTestRule.onAllNodes(isSelectable()).fetchSemanticsNodes()
        assertEquals(TopLevelDestination.entries.size, items.size)
        TopLevelDestination.entries.forEach { assertTrue(label(it).getUnclippedBoundsInRoot().height > 16.dp) }
    }

    private fun assertLabelsFit() {
        TopLevelDestination.entries.forEach {
            val layout = layoutOf(it)
            assertFalse(it.name, layout.hasVisualOverflow)
            assertEquals(it.name, 1, layout.lineCount)
        }
    }
}
