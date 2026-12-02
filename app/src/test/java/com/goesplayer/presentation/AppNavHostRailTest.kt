package com.goesplayer.presentation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w844dp-h390dp-land-mdpi")
internal class AppNavHostRailTest : AppNavHostTestBase() {

    @Test
    fun inALandscapeWindow_theDestinationsAreStackedInARailBesideTheContent() {
        val items = composeTestRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        ).fetchSemanticsNodes().map { node ->
            with(composeTestRule.density) {
                node.boundsInRoot.run { DpRect(left.toDp(), top.toDp(), right.toDp(), bottom.toDp()) }
            }
        }
        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val miniPlayer = composeTestRule.onNodeWithTag("mini").getUnclippedBoundsInRoot()

        assertEquals(TopLevelDestination.entries.size, items.size)
        items.zipWithNext { above, below ->
            assertEquals((above.left + above.right).value / 2, (below.left + below.right).value / 2, 0.5f)
            assertTrue(below.top >= above.bottom)
        }
        assertTrue(items.all { it.right <= miniPlayer.left })
        assertEquals(root.right, miniPlayer.right)
        assertEquals(root.bottom, miniPlayer.bottom)
    }
}
