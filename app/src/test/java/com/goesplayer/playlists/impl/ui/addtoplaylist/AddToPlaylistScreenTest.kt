package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import com.goesplayer.library.Song
import com.goesplayer.library.song
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.PlaylistNameError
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
@Config(qualifiers = "pt-rBR-w360dp-h640dp-mdpi")
class AddToPlaylistScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val domingo = Playlist(PlaylistId(3), "Domingo", songCount = 3)
    private val favoritas = Playlist(PlaylistId(5), "Favoritas", songCount = 1)
    private val ventoSul = song(1, title = "Vento Sul", artist = "Lia Ferraz")
    private val calls = mutableListOf<String>()

    private fun setScreen(uiState: AddToPlaylistUiState, fontScale: Float = 1f) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                AppTheme {
                    AddToPlaylistScreen(
                        uiState = uiState,
                        onPlaylistClick = { calls += "add ${it.value}" },
                        onCreateClick = { calls += "new" },
                        onNameChange = {},
                        onCreatePlaylist = { calls += "create $it" },
                        onDismissCreateDialog = { calls += "dismiss create" },
                        onConfirmDuplicates = { calls += "confirm duplicates" },
                        onDismissDuplicates = { calls += "dismiss duplicates" },
                        onCancel = { calls += "cancel" },
                    )
                }
            }
        }
    }

    private fun loaded(
        playlists: List<Playlist> = listOf(domingo, favoritas),
        songs: List<Song> = listOf(ventoSul),
        dialog: AddToPlaylistDialog = AddToPlaylistDialog.None,
    ) = AddToPlaylistUiState.Loaded(songs = songs, playlists = playlists, dialog = dialog)

    private fun duplicates(vararg songTitles: String) =
        loaded(dialog = AddToPlaylistDialog.ConfirmDuplicates(songTitles.toList(), "Rock"))

    private fun button(text: String) = composeTestRule.onNode(hasText(text) and hasClickAction())

    private fun playlist(description: String) = composeTestRule.onNodeWithContentDescription(description)

    private fun assertTextExists(text: String) {
        composeTestRule.onNodeWithText(text).assertExists()
    }

    private fun assertNothingIsCut() {
        val layouts = composeTestRule.textLayouts()
        assertTrue(layouts.isNotEmpty())
        layouts.forEach { assertFalse(it.text, it.isCut) }
    }

    private val emptyMessage get() = composeTestRule.onNodeWithText("Você ainda não tem nenhuma playlist criada")

    private val progress get() = composeTestRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))

    private fun hasClickLabel(label: String?) = SemanticsMatcher("the click label is $label") {
        it.config[SemanticsActions.OnClick].label == label
    }

    @Test
    fun title_isAHeading_withTheSong() {
        setScreen(loaded())

        composeTestRule.onNode(hasText("Adicionar à playlist") and isHeading()).assertIsDisplayed()
        assertTextExists("Vento Sul · Lia Ferraz")
    }

    @Test
    fun panel_tellsItsTitle() {
        setScreen(loaded())

        composeTestRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Adicionar à playlist"))
            .assertExists()
    }

    @Test
    fun songWithoutAnArtist_saysSo() {
        setScreen(loaded(songs = listOf(song(1, title = "Vento Sul", artist = null))))

        assertTextExists("Vento Sul · Artista desconhecido")
    }

    @Test
    fun severalSongs_showTheirCount() {
        setScreen(loaded(songs = listOf(song(1), song(2))))

        assertTextExists("2 músicas")
    }

    @Test
    fun songThatIsGone_leavesOnlyTheTitle() {
        setScreen(loaded(songs = emptyList()))

        composeTestRule.onNodeWithText("0 músicas").assertDoesNotExist()
        composeTestRule.onNode(hasText("Adicionar à playlist") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun playlist_isOneButton_thatSaysWhatItDoes() {
        setScreen(loaded(playlists = listOf(domingo)))

        playlist("Domingo, 3 músicas")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasClickLabel("Adicionar à playlist Domingo"))
            .assertHeightIsAtLeast(64.dp)
        composeTestRule.onNodeWithText("Domingo").assertDoesNotExist()
        composeTestRule.onAllNodes(isToggleable()).assertCountEquals(0)
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(3)
    }

    @Test
    fun tapOnAPlaylist_addsToIt() {
        setScreen(loaded())

        playlist("Favoritas, 1 música").performClick()

        assertEquals(listOf("add 5"), calls)
    }

    @Test
    fun playlistWithoutSongs_saysSo() {
        setScreen(loaded(playlists = listOf(domingo.copy(songCount = 0))))

        playlist("Domingo, Nenhuma música").assertIsDisplayed()
    }

    @Test
    fun newPlaylist_isAButton() {
        setScreen(loaded())

        button("Nova playlist")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHeightIsAtLeast(64.dp)
            .performClick()

        assertEquals(listOf("new"), calls)
        emptyMessage.assertDoesNotExist()
    }

    @Test
    fun cancel_closes() {
        setScreen(loaded())

        button("Cancelar").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf("cancel"), calls)
    }

    @Test
    fun thereIsNoConfirmButton() {
        setScreen(loaded())

        button("Confirmar").assertDoesNotExist()
        button("Concluído").assertDoesNotExist()
    }

    @Test
    fun withoutPlaylists_saysSo_andStillCreates() {
        setScreen(loaded(playlists = emptyList()))

        emptyMessage.assertIsDisplayed()
        button("Nova playlist").performClick()

        assertEquals(listOf("new"), calls)
    }

    @Test
    fun loading_showsTheProgress_andCanBeCancelled() {
        setScreen(AddToPlaylistUiState.Loading)

        progress.assertIsDisplayed()
        button("Nova playlist").assertDoesNotExist()
        emptyMessage.assertDoesNotExist()
        button("Cancelar").performClick()

        assertEquals(listOf("cancel"), calls)
    }

    @Test
    fun loaded_hidesTheProgress() {
        setScreen(loaded())

        progress.assertDoesNotExist()
        composeTestRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun manyPlaylists_scroll_withCancelAlwaysVisible() {
        setScreen(loaded(playlists = List(30) { Playlist(PlaylistId(it.toLong()), "Playlist $it", songCount = 2) }))
        button("Cancelar").assertIsDisplayed()

        composeTestRule.onNode(hasScrollAction()).performScrollToIndex(31)

        playlist("Playlist 29, 2 músicas").assertIsDisplayed().performClick()
        button("Cancelar").assertIsDisplayed()
        assertEquals(listOf("add 29"), calls)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-land-mdpi")
    fun landscape_withALargeFont_reachesEverything() {
        setScreen(loaded(), fontScale = 2f)
        button("Cancelar").assertIsDisplayed()

        composeTestRule.onNode(hasScrollAction()).performScrollToIndex(3)

        playlist("Favoritas, 1 música").assertIsDisplayed()
        button("Cancelar").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h1600dp-mdpi")
    fun largeFont_cutsNoText() {
        val names = listOf("Nome de playlist com quarenta caracteres", "W".repeat(40))
        val longSong = song(1, title = "Um título de música bem comprido".repeat(3), artist = "Artista".repeat(10))
        setScreen(
            loaded(
                songs = listOf(longSong),
                playlists = names.mapIndexed { i, name -> Playlist(PlaylistId(i.toLong()), name, songCount = 12_345) },
            ),
            fontScale = 2f,
        )

        assertNothingIsCut()
        playlist("${names[1]}, 12345 músicas").assertIsDisplayed()
    }

    @Test
    fun createDialog_showsTheError_andCreates() {
        setScreen(loaded(dialog = AddToPlaylistDialog.Create(PlaylistNameError.Duplicate)))

        composeTestRule.onNode(hasText("Já existe uma playlist com esse nome")).assertIsDisplayed()
        button("Criar").performClick()

        assertEquals(listOf("create "), calls)
    }

    @Test
    fun oneDuplicateSong_namesIt() {
        setScreen(duplicates("Máscara"))

        composeTestRule.onNode(hasText("Música já está na playlist") and isHeading()).assertIsDisplayed()
        assertTextExists("Máscara já está na playlist Rock. Deseja adicionar de novo?")
    }

    @Test
    @Config(qualifiers = "ja-w360dp-h640dp-mdpi")
    fun oneDuplicateSong_inALanguageWithoutSingular_keepsTitleAndTextTogether() {
        setScreen(duplicates("Máscara"))

        assertTextExists("Música já está na playlist")
        assertTextExists("Máscara já está na playlist Rock. Deseja adicionar de novo?")
    }

    @Test
    fun severalDuplicateSongs_showsTheirCount() {
        setScreen(duplicates("Máscara", "Equalize"))

        assertTextExists("Músicas já estão na playlist")
        assertTextExists("2 músicas já estão na playlist Rock. Deseja adicionar de novo?")
    }

    @Test
    fun duplicatesDialog_confirms() {
        setScreen(duplicates("Máscara"))

        button("Adicionar de novo").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf("confirm duplicates"), calls)
    }

    @Test
    fun duplicatesDialog_dismisses() {
        setScreen(duplicates("Máscara"))

        composeTestRule.onAllNodes(hasText("Cancelar") and hasClickAction())[1]
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(listOf("dismiss duplicates"), calls)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h1600dp-mdpi")
    fun duplicatesDialog_withALargeFont_cutsNoText() {
        setScreen(duplicates("Um título de música bem comprido".repeat(3)), fontScale = 2f)

        assertNothingIsCut()
    }
}
