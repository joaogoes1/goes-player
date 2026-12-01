package com.goesplayer.library.impl.ui.folders

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
class FoldersTabScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val openedPaths = mutableListOf<String>()

    private fun setScreen(uiState: FoldersUiState) {
        composeTestRule.setContent {
            AppTheme {
                FoldersTabScreen(uiState = uiState, onFolderClick = { openedPaths += it })
            }
        }
    }

    private val foldersOnDevice = listOf(
        FolderItem("Music/Samsung", "Samsung", 1),
        FolderItem("Download/Teste A", "Download/Teste A", 2),
        FolderItem("Music/Teste A", "Music/Teste A", 3),
    )

    private fun row(description: String) =
        composeTestRule.onNode(hasClickAction() and hasContentDescription(description))

    @Test
    fun eachFolder_isOneButtonWithItsLabelAndCount() {
        setScreen(FoldersUiState.Loaded(foldersOnDevice))

        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        listOf("Samsung, 1 música", "Download/Teste A, 2 músicas", "Music/Teste A, 3 músicas").forEach {
            row(it).assert(button).assertIsDisplayed()
        }
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(3)
    }

    @Test
    fun clickOnAFolder_opensItsPath() {
        setScreen(FoldersUiState.Loaded(foldersOnDevice))

        row("Music/Teste A, 3 músicas").performClick()

        assertEquals(listOf("Music/Teste A"), openedPaths)
    }

    @Test
    fun clickOnAFolderWithAShortLabel_opensItsFullPath() {
        setScreen(FoldersUiState.Loaded(foldersOnDevice))

        row("Samsung, 1 música").performClick()

        assertEquals(listOf("Music/Samsung"), openedPaths)
    }

    @Test
    fun loading_doesNotSayThereIsNothing() {
        setScreen(FoldersUiState.Loading)

        composeTestRule.onNodeWithText("Nenhuma pasta encontrada").assertDoesNotExist()
        composeTestRule.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun empty_saysSo() {
        setScreen(FoldersUiState.Empty)

        composeTestRule.onNodeWithText("Nenhuma pasta encontrada").assertIsDisplayed()
    }
}
