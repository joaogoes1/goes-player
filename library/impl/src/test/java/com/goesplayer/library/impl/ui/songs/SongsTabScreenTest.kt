package com.goesplayer.library.impl.ui.songs

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.FakeLibrarySynchronizer
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playback.CurrentSong
import com.goesplayer.playback.FakePlaybackController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w360dp-h640dp-mdpi")
class SongsTabScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val restorationTester by lazy { StateRestorationTester(composeTestRule) }
    private val events = mutableListOf<Any>()
    private var uiState: SongsUiState by mutableStateOf(SongsUiState.Loading)

    private lateinit var inputModeManager: InputModeManager

    private val library = FakeLibraryRepository()
    private val synchronizer = FakeLibrarySynchronizer()
    private val controller = FakePlaybackController()

    private fun setScreen(uiState: SongsUiState, fontScale: Float? = 1f) {
        this.uiState = uiState
        composeTestRule.setContent {
            WithFontScale(fontScale) {
                inputModeManager = LocalInputModeManager.current
                AppTheme {
                    SongsTabScreen(
                        uiState = this.uiState,
                        onSongClick = { events += "play" to it },
                        onShuffleClick = { events += "shuffle" },
                        onSongOptionsClick = { events += "options" to it },
                        onAddToPlaylistClick = { events += "add" to it },
                        onAlbumClick = { events += "album" to it },
                        onArtistClick = { events += "artist" to it },
                        onDismissOptions = { events += "dismiss" },
                        onSyncClick = { events += "sync" },
                    )
                }
            }
        }
    }

    @Composable
    private fun WithFontScale(fontScale: Float?, content: @Composable () -> Unit) {
        if (fontScale == null) {
            content()
        } else {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale), content)
        }
    }

    private fun setRoute() {
        library.songs.value = SONGS
        val viewModel = SongsViewModel(library, synchronizer, controller)
        restorationTester.setContent {
            AppTheme {
                SongsTabRoute(
                    onOpenAddToPlaylist = { events += "add" to it },
                    onOpenCollection = { events += it },
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun song(title: String) = composeTestRule.onNode(
        hasClickAction() and hasContentDescription("$title, ", substring = true)
    )

    private fun options(title: String) = composeTestRule.onNodeWithContentDescription("Mais opções para $title")

    private fun button(text: String) = composeTestRule.onNode(
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and hasText(text)
    )

    private fun sheet() = composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle))

    private fun openOptions(title: String = "Areia") {
        options(title).performClick()
        sheet().assertIsDisplayed()
    }

    private fun assertNoSheet() {
        composeTestRule.waitForIdle()
        sheet().assertDoesNotExist()
        composeTestRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun loading_doesNotSayTheLibraryIsEmpty() {
        setScreen(SongsUiState.Loading)

        composeTestRule.onNodeWithText("Nenhuma música encontrada").assertDoesNotExist()
        composeTestRule.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun list_showsTheCountAndTheShuffleButton() {
        setScreen(SongsUiState.Loaded(SONGS))

        composeTestRule.onNodeWithText("2 músicas").assertIsDisplayed()
        button("Aleatório").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf<Any>("shuffle"), events)
        composeTestRule.onNode(hasText("Ordenar", substring = true)).assertDoesNotExist()
    }

    @Test
    fun oneSong_isCountedInTheSingular() {
        setScreen(SongsUiState.Loaded(SONGS.take(1)))

        composeTestRule.onNodeWithText("1 música").assertIsDisplayed()
    }

    @Test
    fun clicks_passTheSongId() {
        setScreen(SongsUiState.Loaded(SONGS))

        song("Areia").performClick()
        options("Linha 4").performClick()
        song("Linha 4").performTouchInput { longClick() }

        assertEquals(
            listOf<Any>("play" to SongId(5), "options" to SongId(7), "options" to SongId(7)),
            events,
        )
    }

    @Test
    fun onlyTheCurrentSong_isMarked() {
        setScreen(SongsUiState.Loaded(SONGS, CurrentSong(SongId(7), isPlaying = true)))

        song("Linha 4").assert(hasState("Tocando agora"))
        song("Areia").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        uiState = SongsUiState.Loaded(SONGS, CurrentSong(SongId(5), isPlaying = false))

        song("Areia").assert(hasState("Música atual"))
        song("Linha 4").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun unknownArtist_isNamed() {
        setScreen(SongsUiState.Loaded(listOf(song(1, title = "Areia", artist = null))))

        song("Areia").assert(hasContentDescription("Areia, Artista desconhecido, 3 minutos"))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun largeFont_keepsTheCountAndTheShuffleButtonWhole() {
        setScreen(SongsUiState.Loaded(List(123) { song(it + 1L) }), fontScale = 2f)

        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val count = composeTestRule.onNodeWithText("123 músicas").getUnclippedBoundsInRoot()
        val shuffle = button("Aleatório").getUnclippedBoundsInRoot()
        assertTrue(shuffle.right <= root.right && shuffle.bottom - shuffle.top >= 48.dp)
        assertTrue("$count $shuffle", count.right <= shuffle.left || count.bottom <= shuffle.top)
        assertTrue("$count", count.bottom - count.top < 60.dp)
    }

    @Test
    fun sheet_showsTheSongAndOnlyTheActionsThatExist() {
        setScreen(loadedWithOptions())

        sheet().assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Opções para Areia"))
        composeTestRule.onNode(hasText("Areia") and isHeading()).assertIsDisplayed()
        composeTestRule.onNodeWithText("Marina Lobo · Manhãs").assertIsDisplayed()
        ACTIONS.forEach { button(it).assertIsDisplayed().assertHeightIsAtLeast(56.dp) }
        listOf("Tocar a seguir", "Adicionar ao fim da fila", "Ordenar").forEach {
            composeTestRule.onNodeWithText(it).assertDoesNotExist()
        }
    }

    @Test
    fun sheet_actionsPassTheIds() {
        setScreen(loadedWithOptions())

        ACTIONS.forEach { button(it).performClick() }

        assertEquals(
            listOf<Any>("add" to SongId(5), "album" to AlbumId(1), "artist" to ArtistId(1)),
            events,
        )
    }

    @Test
    fun sheet_withoutAnAlbumOrAnArtist_doesNotOfferThem() {
        val song = song(1, title = "Areia", artist = null, album = null)
        setScreen(SongsUiState.Loaded(listOf(song), optionsSong = song))

        composeTestRule.onNodeWithText("Artista desconhecido").assertIsDisplayed()
        button("Adicionar à playlist").assertIsDisplayed()
        button("Ir para o álbum").assertDoesNotExist()
        button("Ir para o artista").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi", fontScale = 2f)
    fun sheet_withALargeFontInLandscape_scrollsToTheLastAction() {
        setScreen(loadedWithOptions("Long title ".repeat(10)), fontScale = null)

        val last = button(ACTIONS.last())
        assertEquals(2f, last.fetchSemanticsNode().layoutInfo.density.fontScale)
        val title = composeTestRule.onNode(hasText("Long title", substring = true)).getUnclippedBoundsInRoot()
        assertTrue("$title", title.bottom - title.top >= 100.dp)
        last.performScrollTo().assertIsDisplayed()

        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        assertTrue(last.getUnclippedBoundsInRoot().bottom <= root.bottom)
        last.performClick()
        assertEquals(listOf<Any>("artist" to ArtistId(1)), events)
    }

    @Test
    fun route_optionsButton_opensTheSheet_andBackClosesIt() {
        setRoute()
        openOptions()

        composeTestRule.runOnUiThread {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }

        assertNoSheet()
    }

    @Test
    fun route_clickingOutside_closesTheSheet() {
        setRoute()
        openOptions()

        composeTestRule.onNode(isDialog()).performTouchInput { down(center.copy(y = 20f)); up() }

        assertNoSheet()
    }

    @Test
    fun route_draggingDown_closesTheSheet() {
        setRoute()
        openOptions()

        composeTestRule.onNode(isHeading() and hasText("Areia")).performTouchInput { swipeDown(endY = bottom + 500f) }

        assertNoSheet()
    }

    @Test
    fun route_dismissAction_closesTheSheet() {
        setRoute()
        openOptions()

        composeTestRule
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .performSemanticsAction(SemanticsActions.Dismiss)

        assertNoSheet()
    }

    @Test
    fun route_recreating_keepsTheSheetOpen() {
        setRoute()
        openOptions()

        restorationTester.emulateSavedInstanceStateRestore()

        sheet().assertIsDisplayed()
        composeTestRule.onNode(hasText("Areia") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun route_songDeletedWithTheSheetOpen_closesIt() {
        setRoute()
        openOptions()

        library.songs.value = SONGS.drop(1)

        assertNoSheet()
        song("Linha 4").assertIsDisplayed()
        song("Areia").assertDoesNotExist()
    }

    @Test
    fun route_libraryEmptiedWithTheSheetOpen_closesIt() {
        setRoute()
        openOptions()

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))
        library.songs.value = emptyList()

        assertNoSheet()
        composeTestRule.onNodeWithText("Nenhuma música encontrada").assertIsDisplayed()
    }

    @Test
    fun route_actions_closeTheSheetAndNavigate() {
        setRoute()

        ACTIONS.forEach { action ->
            openOptions()
            button(action).performClick()
            assertNoSheet()
        }

        assertEquals(
            listOf<Any>(
                "add" to SongId(5),
                SongCollection.ByAlbum(AlbumId(1)),
                SongCollection.ByArtist(ArtistId(1)),
            ),
            events,
        )
    }

    @Test
    fun route_playsTheClickedSongOrTheWholeLibraryShuffled() {
        setRoute()

        song("Linha 4").performClick()
        button("Aleatório").performClick()

        assertEquals(listOf(FakePlaybackController.PlayCall(songIds(5, 7), 1)), controller.playCalls)
        assertEquals(listOf(songIds(5, 7)), controller.playShuffledCalls)
    }

    @Test
    fun empty_offersToSearchAgain() {
        setScreen(SongsUiState.Empty(isSyncing = false))

        composeTestRule.onNode(hasText("Nenhuma música encontrada") and isHeading()).assertIsDisplayed()
        button("Procurar de novo").assertIsEnabled().assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf<Any>("sync"), events)
        composeTestRule
            .onNodeWithText("Coloque arquivos de áudio no dispositivo, por exemplo na pasta Música, e procure de novo.")
            .assertIsDisplayed()
    }

    @Test
    fun empty_clickingWhileSearching_doesNothing() {
        setScreen(SongsUiState.Empty(isSyncing = true))

        button("Procurando…").performTouchInput { click() }

        assertEquals(emptyList<Any>(), events)
    }

    @Test
    fun empty_whileSearching_saysSoAndAnnouncesIt() {
        setScreen(SongsUiState.Empty(isSyncing = false))
        composeTestRule.runOnUiThread { inputModeManager.requestInputMode(InputMode.Keyboard) }
        button("Procurar de novo").requestFocus().assertIsFocused()

        uiState = SongsUiState.Empty(isSyncing = true)

        button("Procurando…")
            .assertIsNotEnabled()
            .assertIsFocused()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun empty_withALargeFontInLandscape_scrollsToTheButton() {
        setScreen(SongsUiState.Empty(isSyncing = false), fontScale = 2f)

        composeTestRule.onNode(hasScrollAction()).assertExists()
        button("Procurar de novo").performScrollTo().assertIsFullyDisplayed()
    }

    private fun SemanticsNodeInteraction.assertIsFullyDisplayed() {
        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val bounds = getUnclippedBoundsInRoot()
        assertTrue("$bounds", bounds.top >= root.top && bounds.bottom <= root.bottom)
    }

    private fun loadedWithOptions(title: String = "Areia"): SongsUiState.Loaded {
        val song = song(5, title = title, artist = "Marina Lobo", album = "Manhãs")
        return SongsUiState.Loaded(listOf(song), optionsSong = song)
    }

    private fun hasState(description: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, description)

    private companion object {
        val SONGS = listOf(song(5, title = "Areia"), song(7, title = "Linha 4"))
        val ACTIONS = listOf("Adicionar à playlist", "Ir para o álbum", "Ir para o artista")
    }
}
