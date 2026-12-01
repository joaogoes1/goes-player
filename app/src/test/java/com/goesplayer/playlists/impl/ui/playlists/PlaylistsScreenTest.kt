package com.goesplayer.playlists.impl.ui.playlists

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.PlaylistNameError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "pt-rBR-w360dp-h640dp-mdpi")
class PlaylistsScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val domingo = Playlist(PlaylistId(3), "Domingo", songCount = 3)
    private val favoritas = Playlist(PlaylistId(5), "Favoritas", songCount = 1)
    private val calls = mutableListOf<String>()

    private fun setScreen(uiState: PlaylistsUiState) {
        composeTestRule.setContent {
            AppTheme {
                PlaylistsScreen(
                    uiState = uiState,
                    onPlaylistClick = { calls += "open ${it.value}" },
                    onDeleteClick = { calls += "delete ${it.value}" },
                    onCreateClick = { calls += "new" },
                    onNameChange = {},
                    onCreatePlaylist = { calls += "create $it" },
                    onConfirmDelete = { calls += "confirm" },
                    onDismissDialog = { calls += "dismiss" },
                )
            }
        }
    }

    private fun new() = composeTestRule.onNode(hasText("Nova playlist") and hasClickAction())

    private fun button(text: String) = composeTestRule.onNode(hasText(text) and hasClickAction())

    private val emptyMessage get() = composeTestRule.onNodeWithText("Você ainda não tem nenhuma playlist criada")

    @Test
    fun title_isAHeading() {
        setScreen(PlaylistsUiState.Loading)

        composeTestRule.onNode(hasText("Playlists") and isHeading()).assertIsDisplayed()
        new().assertDoesNotExist()
    }

    @Test
    fun clickOnAPlaylist_opensIt() {
        setScreen(PlaylistsUiState.Loaded(listOf(domingo, favoritas)))

        composeTestRule.onNodeWithContentDescription("Favoritas, 1 música").performClick()

        assertEquals(listOf("open 5"), calls)
    }

    @Test
    fun options_deleteTheirOwnPlaylist() {
        setScreen(PlaylistsUiState.Loaded(listOf(domingo, favoritas)))

        composeTestRule.onNodeWithContentDescription("Mais opções para Favoritas").performClick()
        button("Excluir playlist").performClick()

        assertEquals(listOf("delete 5"), calls)
    }

    @Test
    fun newPlaylist_isAButtonAtTheTop() {
        setScreen(PlaylistsUiState.Loaded(listOf(domingo)))

        new()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHeightIsAtLeast(72.dp)
            .performClick()

        assertEquals(listOf("new"), calls)
        emptyMessage.assertDoesNotExist()
    }

    @Test
    fun withoutPlaylists_saysSo_andStillCreates() {
        setScreen(PlaylistsUiState.Loaded(emptyList()))

        emptyMessage.assertIsDisplayed()
        new().performClick()

        assertEquals(listOf("new"), calls)
    }

    @Test
    fun withoutADialog_showsNone() {
        setScreen(PlaylistsUiState.Loaded(listOf(domingo)))

        composeTestRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun createDialog_showsTheError_andCreates() {
        setScreen(
            PlaylistsUiState.Loaded(listOf(domingo), PlaylistsDialog.Create(PlaylistNameError.Duplicate))
        )

        composeTestRule.onNode(hasText("Já existe uma playlist com esse nome")).assertIsDisplayed()
        button("Criar").performClick()
        button("Cancelar").performClick()

        assertEquals(listOf("create ", "dismiss"), calls)
    }

    @Test
    fun deleteDialog_hasTheNameOfThePlaylist() {
        setScreen(PlaylistsUiState.Loaded(listOf(domingo), PlaylistsDialog.ConfirmDelete(domingo)))

        composeTestRule.onNodeWithText("Excluir “Domingo”?").assertIsDisplayed()
        button("Excluir playlist").performClick()
        button("Cancelar").performClick()

        assertEquals(listOf("confirm", "dismiss"), calls)
    }
}
