package com.goesplayer.library.impl.ui.collection

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import androidx.navigation.testing.invoke
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.library.toRoute
import com.goesplayer.playback.CurrentSong
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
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
class CollectionScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<Any>()
    private var uiState: CollectionUiState by mutableStateOf(CollectionUiState.Loading)
    private val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)

    private val library = FakeLibraryRepository()
    private val controller = FakePlaybackController()

    private fun setScreen(uiState: CollectionUiState, fontScale: Float = 1f) {
        this.uiState = uiState
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                    AppTheme {
                        CollectionScreen(
                            uiState = this.uiState,
                            onBack = { events += "back" },
                            onPlayClick = { events += "play" },
                            onShuffleClick = { events += "shuffle" },
                            onSongClick = { events += "song" to it },
                            onSongOptionsClick = { events += "options" to it },
                            onAddToPlaylistClick = { events += "add" to it },
                            onAlbumClick = { events += "album" to it },
                            onArtistClick = { events += "artist" to it },
                            onDismissOptions = { events += "dismiss" },
                        )
                    }
                }
            }
        }
    }

    private fun setRoute(collection: SongCollection) {
        library.songs.value = SONGS
        val viewModel = CollectionViewModel(SavedStateHandle(route = collection.toRoute()), library, controller)
        composeTestRule.setContent {
            AppTheme {
                CollectionRoute(
                    onBack = { events += "back" },
                    onOpenCollection = { events += it },
                    onOpenAddToPlaylist = { events += "add" to it },
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun loaded(header: CollectionHeader = ALBUM) =
        CollectionUiState.Loaded(header = header, totalDurationMs = 419_000, songs = SONGS)

    private fun song(title: String) = composeTestRule.onNode(
        hasClickAction() and hasContentDescription("$title, ", substring = true)
    )

    private fun options(title: String) = composeTestRule.onNodeWithContentDescription("Mais opções para $title")

    private fun button(text: String) = composeTestRule.onNode(
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and hasText(text)
    )

    private fun title(text: String) = composeTestRule.onNode(isHeading() and hasText(text))

    private fun count(text: String) = composeTestRule.onNodeWithText(text)

    private fun sheet() = composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle))

    private fun assertNoSheet() {
        composeTestRule.waitForIdle()
        sheet().assertDoesNotExist()
        composeTestRule.onNode(isDialog()).assertDoesNotExist()
    }

    private fun root() = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()

    @Test
    fun album_showsTheTitleTheArtistAndTheCount() {
        setScreen(loaded())

        composeTestRule.onNodeWithText("Álbum").assertIsDisplayed()
        title("Horizonte Curto").assertIsDisplayed()
        button("Lia Ferraz").assertIsDisplayed()
        count("2 músicas · 7 min").assertIsDisplayed().assertContentDescriptionEquals("2 músicas, 7 minutos")
        composeTestRule.onAllNodes(isHeading()).assertCountEquals(1)
    }

    @Test
    fun otherCollections_showTheirKindAndNameWithoutAnArtist() {
        setScreen(loaded())

        listOf(
            CollectionHeader.Artist("Lia Ferraz") to ("Artista" to "Lia Ferraz"),
            CollectionHeader.Artist(null) to ("Artista" to "Artista desconhecido"),
            CollectionHeader.Genre("Samba") to ("Gênero" to "Samba"),
            CollectionHeader.Genre(null) to ("Gênero" to "Gênero desconhecido"),
            CollectionHeader.Folder("Music/Teste") to ("Pasta" to "Music/Teste"),
        ).forEach { (header, texts) ->
            uiState = loaded(header)

            composeTestRule.onNodeWithText(texts.first).assertIsDisplayed()
            title(texts.second).assertIsDisplayed()
            count("2 músicas · 7 min").assertIsDisplayed()
            button("Lia Ferraz").assertDoesNotExist()
        }
    }

    @Test
    fun unknownAlbum_isNamedAndItsUnknownArtistIsNotAButton() {
        setScreen(loaded(CollectionHeader.Album(title = null, artist = null, artworkUri = ARTWORK)))

        title("Álbum desconhecido").assertIsDisplayed()
        composeTestRule.onNodeWithText("Artista desconhecido").assertIsDisplayed()
        button("Artista desconhecido").assertDoesNotExist()
    }

    @Test
    fun albumArtist_opensTheArtist() {
        setScreen(loaded(ALBUM.copy(artist = AlbumArtist(ArtistId(8), "U2"))))

        val artist = button("U2").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        assertEquals(
            "Ir para o artista",
            artist.fetchSemanticsNode().config[SemanticsActions.OnClick].label,
        )
        artist.performClick()

        assertEquals(listOf<Any>("artist" to ArtistId(8)), events)
    }

    @Test
    fun oneSongWithoutDuration_showsOnlyTheCount() {
        setScreen(loaded().copy(songs = SONGS.take(1), totalDurationMs = 0))

        count("1 música").assertIsDisplayed().assertContentDescriptionEquals("1 música")
    }

    @Test
    fun durations_areShortAndReadInFull() {
        setScreen(loaded())

        listOf(
            5_000L to ("5 s" to "5 segundos"),
            60_000L to ("1 min" to "1 minuto"),
            3_600_000L to ("1 h" to "1 hora"),
            5_000_000L to ("1 h 23 min" to "1 hora e 23 minutos"),
        ).forEach { (durationMs, texts) ->
            uiState = loaded().copy(totalDurationMs = durationMs)

            count("2 músicas · ${texts.first}").assertContentDescriptionEquals("2 músicas, ${texts.second}")
        }
    }

    @Test
    fun clicks_reachTheRightAction() {
        setScreen(loaded())

        composeTestRule.onNodeWithContentDescription("Voltar")
            .assertTouchHeightIsEqualTo(48.dp)
            .assertTouchWidthIsEqualTo(48.dp)
            .performClick()
        button("Tocar").assertHeightIsAtLeast(48.dp).performClick()
        button("Aleatório").assertHeightIsAtLeast(48.dp).performClick()
        song("Maré Alta").performClick()
        options("Maré Alta").performClick()
        song("Maré Alta").performTouchInput { longClick() }

        assertEquals(
            listOf("back", "play", "shuffle", "song" to SongId(5), "options" to SongId(5), "options" to SongId(5)),
            events,
        )
    }

    @Test
    fun onlyTheCurrentSong_isMarked() {
        setScreen(loaded().copy(currentSong = CurrentSong(SongId(7), isPlaying = true)))
        composeTestRule.onNode(hasScrollAction()).performScrollToIndex(SONGS.size)

        song("Vento Sul").assert(hasState("Tocando agora"))
        song("Maré Alta").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        uiState = loaded().copy(currentSong = CurrentSong(SongId(5), isPlaying = false))

        song("Maré Alta").assert(hasState("Música atual"))
        song("Vento Sul").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun header_scrollsWithTheSongsAndTheBackButtonStays() {
        setScreen(loaded().copy(songs = List(40) { song(it + 1L) }))

        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Song 40, ", true))

        song("Song 40").assertIsDisplayed()
        title("Horizonte Curto").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Voltar").assertIsDisplayed()
    }

    @Test
    fun songs_keepTheCover() {
        setScreen(loaded())

        val row = song("Maré Alta").getUnclippedBoundsInRoot()
        val texts = composeTestRule
            .onNode(hasContentDescription("Maré Alta, ", substring = true) and !hasClickAction(), true)
            .getUnclippedBoundsInRoot()
        assertEquals(80.dp, texts.left - row.left)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun landscape_withALargeFont_scrollsToTheLastSong() {
        setScreen(loaded(), fontScale = 2f)

        listOf(title("Horizonte Curto"), button("Lia Ferraz"), button("Tocar"), button("Aleatório")).forEach {
            it.performScrollTo().assertIsFullyDisplayed()
        }
        composeTestRule.onNode(hasScrollAction()).performScrollToIndex(SONGS.size)
        options("Vento Sul").assertIsFullyDisplayed()
        title("Horizonte Curto").assertIsNotDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun lowWindow_showsTheTitleBelowASmallerCover() {
        setScreen(loaded())

        title("Horizonte Curto").assertIsFullyDisplayed()
        assertTrue(title("Horizonte Curto").getUnclippedBoundsInRoot().bottom < 200.dp)
        assertEquals(480.dp, button("Aleatório").getUnclippedBoundsInRoot().right - button("Tocar").left())

        uiState = loaded(CollectionHeader.Artist("Lia Ferraz"))
        assertTrue(title("Lia Ferraz").getUnclippedBoundsInRoot().bottom < 200.dp)
    }

    @Test
    fun portrait_showsTheBigCover() {
        setScreen(loaded())

        assertEquals(296f, title("Horizonte Curto").getUnclippedBoundsInRoot().top.value, 1f)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun largeFont_showsEveryTextWhole() {
        setScreen(loaded(), fontScale = 2f)

        listOf(
            CollectionHeader.Album(title = null, artist = AlbumArtist(ArtistId(1), LONG), artworkUri = ARTWORK),
            CollectionHeader.Artist(null),
            CollectionHeader.Genre(null),
            CollectionHeader.Folder(LONG),
        ).forEach { header ->
            uiState = loaded(header).copy(songs = List(1_234) { song(it + 1L) }, totalDurationMs = 5_000_000)
            composeTestRule.waitForIdle()

            val headerTexts = composeTestRule.textLayouts().filterNot { it.text.startsWith("Song ") }
            assertTrue(headerTexts.map { it.text }.contains("1234 músicas · 1 h 23 min"))
            headerTexts.forEach {
                assertFalse(it.text, it.isCut)
                assertEquals(it.text, it.text.split(' ').size, it.wordsWhole())
            }
        }
    }

    @Test
    fun longTitle_isShownWhole() {
        setScreen(loaded(ALBUM.copy(title = LONG)))

        val layout = composeTestRule.textLayouts().single { it.text == LONG }
        assertTrue(layout.lineCount > 1)
        assertFalse(layout.isCut)
    }

    @Test
    fun loading_offersOnlyToGoBack() {
        setScreen(CollectionUiState.Loading)

        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(1)
        composeTestRule.onNodeWithContentDescription("Voltar").performClick()

        assertEquals(listOf<Any>("back"), events)
    }

    @Test
    fun gone_goesBackOnce() {
        setScreen(loaded())
        assertEquals(emptyList<Any>(), events)

        uiState = CollectionUiState.Gone
        composeTestRule.waitForIdle()

        assertEquals(listOf<Any>("back"), events)
    }

    @Test
    fun gone_behindADialog_goesBackOnlyWhenItCloses() {
        lifecycleOwner.currentState = Lifecycle.State.STARTED
        setScreen(CollectionUiState.Gone)
        composeTestRule.waitForIdle()
        assertEquals(emptyList<Any>(), events)

        composeTestRule.runOnUiThread { lifecycleOwner.currentState = Lifecycle.State.RESUMED }
        composeTestRule.waitForIdle()

        assertEquals(listOf<Any>("back"), events)
    }

    @Test
    fun sheet_offersOnlyWhatTheCollectionAllows() {
        setScreen(loadedWithOptions(canOpenAlbum = false, canOpenArtist = true))
        assertActions("Adicionar à playlist", "Ir para o artista")

        uiState = loadedWithOptions(canOpenAlbum = true, canOpenArtist = false)
        assertActions("Adicionar à playlist", "Ir para o álbum")

        uiState = loadedWithOptions(canOpenAlbum = false, canOpenArtist = false)
        assertActions("Adicionar à playlist")
    }

    @Test
    fun sheet_actionsPassTheIds() {
        setScreen(loadedWithOptions(canOpenAlbum = true, canOpenArtist = true))

        ACTIONS.forEach { button(it).performClick() }

        assertEquals(
            listOf<Any>("add" to SongId(5), "album" to AlbumId(1), "artist" to ArtistId(1)),
            events,
        )
    }

    @Test
    fun route_buttonsPlayTheCollection() {
        setRoute(SongCollection.ByAlbum(AlbumId(1)))

        button("Tocar").performClick()
        button("Aleatório").performClick()
        song("Maré Alta").performClick()

        assertEquals(listOf(PlayCall(songIds(5, 7), 0), PlayCall(songIds(5, 7), 0)), controller.playCalls)
        assertEquals(listOf(songIds(5, 7)), controller.playShuffledCalls)
    }

    @Test
    fun route_albumArtist_opensTheArtist() {
        setRoute(SongCollection.ByAlbum(AlbumId(1)))

        button("Artist").performClick()

        assertEquals(listOf<Any>(SongCollection.ByArtist(ArtistId(1))), events)
    }

    @Test
    fun route_actions_closeTheSheetAndNavigate() {
        setRoute(SongCollection.ByGenre("Rock"))

        ACTIONS.forEach { action ->
            options("Maré Alta").performClick()
            sheet().assertIsDisplayed()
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
    fun route_clickingOutsideTheSheet_closesIt() {
        setRoute(SongCollection.ByAlbum(AlbumId(1)))
        options("Maré Alta").performClick()

        composeTestRule.onNode(isDialog()).performTouchInput { down(center.copy(y = 20f)); up() }

        assertNoSheet()
    }

    @Test
    fun route_collectionEmptiedWithTheSheetOpen_closesItAndGoesBack() {
        setRoute(SongCollection.ByAlbum(AlbumId(1)))
        options("Maré Alta").performClick()
        sheet().assertIsDisplayed()

        library.songs.value = emptyList()

        assertNoSheet()
        assertEquals(listOf<Any>("back"), events)
    }

    private fun assertActions(vararg expected: String) {
        composeTestRule.waitForIdle()
        assertEquals(expected.toList(), ACTIONS.filter { composeTestRule.onAllNodes(hasText(it)).isNotEmpty() })
    }

    private fun SemanticsNodeInteractionCollection.isNotEmpty() =
        fetchSemanticsNodes().isNotEmpty()

    private fun TextLayoutResult.wordsWhole(): Int {
        var words = 0
        text.split(' ').fold(0) { start, word ->
            if (getLineForOffset(start) == getLineForOffset(start + word.length - 1)) words++
            start + word.length + 1
        }
        return words
    }

    private fun SemanticsNodeInteraction.left() = getUnclippedBoundsInRoot().left

    private fun SemanticsNodeInteraction.assertIsFullyDisplayed() {
        val bounds = getUnclippedBoundsInRoot()
        val root = root()
        assertTrue("$bounds", bounds.top >= 64.dp && bounds.bottom <= root.bottom && bounds.right <= root.right)
        assertTrue("$bounds", bounds.width > 0.dp && bounds.height > 0.dp)
    }

    private fun loadedWithOptions(canOpenAlbum: Boolean, canOpenArtist: Boolean) =
        loaded().copy(options = CollectionSongOptions(SONGS.first(), canOpenAlbum, canOpenArtist))

    private fun hasState(description: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, description)

    private companion object {
        const val ARTWORK = "content://media/external/audio/media/5"
        val LONG = "Long name ".repeat(10).trim()
        val ALBUM = CollectionHeader.Album("Horizonte Curto", AlbumArtist(ArtistId(8), "Lia Ferraz"), ARTWORK)
        val SONGS = listOf(
            song(5, title = "Maré Alta", durationMs = 222_000),
            song(7, title = "Vento Sul", durationMs = 197_000),
        )
        val ACTIONS = listOf("Adicionar à playlist", "Ir para o álbum", "Ir para o artista")
    }
}
