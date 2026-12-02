package com.goesplayer.playback.impl.ui.player

import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.graphics.createBitmap
import androidx.core.view.WindowInsetsCompat
import com.goesplayer.core.designsystem.AppColorScheme
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackError
import com.goesplayer.playback.RepeatMode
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
@Config(qualifiers = "pt-rBR-w844dp-h390dp-land-mdpi")
class PlayerAdaptiveLayoutTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<Any>()
    private var uiState: PlayerUiState by mutableStateOf(PLAYING)
    private var size: DpSize? by mutableStateOf(null)
    private var window: TestWindowInfo? = null

    private fun setScreen(
        state: PlayerUiState = PLAYING,
        fontScale: Float = 1f,
        insets: WindowInsetsCompat = NO_INSETS,
    ) {
        uiState = state
        composeTestRule.setContent {
            val windowInfo = window ?: LocalWindowInfo.current
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                    CompositionLocalProvider(LocalWindowInfo provides windowInfo) {
                        AppTheme { TestScreen() }
                    }
                }
            }
        }
    }

    @Composable
    private fun TestScreen() {
        Box(size?.let { Modifier.requiredSize(it) } ?: Modifier) {
            PlayerScreen(
                uiState = uiState,
                position = { PlayerPosition(SongId(7), 84_000, 84_000) },
                onBack = { events += "back" },
                onSeekChange = { events += it },
                onSeekFinished = { events += "seek" },
                onSeekCancelled = { events += "cancel" },
                onShuffleClick = { events += "shuffle" },
                onPreviousClick = { events += "previous" },
                onPlayPauseClick = { events += "playPause" },
                onNextClick = { events += "next" },
                onRepeatClick = { events += "repeat" },
                onOptionsClick = { events += "options" },
                onDismissOptions = { events += "dismiss" },
                onAddToPlaylistClick = { events += "add" to it },
                onAlbumClick = { events += "album" to it },
                onArtistClick = { events += "artist" to it },
            )
        }
    }

    private fun button(description: String) =
        composeTestRule.onNode(hasClickAction() and hasContentDescription(description))

    private fun title() = composeTestRule.onNodeWithText("Maré Alta")

    private fun slider() = composeTestRule.onNodeWithContentDescription("Posição na música")

    private fun root() = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()

    private fun SemanticsNodeInteraction.bounds(): DpRect = getUnclippedBoundsInRoot()

    private fun assertInside(inner: DpRect, outer: DpRect) = assertTrue(
        "$inner outside $outer",
        inner.left >= outer.left && inner.right <= outer.right &&
            inner.top >= outer.top && inner.bottom <= outer.bottom,
    )

    private fun pixel(x: Dp, y: Dp): Color {
        val density = composeTestRule.density.density
        val window = composeTestRule.runOnIdle {
            val view = composeTestRule.activity.window.decorView
            createBitmap(view.width, view.height).also { view.draw(Canvas(it)) }
        }
        return Color(window.getPixel((x.value * density).toInt(), (y.value * density).toInt()))
    }

    @Test
    fun sideBySide_onlyWhenTheWindowIsWiderThanTallAndHasRoomForBothSides() {
        assertTrue(isSideBySide(844.dp, 390.dp))
        assertTrue(isSideBySide(640.dp, 360.dp))
        assertTrue(isSideBySide(1280.dp, 800.dp))
        assertTrue(isSideBySide(841.dp, 701.dp))
        assertFalse(isSideBySide(800.dp, 1280.dp))
        assertFalse(isSideBySide(673.dp, 841.dp))
        assertFalse(isSideBySide(700.dp, 700.dp))
        assertFalse(isSideBySide(500.dp, 300.dp))
        assertTrue(isSideBySide(560.dp, 400.dp))
        assertFalse(isSideBySide(559.9.dp, 400.dp))
    }

    @Test
    fun landscape_putsTheCoverOnTheLeft_andEverythingElseOnTheRight() {
        setScreen()

        listOf("Minimizar player", "Mais opções para Maré Alta", "Aleatório", "Pausar", "Repetir").forEach {
            val bounds = button(it).assertIsDisplayed().bounds()
            assertTrue("$it $bounds", bounds.left >= 406.dp)
            assertInside(bounds, root())
        }
        assertEquals(406.dp, title().bounds().left)
        assertEquals(396.dp, slider().bounds().left)
        assertEquals(830.dp, slider().bounds().right)
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(200.dp, 40.dp))
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(200.dp, 350.dp))
        assertEquals(AppColorScheme.background, pixel(394.dp, 195.dp))
        assertEquals(AppColorScheme.background, pixel(200.dp, 380.dp))
    }

    @Test
    fun landscape_spreadsTheDetailsOverTheCoverHeight_withoutScrolling() {
        setScreen()

        assertEquals(16.dp, button("Minimizar player").bounds().top - 8.dp)
        assertEquals(374.dp, button("Pausar").bounds().bottom)
        assertEquals(0f, scrollRange())
        val controls = listOf("Aleatório", "Música anterior", "Pausar", "Próxima música", "Repetir")
            .map { button(it).bounds() }
        controls.zipWithNext { first, second -> assertTrue("$first $second", first.right <= second.left) }
        controls.forEach { assertEquals((controls[2].top + controls[2].bottom) / 2, (it.top + it.bottom) / 2) }
    }

    @Test
    fun landscape_touchTargets_haveAtLeast48Dp() {
        setScreen()

        val targets = composeTestRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertEquals(10, targets.size)
        targets.forEach {
            assertTrue("${it.config}", it.size.width >= 48 && it.size.height >= 48)
        }
        slider().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun landscape_withLargeFont_cutsNothing_andScrollsOnlyTheDetails() {
        setScreen(PLAYING.copy(title = LONG, artist = LONG, album = LONG), fontScale = 2f)

        assertEquals(emptyList<String>(), composeTestRule.textLayouts().filter { it.isCut }.map { it.text })
        assertTrue(scrollRange() > 0)
        listOf("Aleatório", "Música anterior", "Pausar", "Próxima música", "Repetir").forEach {
            button(it).performScrollTo().assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            assertInside(button(it).bounds(), root())
            assertTrue(button(it).bounds().left >= 406.dp)
        }
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(200.dp, 40.dp))
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(200.dp, 350.dp))
    }

    @Test
    fun landscape_withAnError_keepsTheSkipReachable() {
        val error = PlayerSongError(PlaybackError.UnsupportedFormat, canSkipToNext = true)
        setScreen(PLAYING.copy(isPlaying = false, error = error), fontScale = 2f)

        assertEquals(emptyList<String>(), composeTestRule.textLayouts().filter { it.isCut }.map { it.text })
        val skip = composeTestRule.onNode(hasClickAction() and hasText("Pular para a próxima"))
        skip.performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        assertInside(skip.bounds(), root())
        button("Tocar").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun landscape_staysClearOfTheSideNavigationBarAndTheCutout() {
        setScreen(
            insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 24, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 48, 0))
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(32, 0, 0, 0))
                .build(),
        )

        assertTrue(button("Minimizar player").bounds().top >= 24.dp + 16.dp)
        listOf("Mais opções para Maré Alta", "Repetir").forEach {
            assertTrue(button(it).performScrollTo().bounds().right <= 844.dp - 48.dp - 24.dp)
        }
        assertEquals(AppColorScheme.background, pixel(50.dp, 200.dp))
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(70.dp, 200.dp))
        assertTrue(button("Pausar").bounds().bottom <= 390.dp - 16.dp)
    }

    @Test
    fun landscape_readsTheDetailsInOrder_andSkipsTheCover() {
        setScreen()

        assertEquals(
            listOf(
                "Minimizar player",
                "Álbum Horizonte Curto",
                "Mais opções para Maré Alta",
                "Maré Alta",
                "Lia Ferraz",
                "Adicionar Maré Alta a uma playlist",
                "Posição na música",
                "Tempo atual: 1 minuto e 24 segundos",
                "Duração: 3 minutos e 42 segundos",
                "Aleatório",
                "Música anterior",
                "Pausar",
                "Próxima música",
                "Repetir",
            ),
            readingOrder(),
        )
        assertTrue(composeTestRule.onAllNodes(isSpeaking()).fetchSemanticsNodes().none { it.boundsInRoot.left < 382f })
    }

    @Test
    @Config(qualifiers = "pt-rBR-w1280dp-h800dp-land-mdpi")
    fun tabletLandscape_limitsTheDetailsWidth_andCentersBothSides() {
        setScreen()

        assertEquals(664.dp, slider().bounds().left)
        assertEquals(1244.dp, slider().bounds().right)
        assertEquals(674.dp, title().bounds().left)
        assertEquals(AppColorScheme.background, pixel(40.dp, 400.dp))
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(60.dp, 400.dp))
        assertEquals(AppColorScheme.background, pixel(400.dp, 90.dp))
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(400.dp, 110.dp))
        assertTrue(button("Minimizar player").bounds().top >= 98.dp)
        assertTrue(button("Pausar").bounds().bottom <= 702.dp)
        assertEquals(0f, scrollRange())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w800dp-h1280dp-port-mdpi")
    fun tabletPortrait_keepsThePortraitLayout_withALimitedWidthAndCover() {
        setScreen()

        assertTrue(title().bounds().top > button("Minimizar player").bounds().bottom + 500.dp)
        assertEquals(110.dp, slider().bounds().left)
        assertEquals(690.dp, slider().bounds().right)
        assertEquals(120.dp, title().bounds().left)
        val coverMiddle = title().bounds().top - 24.dp - 280.dp
        assertEquals(AppColorScheme.background, pixel(115.dp, coverMiddle))
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(125.dp, coverMiddle))
        assertEquals(AppColorScheme.surfaceContainerHigh, pixel(675.dp, coverMiddle))
        assertEquals(AppColorScheme.background, pixel(685.dp, coverMiddle))
        assertEquals(AppColorScheme.background, pixel(400.dp, title().bounds().top - 600.dp))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w800dp-h1280dp-port-mdpi")
    fun tabletPortrait_withLargeFont_cutsNothing_andKeepsTheControlsReachable() {
        setScreen(PLAYING.copy(title = LONG, artist = LONG, album = LONG), fontScale = 2f)

        assertEquals(emptyList<String>(), composeTestRule.textLayouts().filter { it.isCut }.map { it.text })
        listOf("Aleatório", "Pausar", "Repetir").forEach {
            button(it).performScrollTo().assertIsDisplayed()
            assertInside(button(it).bounds(), root())
        }
    }

    @Test
    @Config(qualifiers = "pt-rBR-w400dp-h800dp-port-mdpi")
    fun rotating_keepsTheSameOptionsSheetAndTheError_andCancelsADragInProgress() {
        val error = PlayerSongError(PlaybackError.FileUnavailable, canSkipToNext = true)
        val testWindow = TestWindowInfo(IntSize(400, 800)).also { window = it }
        size = DpSize(400.dp, 800.dp)
        setScreen(PLAYING.copy(error = error, options = OPTIONS))
        val sheet = composeTestRule.onNode(isDialog()).fetchSemanticsNode().id
        startDragging()
        assertEquals(372.dp, slider().bounds().width)

        testWindow.containerSize = IntSize(844, 390)
        size = DpSize(844.dp, 390.dp)
        composeTestRule.waitForIdle()

        assertEquals(listOf("cancel"), events.filterIsInstance<String>())
        assertEquals(sheet, composeTestRule.onNode(isDialog()).fetchSemanticsNode().id)
        composeTestRule.onNodeWithText(FILE_UNAVAILABLE).assertExists()
        assertEquals(434.dp, slider().bounds().width)
    }

    @Test
    fun changingTheSpaceWithoutChangingTheWindow_keepsTheLayout_andTheDrag() {
        window = TestWindowInfo(IntSize(844, 390))
        size = DpSize(844.dp, 390.dp)
        setScreen()
        startDragging()
        val minimize = button("Minimizar player").bounds()

        size = DpSize(500.dp, 300.dp)
        composeTestRule.waitForIdle()

        assertTrue(events.filterIsInstance<String>().isEmpty())
        assertTrue(button("Minimizar player").bounds().left > slider().bounds().left)
        assertTrue(button("Minimizar player").bounds() != minimize)
    }

    @Test
    fun recomposingWhileDragging_doesNotCancelTheDrag() {
        setScreen()
        startDragging()

        uiState = PLAYING.copy(isPlaying = false, shuffleEnabled = true, repeatMode = RepeatMode.All)
        composeTestRule.waitForIdle()
        uiState = PLAYING.copy(error = PlayerSongError(PlaybackError.Other, canSkipToNext = false))
        composeTestRule.waitForIdle()

        assertTrue(events.filterIsInstance<String>().isEmpty())
        slider().performTouchInput { up() }
        composeTestRule.waitForIdle()
        assertEquals(listOf("seek"), events.filterIsInstance<String>())
    }

    private fun startDragging() {
        slider().performTouchInput {
            down(centerLeft.copy(x = 20f))
            moveTo(center)
        }
        composeTestRule.waitForIdle()
        assertTrue(events.any { it is Long })
        assertTrue(events.filterIsInstance<String>().isEmpty())
    }

    @Test
    fun loading_inLandscape_keepsTheBarOnTop() {
        setScreen(PlayerUiState.Loading)

        assertEquals(0.dp, button("Minimizar player").bounds().left - 4.dp)
        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertExists()
    }

    private fun scrollRange(): Float =
        composeTestRule.onNode(hasScrollAction() and hasAnyDescendant(hasContentDescription("Posição na música")))
            .fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].maxValue()

    private fun readingOrder(): List<String> {
        val nodes = composeTestRule.onAllNodes(isSpeaking()).fetchSemanticsNodes()
        nodes.zipWithNext { previous, next ->
            assertTrue(
                "${next.label()} is read after ${previous.label()} but is above it",
                next.boundsInRoot.center.y >= previous.boundsInRoot.top,
            )
        }
        return nodes.map { it.label() }
    }

    private fun isSpeaking() = SemanticsMatcher("speaks") {
        it.config.getOrNull(SemanticsProperties.ContentDescription) != null ||
            it.config.getOrNull(SemanticsProperties.Text) != null
    }

    private fun SemanticsNode.label(): String = listOfNotNull(
        config.getOrNull(SemanticsProperties.ContentDescription),
        config.getOrNull(SemanticsProperties.Text)?.map { it.text },
    ).flatten().joinToString(" ")

    private class TestWindowInfo(size: IntSize) : WindowInfo {
        override val isWindowFocused = true
        override var containerSize by mutableStateOf(size)
    }

    private companion object {
        const val FILE_UNAVAILABLE = "Não foi possível tocar esta música: o arquivo não foi encontrado."
        val LONG = "Uma música com um nome muito comprido ".repeat(8).trim()
        val NO_INSETS: WindowInsetsCompat = WindowInsetsCompat.Builder().build()
        val PLAYING = PlayerUiState.Playing(
            songId = SongId(7),
            title = "Maré Alta",
            artist = "Lia Ferraz",
            artistId = ArtistId(3),
            album = "Horizonte Curto",
            albumId = AlbumId(2),
            artworkUri = null,
            durationMs = 222_000,
            isPlaying = true,
            shuffleEnabled = false,
            repeatMode = RepeatMode.Off,
        )
        val OPTIONS = PlayerSongOptions(
            songId = SongId(7),
            title = "Maré Alta",
            artist = "Lia Ferraz",
            artistId = ArtistId(3),
            album = "Horizonte Curto",
            albumId = AlbumId(2),
            artworkUri = null,
        )
    }
}
