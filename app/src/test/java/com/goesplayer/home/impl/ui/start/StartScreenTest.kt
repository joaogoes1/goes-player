package com.goesplayer.home.impl.ui.start

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "pt-rBR-w360dp-h640dp-mdpi")
class StartScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<Any>()
    private var uiState: StartUiState by mutableStateOf(StartUiState.Loading)

    private fun setScreen(uiState: StartUiState, fontScale: Float = 1f) {
        this.uiState = uiState
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                AppTheme {
                    StartScreen(
                        uiState = this.uiState,
                        onContinueClick = { events += "continue" },
                        onShuffleAllClick = { events += "shuffle" },
                        onPlaylistClick = { events += it },
                        onSeeAllPlaylistsClick = { events += "playlists" },
                        onOpenLibraryClick = { events += "library" },
                    )
                }
            }
        }
    }

    private fun button(text: String) = composeTestRule.onNode(hasText(text) and hasClickAction())

    private fun buttonDescribed(description: String) =
        composeTestRule.onNode(hasContentDescription(description) and hasClickAction())

    private fun heading(text: String) = composeTestRule.onNode(hasText(text) and isHeading())

    private fun continueCard() =
        composeTestRule.onNode(hasContentDescription("Maré Alta, ", substring = true) and hasClickAction())

    @Test
    fun title_isAHeading() {
        setScreen(StartUiState.Loading)

        heading("Início").assertIsDisplayed()
    }

    @Test
    fun loading_showsNothingAtFirst_andTheIndicatorOnlyLater() {
        composeTestRule.mainClock.autoAdvance = false
        setScreen(StartUiState.Loading)
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onAllNodes(hasProgress()).assertCountEquals(0)
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(0)

        composeTestRule.mainClock.advanceTimeBy(1_800)
        composeTestRule.onAllNodes(hasProgress()).assertCountEquals(0)

        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.onNode(hasProgress()).assertExists()
    }

    @Test
    fun emptyLibrary_saysSo_andOpensTheLibrary() {
        setScreen(StartUiState.EmptyLibrary)

        heading("Nenhuma música encontrada").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Coloque arquivos de áudio no dispositivo e procure de novo na Biblioteca."
        ).assertIsDisplayed()
        button("Ir para a Biblioteca").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf<Any>("library"), events)
        composeTestRule.onAllNodesWithText("Tocar tudo no aleatório").assertCountEquals(0)
    }

    @Test
    fun withoutAQueue_hidesContinueListening_andStillShuffles() {
        setScreen(StartUiState.Loaded(continueListening = null, playlists = emptyList()))

        composeTestRule.onAllNodesWithText("Continuar ouvindo").assertCountEquals(0)
        button("Tocar tudo no aleatório").assertHeightIsAtLeast(56.dp).performClick()

        assertEquals(listOf<Any>("shuffle"), events)
    }

    @Test
    fun withoutPlaylists_hidesTheirSection() {
        setScreen(StartUiState.Loaded(continueListening = null, playlists = emptyList()))

        composeTestRule.onAllNodesWithText("Suas playlists").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Ver tudo").assertCountEquals(0)
    }

    @Test
    fun paused_saysWhereItStopped_andResumes() {
        setScreen(loaded(PAUSED))

        heading("Continuar ouvindo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Maré Alta", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Lia Ferraz · Horizonte Curto", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Parou em 1:24 de 3:42", useUnmergedTree = true).assertIsDisplayed()
        continueCard()
            .assert(hasContentDescription(PAUSED_DESCRIPTION))
            .assert(hasRole(Role.Button))
            .assert(hasClickLabel("Continuar"))
            .assertHeightIsAtLeast(96.dp)
            .performClick()

        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(5)
        assertEquals(listOf<Any>("continue"), events)
    }

    @Test
    fun playing_saysSo_andPauses() {
        setScreen(loaded(PAUSED.copy(status = ListeningStatus.Playing)))

        composeTestRule.onNodeWithText("Tocando agora", useUnmergedTree = true).assertIsDisplayed()
        continueCard()
            .assert(hasContentDescription("Maré Alta, Lia Ferraz, Horizonte Curto, Tocando agora"))
            .assert(hasClickLabel("Pausar"))
            .performClick()

        assertEquals(listOf<Any>("continue"), events)
    }

    @Test
    fun statusChanges_updateTheCardInPlace() {
        setScreen(loaded(PAUSED))

        uiState = loaded(PAUSED.copy(status = ListeningStatus.Playing))

        continueCard()
            .assert(hasContentDescription("Maré Alta, Lia Ferraz, Horizonte Curto, Tocando agora"))
            .assert(hasClickLabel("Pausar"))
        composeTestRule.onAllNodesWithText("Parou em 1:24 de 3:42", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun pausedWithoutDuration_saysOnlyWhereItStopped() {
        setScreen(loaded(PAUSED.copy(status = ListeningStatus.Paused(positionMs = 5_000, durationMs = 0))))

        composeTestRule.onNodeWithText("Parou em 0:05", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun withoutArtistNorAlbum_showsTheUnknownArtist() {
        setScreen(loaded(PAUSED.copy(artist = null, album = null)))

        composeTestRule.onNodeWithText("Artista desconhecido", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun playlists_haveAHeading_aSeeAll_andCardsWithTheirCount() {
        setScreen(loaded(null))

        heading("Suas playlists").assertIsDisplayed()
        buttonDescribed("Ver tudo, suas playlists").assertHeightIsAtLeast(48.dp).performClick()
        composeTestRule.onNode(hasContentDescription("Domingo, 12 músicas") and hasClickAction())
            .assert(hasRole(Role.Button))
            .assertWidthIsAtLeast(140.dp)
            .performClick()
        composeTestRule.onNode(hasContentDescription("Vazia, Nenhuma música") and hasClickAction()).assertExists()

        assertEquals(listOf("playlists", PlaylistId(1)), events)
    }

    @Test
    fun manyPlaylists_scrollSideways() {
        setScreen(loaded(null, playlists = List(10) { Playlist(PlaylistId(it + 1L), "Playlist ${it + 1}", 1) }))

        composeTestRule.onNode(scrolls(vertical = false))
            .performScrollToNode(hasContentDescription("Playlist 10, 1 música"))
        composeTestRule.onNode(hasContentDescription("Playlist 10, 1 música") and hasClickAction()).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun landscape_scrollsToTheLastSection() {
        setScreen(loaded(PAUSED))

        val list = composeTestRule.onNode(scrolls(vertical = true))
        list.performScrollToNode(hasContentDescription("Ver tudo, suas playlists"))
        buttonDescribed("Ver tudo, suas playlists").assertIsFullyDisplayed()
        repeat(3) { list.performTouchInput { swipeUp() } }
        composeTestRule.onNode(hasContentDescription("Domingo, 12 músicas") and hasClickAction())
            .assertIsFullyDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun largeFont_onANarrowScreen_scrollsAndCutsNothing() {
        setScreen(loaded(PAUSED), fontScale = 2f)

        listOf(
            continueCard(),
            button("Tocar tudo no aleatório"),
            buttonDescribed("Ver tudo, suas playlists"),
        ).forEach { it.performScrollTo().assertIsFullyDisplayed() }
        composeTestRule.textLayouts().forEach { assertFalse(it.text, it.isCut) }
    }

    @Test
    fun largeFont_putsTheSongTextsBelowTheCover() {
        setScreen(loaded(PAUSED), fontScale = 2f)

        assertTitleIsBelowTheCover(true)
    }

    @Test
    fun normalFont_putsTheSongTextsBesideTheCover() {
        setScreen(loaded(PAUSED))

        assertTitleIsBelowTheCover(false)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun narrowScreen_putsTheSongTextsBelowTheCover() {
        setScreen(loaded(PAUSED))

        assertTitleIsBelowTheCover(true)
    }

    private fun assertTitleIsBelowTheCover(expected: Boolean) {
        val title = composeTestRule.onNodeWithText("Maré Alta", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val card = continueCard().getUnclippedBoundsInRoot()
        assertEquals("$title $card", expected, title.top - card.top >= COVER_BOTTOM)
    }

    private fun SemanticsNodeInteraction.assertIsFullyDisplayed() {
        val bounds = getUnclippedBoundsInRoot()
        val root = composeTestRule.onNode(isRoot()).getUnclippedBoundsInRoot()
        assertTrue("$bounds", bounds.top >= 64.dp && bounds.bottom <= root.bottom && bounds.right <= root.right)
        assertTrue("$bounds", bounds.left >= root.left)
    }

    private fun hasClickLabel(label: String) = SemanticsMatcher("click label $label") {
        it.config.getOrNull(SemanticsActions.OnClick)?.label == label
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun hasProgress() = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

    private fun scrolls(vertical: Boolean) = SemanticsMatcher.keyIsDefined(
        if (vertical) SemanticsProperties.VerticalScrollAxisRange else SemanticsProperties.HorizontalScrollAxisRange
    )

    private fun loaded(
        continueListening: ContinueListening?,
        playlists: List<Playlist> = PLAYLISTS,
    ) = StartUiState.Loaded(continueListening = continueListening, playlists = playlists)

    private companion object {
        val PAUSED = ContinueListening(
            title = "Maré Alta",
            artist = "Lia Ferraz",
            album = "Horizonte Curto",
            artworkUri = null,
            status = ListeningStatus.Paused(positionMs = 84_000, durationMs = 222_000),
        )
        val COVER_BOTTOM = 84.dp
        const val PAUSED_DESCRIPTION =
            "Maré Alta, Lia Ferraz, Horizonte Curto, Parou em 1 minuto e 24 segundos de 3 minutos e 42 segundos"
        val PLAYLISTS = listOf(
            Playlist(PlaylistId(1), "Domingo", songCount = 12),
            Playlist(PlaylistId(2), "Vazia", songCount = 0),
        )
    }
}
