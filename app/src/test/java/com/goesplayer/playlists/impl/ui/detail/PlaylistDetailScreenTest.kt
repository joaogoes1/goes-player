package com.goesplayer.playlists.impl.ui.detail

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import com.goesplayer.core.designsystem.AppColorScheme
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.playback.CurrentSong
import com.goesplayer.playlists.PlaylistEntry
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
class PlaylistDetailScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<Any>()
    private var uiState: PlaylistDetailUiState by mutableStateOf(PlaylistDetailUiState.Loading)
    private val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)

    private fun setScreen(uiState: PlaylistDetailUiState, fontScale: Float = 1f) {
        this.uiState = uiState
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                    AppTheme { TestScreen() }
                }
            }
        }
    }

    @Composable
    private fun TestScreen() {
        PlaylistDetailScreen(
            uiState = uiState,
            onBack = { events += "back" },
            onGone = { events += "gone" to it },
            onPlayClick = { events += "play" },
            onShuffleClick = { events += "shuffle" },
            onEntryClick = { events += "entry" to it },
            onEntryOptionsClick = { events += "options" to it },
            onAddToPlaylistClick = { events += "add" to it },
            onAlbumClick = { events += "album" to it },
            onArtistClick = { events += "artist" to it },
            onRemoveClick = { events += "remove" to it },
            onConfirmRemove = { events += "confirmRemove" },
            onDeleteClick = { events += "delete" },
            onConfirmDelete = { events += "confirmDelete" },
            onDismissOptions = { events += "dismissOptions" },
            onDismiss = { events += "dismiss" },
        )
    }

    private fun songs(title: String) = composeTestRule.onAllNodes(
        hasClickAction() and hasContentDescription("$title, ", substring = true)
    )

    private fun song(title: String) = songs(title).onFirst()

    private fun options(title: String) =
        composeTestRule.onAllNodes(hasContentDescription("Mais opções para $title")).onFirst()

    private fun playlistOptions() = composeTestRule.onNodeWithContentDescription("Mais opções da playlist")

    private fun button(text: String) = composeTestRule.onNode(
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and hasText(text)
    )

    private fun clickable(text: String) = composeTestRule.onNode(hasClickAction() and hasText(text))

    private fun title(text: String) = composeTestRule.onNode(isHeading() and hasText(text))

    private fun count(text: String) = composeTestRule.onNodeWithText(text)

    private fun list() = composeTestRule.onNode(hasScrollAction())

    private fun root() = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()

    @Test
    fun header_showsTheNameAndTheTotals() {
        setScreen(LOADED)

        composeTestRule.onNodeWithText("Playlist").assertIsDisplayed()
        title("Domingo").assertIsDisplayed()
        count("3 músicas · 10 min").assertIsDisplayed().assertContentDescriptionEquals("3 músicas, 10 minutos")
        composeTestRule.onAllNodes(isHeading()).assertCountEquals(1)
    }

    @Test
    fun oneSongWithoutDuration_showsOnlyTheCount() {
        setScreen(LOADED.copy(entries = LOADED.entries.take(1), totalDurationMs = 0))

        count("1 música").assertIsDisplayed().assertContentDescriptionEquals("1 música")
    }

    @Test
    fun covers_areNotReadAloud() {
        setScreen(LOADED)

        listOf(emptyList(), COVERS.take(1), COVERS).forEach { covers ->
            uiState = LOADED.copy(coverUris = covers)
            composeTestRule.waitForIdle()

            val described = composeTestRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), true)
                .fetchSemanticsNodes()
            assertTrue(described.none { it.boundsInRoot.height >= 60f && it.boundsInRoot.width <= 120f })
        }
    }

    @Test
    fun clicks_reachTheRightAction() {
        setScreen(LOADED)

        composeTestRule.onNodeWithContentDescription("Voltar").assertIs48Dp().performClick()
        playlistOptions().assertIs48Dp()
        button("Tocar").assertHeightIsAtLeast(48.dp).performClick()
        button("Aleatório").assertHeightIsAtLeast(48.dp).performClick()
        song("Fim de Tarde").performClick()
        options("Fim de Tarde").assertIs48Dp().performClick()
        song("Fim de Tarde").performTouchInput { longClick() }

        assertEquals(
            listOf("back", "play", "shuffle", "entry" to 4, "options" to 4, "options" to 4),
            events,
        )
    }

    @Test
    fun songs_haveLabelsForTheirActions() {
        setScreen(LOADED)

        val config = song("Fim de Tarde").fetchSemanticsNode().config
        assertEquals("Tocar", config[SemanticsActions.OnClick].label)
        assertEquals("Mais opções", config[SemanticsActions.OnLongClick].label)
    }

    @Test
    fun aRepeatedSong_hasOneRowPerEntry_eachWithItsOwnPosition() {
        setScreen(LOADED)
        list().performScrollToIndex(3)

        songs("Areia").assertCountEquals(2)
        songs("Areia")[0].performClick()
        songs("Areia")[1].performClick()

        assertEquals(listOf<Any>("entry" to 0, "entry" to 7), events)
    }

    @Test
    fun aRepeatedCurrentSong_isMarkedInEveryEntry() {
        setScreen(LOADED.copy(currentSong = CurrentSong(SongId(5), isPlaying = true)))
        list().performScrollToIndex(3)

        repeat(2) { songs("Areia")[it].assert(hasState("Tocando agora")) }
        song("Fim de Tarde").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        uiState = LOADED.copy(currentSong = CurrentSong(SongId(7), isPlaying = false))

        song("Fim de Tarde").assert(hasState("Música atual"))
        songs("Areia")[0].assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun header_goesFromTheNameToTheSongs() {
        setScreen(LOADED)

        val tops = listOf(
            title("Domingo"),
            count("3 músicas · 10 min"),
            button("Tocar"),
            song("Areia"),
            song("Fim de Tarde"),
        ).map { it.getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
    }

    @Test
    fun portrait_putsTheNameBesideTheCover() {
        setScreen(LOADED)

        assertEquals(152.dp, title("Domingo").getUnclippedBoundsInRoot().left)
        assertTrue(title("Domingo").getUnclippedBoundsInRoot().top < 184.dp)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun narrowScreen_putsTheNameBelowTheCover() {
        setScreen(LOADED)

        assertEquals(16.dp, title("Domingo").getUnclippedBoundsInRoot().left)
        assertEquals(208f, title("Domingo").getUnclippedBoundsInRoot().top.value, 1f)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun lowWindow_usesASmallerCoverAndKeepsTheButtonsReasonable() {
        setScreen(LOADED)

        assertEquals(104.dp, title("Domingo").getUnclippedBoundsInRoot().left)
        assertEquals(480.dp, button("Aleatório").right() - button("Tocar").left())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun landscape_withALargeFont_scrollsToTheLastSong() {
        setScreen(LOADED.copy(entries = LOADED.entries.take(2)), fontScale = 2f)

        listOf(title("Domingo"), button("Tocar"), button("Aleatório")).forEach {
            it.performScrollTo().assertIsFullyDisplayed()
        }
        list().performScrollToIndex(2)
        options("Fim de Tarde").assertIsFullyDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun largeFont_cutsNoTextOfTheHeader() {
        setScreen(LOADED, fontScale = 2f)

        listOf(LOADED.copy(name = LONG_NAME), EMPTY.copy(name = LONG_NAME)).forEach {
            uiState = it
            composeTestRule.waitForIdle()

            val texts = composeTestRule.textLayouts().filterNot { layout -> layout.text.startsWithASong() }
            assertTrue(texts.any { layout -> layout.text == LONG_NAME })
            texts.forEach { layout -> assertFalse(layout.text, layout.isCut) }
        }
    }

    @Test
    fun longName_isShownWhole() {
        setScreen(LOADED.copy(name = LONG_NAME))

        val layout = composeTestRule.textLayouts().single { it.text == LONG_NAME }
        assertTrue(layout.lineCount > 1)
        assertFalse(layout.isCut)
    }

    @Test
    fun header_scrollsWithTheSongsAndTheTopBarStays() {
        setScreen(LOADED.copy(entries = List(40) { PlaylistEntry(it, song(it + 1L)) }))

        list().performScrollToNode(hasContentDescription("Song 40, ", substring = true))

        title("Domingo").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Voltar").assertIsDisplayed()
        playlistOptions().assertIsDisplayed()
    }

    @Test
    fun empty_saysSo_withoutPlayButtons() {
        setScreen(EMPTY)

        title("Domingo").assertIsDisplayed()
        count("Nenhuma música").assertIsDisplayed()
        composeTestRule.onNodeWithText("Você não tem músicas adicionadas a esta playlist").assertIsDisplayed()
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(2)
        playlistOptions().assertIsDisplayed()
    }

    @Test
    fun loading_offersOnlyToGoBack() {
        setScreen(PlaylistDetailUiState.Loading)

        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(1)
        composeTestRule.onNodeWithContentDescription("Voltar").performClick()

        assertEquals(listOf<Any>("back"), events)
    }

    @Test
    fun gone_leavesOnce_tellingWhetherItWasDeletedHere() {
        setScreen(LOADED)

        uiState = PlaylistDetailUiState.Gone(deletedHere = true)
        composeTestRule.waitForIdle()

        assertEquals(listOf<Any>("gone" to true), events)
    }

    @Test
    fun gone_behindADialog_leavesOnlyWhenItCloses() {
        lifecycleOwner.currentState = Lifecycle.State.STARTED
        setScreen(PlaylistDetailUiState.Gone(deletedHere = false))
        composeTestRule.waitForIdle()
        assertEquals(emptyList<Any>(), events)

        composeTestRule.runOnUiThread { lifecycleOwner.currentState = Lifecycle.State.RESUMED }
        composeTestRule.waitForIdle()

        assertEquals(listOf<Any>("gone" to false), events)
    }

    @Test
    fun menu_deletesThePlaylist_andCloses() {
        setScreen(LOADED)
        clickable("Excluir playlist").assertDoesNotExist()

        playlistOptions().performClick()
        clickable("Excluir playlist").assertHeightIsAtLeast(48.dp).performClick()

        clickable("Excluir playlist").assertDoesNotExist()
        assertEquals(listOf<Any>("delete"), events)
    }

    @Test
    fun confirmingDelete_asksWithTheName() {
        setScreen(LOADED.copy(confirmingDelete = true))

        title("Excluir “Domingo”?").assertIsDisplayed()
        button("Excluir playlist").performClick()
        button("Cancelar").performClick()

        assertEquals(listOf<Any>("confirmDelete", "dismiss"), events)
    }

    @Test
    fun sheet_actionsPassTheIdsAndThePosition() {
        setScreen(withOptions(canOpenAlbum = true, canOpenArtist = true))

        ACTIONS.forEach { button(it).performScrollTo().assertHeightIsAtLeast(48.dp).performClick() }

        assertEquals(
            listOf<Any>("add" to SongId(5), "album" to AlbumId(1), "artist" to ArtistId(1), "remove" to 7),
            events,
        )
    }

    @Test
    fun sheet_clickingOutside_dismissesOnlyTheOptions() {
        setScreen(withOptions(canOpenAlbum = true, canOpenArtist = true))

        composeTestRule.onNode(isDialog()).performTouchInput { down(center.copy(y = 20f)); up() }
        composeTestRule.waitForIdle()

        assertEquals(listOf<Any>("dismissOptions"), events)
    }

    @Test
    fun sheet_offersOnlyWhatTheSongAllows() {
        setScreen(withOptions(canOpenAlbum = false, canOpenArtist = true))
        assertEquals(ACTIONS - "Ir para o álbum", shownActions())

        uiState = withOptions(canOpenAlbum = true, canOpenArtist = false)
        assertEquals(ACTIONS - "Ir para o artista", shownActions())
    }

    @Test
    fun sheet_onlyRemoving_hasTheDangerColor() {
        setScreen(withOptions(canOpenAlbum = true, canOpenArtist = true))

        assertEquals(listOf("Remover da playlist"), ACTIONS.filter { button(it).has(AppColorScheme.error) })
    }

    @Test
    fun removeDialog_explainsWhatHappens_inTheDangerColor() {
        setScreen(LOADED.copy(entryToRemove = LOADED.entries.last()))

        title("Remover “Areia”?").assertIsDisplayed()
        composeTestRule
            .onNodeWithText(
                "Este item sairá da playlist “Domingo”. A música continua no dispositivo e na sua biblioteca."
            )
            .assertIsDisplayed()
        assertTrue(button("Remover da playlist").has(AppColorScheme.error))
        assertFalse(button("Cancelar").has(AppColorScheme.error))
        button("Remover da playlist").assertHeightIsAtLeast(48.dp).performClick()
        button("Cancelar").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf<Any>("confirmRemove", "dismiss"), events)
    }

    @Test
    fun removeDialog_withFormatCharacters_showsThemAsTheyAre() {
        val song = song(5, title = "100% \$s")
        setScreen(LOADED.copy(name = "%1\$s", entryToRemove = PlaylistEntry(0, song)))

        title("Remover “100% \$s”?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Este item sairá da playlist “%1\$s”.", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi", fontScale = 2f)
    fun removeDialog_withALargeFont_cutsNoText_andReachesTheButtons() {
        val song = song(5, title = LONG_NAME)
        setScreen(EMPTY.copy(name = LONG_NAME, entryToRemove = PlaylistEntry(0, song)), fontScale = 2f)

        composeTestRule.textLayouts().forEach { assertFalse(it.text, it.isCut) }
        button("Cancelar").performScrollTo().assertIsDisplayed()
        button("Remover da playlist").performScrollTo().assertIsDisplayed()
    }

    private fun shownActions(): List<String> {
        composeTestRule.waitForIdle()
        return ACTIONS.filter { composeTestRule.onAllNodes(hasText(it)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun String.startsWithASong() = LOADED.entries.any { startsWith(it.song.title) } || startsWith("Artist")

    private fun SemanticsNodeInteraction.has(color: Color): Boolean {
        val pixels = captureToImage().toPixelMap()
        return (0 until pixels.width).any { x -> (0 until pixels.height).any { y -> pixels[x, y] == color } }
    }

    private fun SemanticsNodeInteraction.assertIs48Dp() =
        assertTouchHeightIsEqualTo(48.dp).assertTouchWidthIsEqualTo(48.dp)

    private fun SemanticsNodeInteraction.left() = getUnclippedBoundsInRoot().left

    private fun SemanticsNodeInteraction.right() = getUnclippedBoundsInRoot().right

    private fun SemanticsNodeInteraction.assertIsFullyDisplayed() {
        val bounds = getUnclippedBoundsInRoot()
        val root = root()
        assertTrue("$bounds", bounds.top >= 64.dp && bounds.bottom <= root.bottom && bounds.right <= root.right)
        assertTrue("$bounds", bounds.width > 0.dp && bounds.height > 0.dp)
    }

    private fun withOptions(canOpenAlbum: Boolean, canOpenArtist: Boolean) =
        LOADED.copy(options = PlaylistEntryOptions(LOADED.entries.last(), canOpenAlbum, canOpenArtist))

    private fun hasState(description: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, description)

    private companion object {
        const val LONG_NAME = "Nome de playlist com quarenta caracteres"
        val COVERS = List(4) { "content://media/external/audio/media/$it" }
        val LOADED = PlaylistDetailUiState.Loaded(
            name = "Domingo",
            coverUris = COVERS,
            totalDurationMs = 600_000,
            entries = listOf(
                PlaylistEntry(0, song(5, title = "Areia", durationMs = 210_000)),
                PlaylistEntry(4, song(7, title = "Fim de Tarde", durationMs = 180_000)),
                PlaylistEntry(7, song(5, title = "Areia", durationMs = 210_000)),
            ),
        )
        val EMPTY = LOADED.copy(coverUris = emptyList(), totalDurationMs = 0, entries = emptyList())
        val ACTIONS = listOf("Adicionar à playlist", "Ir para o álbum", "Ir para o artista", "Remover da playlist")
    }
}
