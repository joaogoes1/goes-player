package com.goesplayer.playback.impl.ui.miniplayer

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import com.goesplayer.playback.impl.R
import com.goesplayer.core.designsystem.AppColorScheme
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import com.goesplayer.library.SongId
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlaybackError
import com.goesplayer.playback.PlayerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-mdpi")
class MiniPlayerTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()
    private var uiState: MiniPlayerUiState by mutableStateOf(SHOWING)
    private var progress by mutableFloatStateOf(0f)
    private var progressReads = 0

    @Composable
    private fun TestMiniPlayer() {
        AppTheme {
            MiniPlayer(
                uiState = uiState,
                progress = { progress.also { progressReads++ } },
                onClick = { clicks += "open" },
                onPlayPauseClick = { clicks += "playPause" },
                onNextClick = { clicks += "next" },
            )
        }
    }

    private fun setMiniPlayer(uiState: MiniPlayerUiState = SHOWING) {
        this.uiState = uiState
        composeTestRule.setContent { TestMiniPlayer() }
    }

    private fun text(id: Int, vararg args: Any) = composeTestRule.activity.getString(id, *args)

    private fun currentSong(title: String, artist: String) = composeTestRule.onNodeWithContentDescription(
        text(R.string.mini_player_current_song_content_description, title, artist)
    )

    private fun button(descriptionId: Int) = composeTestRule.onNodeWithContentDescription(text(descriptionId))

    private fun card() = composeTestRule.onNodeWithTag("mini_player")

    private fun root(): DpRect = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()

    private fun pixels(): PixelMap = card().captureToImage().toPixelMap()

    private fun PixelMap.progressBar(fraction: Float): Color {
        val bar = BAR_MARGIN until width - BAR_MARGIN
        return this[bar.first + (bar.count() * fraction).toInt(), height - 2]
    }

    @Test
    fun hidden_showsNothing() {
        setMiniPlayer(MiniPlayerUiState.Hidden)

        card().assertDoesNotExist()
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun songCleared_removesTheCard() {
        setMiniPlayer()

        uiState = MiniPlayerUiState.Hidden

        card().assertDoesNotExist()
    }

    @Test
    fun song_isASingleButtonThatOpensThePlayer() {
        setMiniPlayer()

        currentSong("Test music", "Pitty")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasClickLabel(text(R.string.mini_player_open_action)))
            .performClick()

        assertEquals(listOf("open"), clicks)
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(3)
    }

    @Test
    fun song_isDescribedOnlyOnce() {
        setMiniPlayer()

        composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).assertCountEquals(0)
        composeTestRule.onAllNodes(hasContentDescription("Test music", substring = true)).assertCountEquals(1)
    }

    @Test
    fun paused_describesTheSongWithoutSayingItIsPlaying() {
        setMiniPlayer(SHOWING.copy(isPlaying = false))

        composeTestRule.onNodeWithContentDescription("Música atual: Test music, Pitty").assertExists()
        composeTestRule.onAllNodes(hasContentDescription("Tocando", substring = true)).assertCountEquals(0)
    }

    @Test
    fun withoutAnArtist_saysItIsUnknown() {
        setMiniPlayer(SHOWING.copy(artist = null))

        currentSong("Test music", text(R.string.unknown_artist)).assertExists()
    }

    @Test
    fun buttons_reachTheirActions() {
        setMiniPlayer()

        button(R.string.pause_button_content_description).performClick()
        button(R.string.skip_next_button_content_description).performClick()

        assertEquals(listOf("playPause", "next"), clicks)
        button(R.string.skip_previous_button_content_description).assertDoesNotExist()
    }

    @Test
    fun playButton_followsThePlayback() {
        setMiniPlayer(SHOWING.copy(isPlaying = false))
        button(R.string.play_button_content_description).assertExists()
        button(R.string.pause_button_content_description).assertDoesNotExist()

        uiState = SHOWING.copy(isPlaying = true)

        button(R.string.pause_button_content_description).assertExists()
        button(R.string.play_button_content_description).assertDoesNotExist()
    }

    @Test
    fun touchTargets_haveAtLeast48Dp() {
        setMiniPlayer()

        listOf(R.string.pause_button_content_description, R.string.skip_next_button_content_description).forEach {
            button(it).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        currentSong("Test music", "Pitty").assertHeightIsAtLeast(64.dp)
    }

    @Test
    fun playbackError_isAnnouncedPolitely_besideTheSong() {
        setMiniPlayer(SHOWING.copy(isPlaying = false, error = PlaybackError.FileUnavailable))

        composeTestRule.onNode(hasText("Erro: arquivo não encontrado"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        currentSong("Test music", "Pitty").assert(hasClickLabel(text(R.string.mini_player_open_action)))
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(3)
        button(R.string.play_button_content_description).assertExists()
    }

    @Test
    fun playbackError_explainsEachKind() {
        setMiniPlayer()
        val messages = mapOf(
            PlaybackError.FileUnavailable to "Erro: arquivo não encontrado",
            PlaybackError.UnsupportedFormat to "Erro: arquivo ilegível",
            PlaybackError.Other to "Erro ao tocar a música",
        )

        messages.forEach { (error, message) ->
            uiState = SHOWING.copy(error = error)
            composeTestRule.onNode(hasText(message)).assertExists()
        }
    }

    @Test
    fun playbackError_appearsAndGoesAway_insideTheSameLiveRegion() {
        setMiniPlayer()
        val liveRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        val region = composeTestRule.onNode(liveRegion).fetchSemanticsNode()
        assertTrue(region.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())

        uiState = SHOWING.copy(error = PlaybackError.Other)
        val withError = composeTestRule.onNode(liveRegion)
            .assert(hasText("Erro ao tocar a música"))
            .fetchSemanticsNode()
        assertEquals(region.id, withError.id)

        uiState = SHOWING
        val after = composeTestRule.onNode(liveRegion).fetchSemanticsNode()
        assertEquals(region.id, after.id)
        assertTrue(after.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())
    }

    @Test
    fun playbackError_showsTheErrorColor_belowTheSong() {
        setMiniPlayer()
        assertTrue(pixels().countNear(AppColorScheme.error) == 0)
        card().assertHeightIsEqualTo(64.dp)

        uiState = SHOWING.copy(error = PlaybackError.UnsupportedFormat)

        assertTrue(pixels().countNear(AppColorScheme.error) > 0)
        val error = composeTestRule.onNode(hasText("Erro: arquivo ilegível"), useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val song = currentSong("Test music", "Pitty").getUnclippedBoundsInRoot()
        val card = card().getUnclippedBoundsInRoot()
        assertTrue(error.top >= song.bottom && error.bottom <= card.bottom - 4.dp)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun largeFont_onANarrowScreen_showsTheWholeError_inAtMostTwoLines() {
        uiState = SHOWING.copy(error = PlaybackError.FileUnavailable)
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) { TestMiniPlayer() }
        }

        PlaybackError.entries.forEach { error ->
            uiState = SHOWING.copy(error = error)
            val layout = composeTestRule.textLayouts().single { it.text.startsWith("Erro") }
            assertFalse("${layout.text} cut", layout.isCut)
            assertTrue("${layout.text}: ${layout.lineCount}", layout.lineCount <= 2)
            assertTrue(card().getUnclippedBoundsInRoot().height < 160.dp)
        }
    }

    @Test
    fun longTexts_areCutInOneLine() {
        setMiniPlayer(SHOWING.copy(title = "Long title ".repeat(20), artist = "Long artist ".repeat(20)))

        card().assertHeightIsEqualTo(64.dp)
        assertEquals(
            card().getUnclippedBoundsInRoot().right - 4.dp,
            button(R.string.skip_next_button_content_description).getUnclippedBoundsInRoot().right,
        )
    }

    @Test
    fun largeFont_growsTheCardWithoutTakingTheScreen() {
        uiState = SHOWING.copy(title = "Long title ".repeat(20), artist = "Long artist ".repeat(20))
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) { TestMiniPlayer() }
        }

        val height = card().getUnclippedBoundsInRoot().height
        assertTrue("$height", height > 64.dp && height < 112.dp)
        val texts = composeTestRule
            .onAllNodes(hasContentDescription("Long title", substring = true), useUnmergedTree = true)
            .onFirst()
            .getUnclippedBoundsInRoot()
        val card = card().getUnclippedBoundsInRoot()
        assertTrue(texts.top >= card.top + 8.dp && texts.bottom <= card.bottom - 8.dp)
        button(R.string.skip_next_button_content_description).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun card_hasAMarginAroundIt() {
        composeTestRule.setContent {
            Column {
                TestMiniPlayer()
                Box(Modifier.testTag("below"))
            }
        }

        val card = card().getUnclippedBoundsInRoot()
        assertEquals(8.dp, card.left)
        assertEquals(root().right - 8.dp, card.right)
        assertEquals(4.dp, card.top)
        assertEquals(card.bottom + 4.dp, composeTestRule.onNodeWithTag("below").getUnclippedBoundsInRoot().top)
    }

    @Test
    fun sideInsets_keepTheCardAwayFromTheBars_andTheBottomOneIsLeftToTheNavigationBar() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 48, 200))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(32, 0, 0, 0))
            .build()
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) { TestMiniPlayer() }
        }

        val card = card().getUnclippedBoundsInRoot()
        assertEquals(32.dp + 8.dp, card.left)
        assertEquals(root().right - 48.dp - 8.dp, card.right)
        assertEquals(64.dp, card.height)
    }

    @Test
    fun progress_fillsTheBar() {
        progress = 0.5f
        setMiniPlayer()

        val pixels = pixels()

        assertEquals(AppColorScheme.primary, pixels.progressBar(0.45f))
        assertNotEquals(AppColorScheme.primary, pixels.progressBar(0.55f))
        assertEquals(AppColorScheme.surfaceContainerHigh, pixels[BAR_MARGIN / 2, pixels.height / 2])
    }

    @Test
    fun progress_rightToLeft_fillsTheBarFromTheRight() {
        progress = 0.25f
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.LayoutDirection(LayoutDirection.Rtl)) {
                TestMiniPlayer()
            }
        }

        val pixels = pixels()

        assertNotEquals(AppColorScheme.primary, pixels.progressBar(0.1f))
        assertNotEquals(AppColorScheme.primary, pixels.progressBar(0.7f))
        assertEquals(AppColorScheme.primary, pixels.progressBar(0.8f))
        assertEquals(AppColorScheme.primary, pixels.progressBar(0.95f))
    }

    @Test
    fun progressBar_contrastsWithItsTrack_andTheTrackWithTheCard() {
        progress = 0.5f
        setMiniPlayer()

        val track = pixels().progressBar(0.75f)

        assertContrast(track, AppColorScheme.surfaceContainerHigh)
        assertContrast(AppColorScheme.primary, track)
    }

    @Test
    fun progress_withoutRecomposing_redrawsTheBar() {
        setMiniPlayer()
        assertNotEquals(AppColorScheme.primary, pixels().progressBar(0.45f))
        val recompositions = recompositions()
        val reads = progressReads

        progress = 0.5f
        composeTestRule.waitForIdle()

        assertEquals(AppColorScheme.primary, pixels().progressBar(0.45f))
        assertTrue(progressReads > reads)
        assertEquals(recompositions, recompositions())
    }

    @Test
    fun progressBar_isHiddenFromAccessibility() {
        progress = 0.5f
        setMiniPlayer()

        composeTestRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun route_followsThePosition_withoutRecomposing() {
        val controller = playingController()
        val viewModel = MiniPlayerViewModel(controller)
        composeTestRule.setContent {
            AppTheme { MiniPlayerRoute(onOpenPlayer = {}, viewModel = viewModel) }
        }
        assertNotEquals(AppColorScheme.primary, pixels().progressBar(0.45f))
        val recompositions = recompositions()

        controller.setPosition(15_000)
        composeTestRule.waitForIdle()

        assertEquals(AppColorScheme.primary, pixels().progressBar(0.45f))
        assertEquals(recompositions, recompositions())
    }

    @Test
    fun route_readsThePositionOnlyWhileOnScreen() {
        val controller = playingController()
        val viewModel = MiniPlayerViewModel(controller)
        var visible by mutableStateOf(true)
        composeTestRule.setContent {
            AppTheme {
                if (visible) MiniPlayerRoute(onOpenPlayer = { clicks += "open" }, viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(1, controller.positionCollectors)
        controller.setPosition(15_000)
        assertEquals(AppColorScheme.primary, pixels().progressBar(0.45f))

        visible = false
        composeTestRule.waitForIdle()
        assertEquals(0, controller.positionCollectors)

        visible = true
        composeTestRule.waitForIdle()
        assertEquals(1, controller.positionCollectors)

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeTestRule.waitForIdle()
        assertEquals(0, controller.positionCollectors)
    }

    private fun playingController() = FakePlaybackController(
        PlayerState(NowPlaying(SongId(7), "Test music", "Pitty", null), isPlaying = true, durationMs = 30_000)
    )

    private fun recompositions(): Long =
        composeTestRule.runOnIdle { Recomposer.runningRecomposers.value.sumOf { it.changeCount } }

    private fun PixelMap.countNear(color: Color): Int {
        var count = 0
        for (x in 0 until width) {
            for (y in 0 until height) {
                val pixel = this[x, y]
                val distance = maxOf(
                    abs(pixel.red - color.red),
                    abs(pixel.green - color.green),
                    abs(pixel.blue - color.blue),
                )
                if (distance < 0.02f) count++
            }
        }
        return count
    }

    private fun hasClickLabel(label: String) = SemanticsMatcher("has the click label $label") {
        it.config.getOrElseNullable(SemanticsActions.OnClick) { null }?.label == label
    }

    private fun assertContrast(first: Color, second: Color) {
        val (darker, lighter) = listOf(first.luminance(), second.luminance()).sorted()
        val ratio = (lighter + 0.05) / (darker + 0.05)
        assertTrue("contrast $ratio between $first and $second", ratio >= 3)
    }

    private companion object {
        const val BAR_MARGIN = 16
        val SHOWING = MiniPlayerUiState.Showing("Test music", "Pitty", null, isPlaying = true)
    }
}
