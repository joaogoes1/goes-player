package com.goesplayer.presentation.home.tabs

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.goesplayer.AppTheme
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.library.SongCollection
import com.goesplayer.library.song
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FolderTabTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val openedFolders = mutableListOf<SongCollection>()

    private fun music(id: Long, folderPath: String?, folderName: String?) =
        song(id, folderPath = folderPath).copy(folderName = folderName)

    private fun setTab(songs: List<Song>) {
        composeTestRule.setContent {
            AppTheme {
                FolderTab(
                    openCollection = { openedFolders += it },
                    songList = songs,
                )
            }
        }
    }

    private val songsOnDevice = listOf(
        music(19, "Music/Samsung", "Samsung"),
        music(767, "Music/Teste A", "Teste A"),
        music(768, "Music/Teste A", "Teste A"),
        music(769, "Music/Teste B", "Teste B"),
        music(771, "Download/Teste A", "Teste A"),
        music(800, null, null),
    )

    @Test
    fun showsEachFolderOnce_withTieBreakerPathForRepeatedNames() {
        setTab(songsOnDevice)

        listOf("Samsung", "Download/Teste A", "Music/Teste A", "Teste B").forEach { label ->
            composeTestRule.onAllNodesWithText(label).assertCountEquals(1)
        }
        composeTestRule.onNodeWithText("Teste A").assertDoesNotExist()
    }

    @Test
    fun clickOnRepeatedFolderName_opensThatFolder() {
        setTab(songsOnDevice)

        composeTestRule.onNodeWithText("Music/Teste A").performClick()

        assertEquals(
            listOf(SongCollection.ByFolder("Music/Teste A")),
            openedFolders,
        )
    }

    @Test
    fun clickOnUniqueFolder_opensThatFolder() {
        setTab(songsOnDevice)

        composeTestRule.onNodeWithText("Samsung").performClick()

        assertEquals(
            listOf(SongCollection.ByFolder("Music/Samsung")),
            openedFolders,
        )
    }

    @Test
    fun noFolders_showsEmptyState() {
        setTab(listOf(music(800, null, null)))

        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.folder_tab_empty_state_message))
            .assertIsDisplayed()
    }
}
