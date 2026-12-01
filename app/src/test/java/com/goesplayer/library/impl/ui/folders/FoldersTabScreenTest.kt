package com.goesplayer.library.impl.ui.folders

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FoldersTabScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val openedPaths = mutableListOf<String>()

    private fun setScreen(folders: List<FolderItem>) {
        composeTestRule.setContent {
            AppTheme {
                FoldersTabScreen(
                    uiState = FoldersUiState.Loaded(folders = folders),
                    onFolderClick = { openedPaths += it },
                )
            }
        }
    }

    private val foldersOnDevice = listOf(
        FolderItem("Music/Samsung", "Samsung"),
        FolderItem("Download/Teste A", "Download/Teste A"),
        FolderItem("Music/Teste A", "Music/Teste A"),
    )

    @Test
    fun showsEachFolderLabelOnce() {
        setScreen(foldersOnDevice)

        foldersOnDevice.forEach { composeTestRule.onAllNodesWithText(it.label).assertCountEquals(1) }
    }

    @Test
    fun clickOnAFolder_opensItsPath() {
        setScreen(foldersOnDevice)

        composeTestRule.onNodeWithText("Music/Teste A").performClick()

        assertEquals(listOf("Music/Teste A"), openedPaths)
    }

    @Test
    fun clickOnAFolderWithAShortLabel_opensItsFullPath() {
        setScreen(foldersOnDevice)

        composeTestRule.onNodeWithText("Samsung").performClick()

        assertEquals(listOf("Music/Samsung"), openedPaths)
    }

    @Test
    fun noFolders_showsEmptyState() {
        setScreen(emptyList())

        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.folder_tab_empty_state_message))
            .assertIsDisplayed()
    }
}
