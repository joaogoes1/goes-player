package com.goesplayer.playlists.impl.ui.playlists

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
class PlaylistRowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private val restorationTester = StateRestorationTester(composeTestRule)

    private fun setRow(name: String = "Domingo", songCount: Int = 3, fontScale: Float = 1f) {
        restorationTester.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                AppTheme {
                    Box(Modifier.testTag("row")) {
                        PlaylistRow(
                            name = name,
                            songCount = songCount,
                            onClick = { calls += "open" },
                            onDeleteClick = { calls += "delete" },
                        )
                    }
                }
            }
        }
    }

    private fun row() = composeTestRule.onNodeWithTag("row")

    private fun playlist() =
        composeTestRule.onNode(hasClickAction() and !hasContentDescription("Mais opções", substring = true))

    private fun options(name: String = "Domingo") =
        composeTestRule.onNodeWithContentDescription("Mais opções para $name")

    private fun delete() = composeTestRule.onNodeWithText("Excluir playlist")

    @Test
    fun playlist_isOneButtonReadOnce() {
        setRow()

        playlist()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasContentDescription("Domingo, 3 músicas"))
        composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).assertCountEquals(0)
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(2)
    }

    @Test
    fun oneSong_isSingular() {
        setRow(songCount = 1)

        playlist().assert(hasContentDescription("Domingo, 1 música"))
    }

    @Test
    fun withoutSongs_saysSo() {
        setRow(songCount = 0)

        playlist().assert(hasContentDescription("Domingo, Nenhuma música"))
    }

    @Test
    fun click_opensThePlaylist() {
        setRow()

        playlist().performClick()

        assertEquals(listOf("open"), calls)
        delete().assertDoesNotExist()
    }

    @Test
    fun options_deleteThePlaylist_andClose() {
        setRow()

        options().performClick()
        delete().assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf("delete"), calls)
        delete().assertDoesNotExist()
    }

    @Test
    fun longClick_hasALabel_andOpensTheSameOptions() {
        setRow()

        playlist()
            .assert(
                SemanticsMatcher("the long click has a label") {
                    it.config[SemanticsActions.OnLongClick].label == "Mais opções"
                }
            )
            .performTouchInput { longClick() }

        delete().performClick()
        assertEquals(listOf("delete"), calls)
    }

    @Test
    fun recreating_keepsTheOptionsOpen() {
        setRow()
        options().performClick()

        restorationTester.emulateSavedInstanceStateRestore()

        delete().assertIsDisplayed()
    }

    @Test
    fun touchTargets_haveAtLeast48Dp() {
        setRow()

        options().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        row().assertHeightIsEqualTo(80.dp)
    }

    @Test
    fun longName_growsTheRow() {
        setRow(name = "Nome de playlist com quarenta caracteres")

        composeTestRule.textLayouts().forEach { assertFalse(it.text, it.isCut) }
        row().assertHeightIsAtLeast(80.dp)
    }

    @Test
    fun largeFont_showsTheLongestNameWhole() {
        val names = listOf("Nome de playlist com quarenta caracteres", "W".repeat(40))
        var name by mutableStateOf(names.first())
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                AppTheme { PlaylistRow(name = name, songCount = 3, onClick = {}, onDeleteClick = {}) }
            }
        }

        names.forEach {
            name = it
            composeTestRule.waitForIdle()
            val layouts = composeTestRule.textLayouts()
            assertEquals(listOf(it, "3 músicas"), layouts.map { layout -> layout.text })
            layouts.forEach { layout -> assertFalse(layout.text, layout.isCut) }
        }
    }

    @Test
    fun largeFont_cutsNoText() {
        setRow(name = "Músicas para correr", songCount = 12_345, fontScale = 2f)

        composeTestRule.textLayouts().forEach { assertFalse(it.text, it.isCut) }
        options("Músicas para correr").assertWidthIsAtLeast(48.dp)
    }
}
