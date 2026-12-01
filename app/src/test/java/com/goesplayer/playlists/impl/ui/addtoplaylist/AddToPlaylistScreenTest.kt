package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "pt-rBR")
class AddToPlaylistScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun setPrompt(vararg songTitles: String) {
        composeTestRule.setContent {
            AppTheme {
                AddToPlaylistScreen(
                    uiState = AddToPlaylistUiState.Loaded(
                        playlists = emptyList(),
                        duplicatePrompt = DuplicatePrompt(songTitles.toList(), "Rock"),
                    ),
                    onPlaylistClick = {},
                    onConfirm = {},
                    onConfirmDuplicates = {},
                    onDismissDuplicates = {},
                )
            }
        }
    }

    private fun assertTextExists(text: String) {
        composeTestRule.onNodeWithText(text).assertExists()
    }

    @Test
    fun oneDuplicateSong_namesIt() {
        setPrompt("Máscara")

        assertTextExists("Música já está na playlist")
        assertTextExists("Máscara já está na playlist Rock. Deseja adicionar de novo?")
    }

    @Test
    fun severalDuplicateSongs_showsTheirCount() {
        setPrompt("Máscara", "Equalize")

        assertTextExists("Músicas já estão na playlist")
        assertTextExists("2 músicas já estão na playlist Rock. Deseja adicionar de novo?")
    }
}
