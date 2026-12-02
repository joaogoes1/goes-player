package com.goesplayer.playback.impl.ui.player

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.roundToIntRect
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w400dp-h800dp-mdpi")
class PlayerScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<Any>()
    private var uiState: PlayerUiState by mutableStateOf(PLAYING)
    private var positionMs by mutableLongStateOf(0)
    private var spokenMs: Long? by mutableStateOf(null)
    private var positionKnown by mutableStateOf(true)

    private fun position() =
        if (positionKnown) PlayerPosition(SongId(7), positionMs, spokenMs ?: positionMs) else null

    @Composable
    private fun TestScreen() {
        AppTheme {
            PlayerScreen(
                uiState = uiState,
                position = { position() },
                onBack = { events += "back" },
                onSeekChange = {
                    events += it
                    positionMs = it
                },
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

    private fun setScreen(
        uiState: PlayerUiState = PLAYING,
        fontScale: Float = 1f,
        insets: WindowInsetsCompat = NO_INSETS,
    ) {
        this.uiState = uiState
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) { TestScreen() }
            }
        }
    }

    private fun button(description: String) =
        composeTestRule.onNode(hasClickAction() and hasContentDescription(description))

    private fun slider() = composeTestRule.onNodeWithContentDescription("Posição na música")

    private fun album() = composeTestRule.onNode(hasClickAction() and hasText("Horizonte Curto"))

    private fun artist() = composeTestRule.onNode(hasClickAction() and hasText("Lia Ferraz"))

    private fun root() = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()

    private val TouchInjectionScope.start get() = centerLeft.copy(x = SLIDER_EDGE)

    private val TouchInjectionScope.end get() = centerRight.copy(x = width - SLIDER_EDGE)

    private fun SemanticsNodeInteraction.bounds(): DpRect = getUnclippedBoundsInRoot()

    private fun SemanticsNodeInteraction.pixels(): PixelMap {
        val bounds = fetchSemanticsNode().boundsInWindow.roundToIntRect()
        val window = composeTestRule.runOnIdle {
            val view = composeTestRule.activity.window.decorView
            createBitmap(view.width, view.height).also { view.draw(Canvas(it)) }
        }
        return Bitmap.createBitmap(window, bounds.left, bounds.top, bounds.width, bounds.height)
            .asImageBitmap()
            .toPixelMap()
    }

    private fun SemanticsNodeInteraction.assertRole(role: Role) =
        assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, role))

    private fun SemanticsNodeInteraction.assertClickLabel(label: String) =
        assert(SemanticsMatcher("has the click label $label") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == label
        })

    private fun SemanticsNodeInteraction.assertState(state: String) = assert(hasStateDescription(state))

    private fun assertInside(inner: DpRect, outer: DpRect) = assertTrue(
        "$inner outside $outer",
        inner.left >= outer.left && inner.right <= outer.right &&
            inner.top >= outer.top && inner.bottom <= outer.bottom,
    )

    @Test
    fun loading_canBeClosed_andHasNoControls() {
        setScreen(PlayerUiState.Loading)

        button("Minimizar player").performClick()

        assertEquals(listOf<Any>("back"), events)
        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertExists()
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun empty_doesNotLookLikeLoading() {
        setScreen(PlayerUiState.Empty)

        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertDoesNotExist()
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun everyAction_reachesItsCallback() {
        setScreen()

        button("Minimizar player").assertRole(Role.Button).performClick()
        album().performClick()
        button("Mais opções para Maré Alta").assertRole(Role.Button).performClick()
        artist().performClick()
        button("Adicionar Maré Alta a uma playlist").assertRole(Role.Button).performClick()
        button("Aleatório").performClick()
        button("Música anterior").assertRole(Role.Button).performClick()
        button("Pausar").assertRole(Role.Button).performClick()
        button("Próxima música").assertRole(Role.Button).performClick()
        button("Repetir").performClick()

        assertEquals(
            listOf(
                "back",
                "album" to AlbumId(2),
                "options",
                "artist" to ArtistId(3),
                "add" to SongId(7),
                "shuffle",
                "previous",
                "playPause",
                "next",
                "repeat",
            ),
            events,
        )
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(10)
    }

    @Test
    fun title_isTheHeading() {
        setScreen()

        composeTestRule.onNode(isHeading()).assert(hasText("Maré Alta"))
    }

    @Test
    fun albumAndArtist_areLabeledLinks() {
        setScreen()

        album().assertRole(Role.Button).assertClickLabel("Ir para o álbum").assert(hasText("Álbum"))
        artist().assertRole(Role.Button).assertClickLabel("Ir para o artista")
    }

    @Test
    fun album_isASingleStopForTalkBack_andNotAScrollContainer() {
        setScreen(PLAYING.copy(album = LONG))

        assertAlbumIsASingleStop()
    }

    @Test
    fun album_withLargeFont_isASingleStopForTalkBack_andNotAScrollContainer() {
        setScreen(PLAYING.copy(album = LONG), fontScale = 2f)

        assertAlbumIsASingleStop()
    }

    private fun assertAlbumIsASingleStop() {
        composeTestRule.onAllNodes(hasText(LONG)).assertCountEquals(1)
        composeTestRule.onAllNodes(hasText("Álbum")).assertCountEquals(1)
        composeTestRule.onAllNodes(hasScrollAction() and hasText(LONG)).assertCountEquals(0)
        composeTestRule.onNode(hasClickAction() and hasText(LONG))
            .assert(hasText("Álbum"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.VerticalScrollAxisRange))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.ScrollBy))
    }

    @Test
    fun withoutAnAlbumInTheLibrary_showsNoAlbum() {
        setScreen(PLAYING.copy(album = null, albumId = null))

        composeTestRule.onNodeWithText("Álbum").assertDoesNotExist()
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(9)
    }

    @Test
    fun withoutLinks_albumAndArtist_areOnlyTexts_inTheSamePlace() {
        setScreen()
        val album = album().bounds()
        val artist = artist().bounds()

        uiState = PLAYING.copy(albumId = null, artistId = null)

        val albumText = composeTestRule.onNodeWithText("Horizonte Curto").assert(hasText("Álbum")).assertIsEnabled()
        val artistText = composeTestRule.onNodeWithText("Lia Ferraz").assertIsEnabled()
        assertEquals(album, albumText.bounds())
        assertEquals(artist.centerY(), artistText.bounds().centerY())
        assertEquals(artist.left, artistText.bounds().left)
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(8)
    }

    @Test
    fun withoutAnArtist_saysItIsUnknown() {
        setScreen(PLAYING.copy(artist = null, artistId = null))

        composeTestRule.onNodeWithText("Artista desconhecido").assertIsDisplayed()
    }

    @Test
    fun playButton_followsThePlayback() {
        setScreen(PLAYING.copy(isPlaying = false))
        button("Tocar").assertExists()
        button("Pausar").assertDoesNotExist()

        uiState = PLAYING

        button("Pausar").assertExists()
        button("Tocar").assertDoesNotExist()
    }

    @Test
    fun touchTargets_haveAtLeast48Dp() {
        setScreen(PLAYING.copy(album = "A", artist = "B"))

        val targets = composeTestRule.onAllNodes(hasClickAction())
        targets.assertCountEquals(10)
        repeat(10) { targets[it].assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp) }
        slider().assertHeightIsAtLeast(48.dp)
        button("Pausar").assertWidthIsAtLeast(76.dp).assertHeightIsAtLeast(76.dp)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w400dp-h800dp-xxhdpi")
    fun shuffle_isASwitch_withItsStateInWordsColorAndADot() {
        setScreen(PLAYING.copy(shuffleEnabled = false))
        button("Aleatório")
            .assertRole(Role.Switch)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .assertState("Desligado")
        assertMode("Aleatório", AppColorScheme.onSurfaceVariant, dot = AppColorScheme.background)

        uiState = PLAYING.copy(shuffleEnabled = true)

        button("Aleatório")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .assertState("Ligado")
        assertMode("Aleatório", AppColorScheme.primary, dot = AppColorScheme.primary)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w400dp-h800dp-xxhdpi")
    fun repeat_saysEachMode_withItsColorAndADot() {
        setScreen(PLAYING.copy(repeatMode = RepeatMode.Off))
        button("Repetir").assertRole(Role.Button).assertState("Desligado")
        assertMode("Repetir", AppColorScheme.onSurfaceVariant, dot = AppColorScheme.background)

        uiState = PLAYING.copy(repeatMode = RepeatMode.All)
        button("Repetir").assertState("Todas as músicas")
        assertMode("Repetir", AppColorScheme.primary, dot = AppColorScheme.primary)
        val all = button("Repetir").pixels()

        uiState = PLAYING.copy(repeatMode = RepeatMode.One)
        button("Repetir").assertState("Uma música")
        assertMode("Repetir", AppColorScheme.primary, dot = AppColorScheme.primary)
        assertNotEquals(all.buffer.toList(), button("Repetir").pixels().buffer.toList())
    }

    private fun assertMode(description: String, color: Color, dot: Color) {
        val pixels = button(description).pixels()
        val colors = List(pixels.width * pixels.height) { pixels[it % pixels.width, it / pixels.width] }
        assertTrue(color in colors)
        assertEquals(dot, pixels[pixels.width / 2, pixels.height * 75 / 96])
        if (color != AppColorScheme.primary) assertTrue(AppColorScheme.primary !in colors)
    }

    @Test
    fun slider_saysThePositionInMinutesAndSeconds() {
        positionMs = 84_900
        setScreen()

        slider()
            .assertState("1 minuto e 24 segundos de 3 minutos e 42 segundos")
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(84f / 222f, 0f..1f),
                )
            )
        composeTestRule.onNodeWithContentDescription("Tempo atual: 1 minuto e 24 segundos").assertExists()
        composeTestRule.onNodeWithContentDescription("Duração: 3 minutos e 42 segundos").assertExists()
        assertTrue(composeTestRule.textLayouts().none { it.text == "1:24" })
    }

    @Test
    fun slider_andTime_sayTheSpokenPosition_whileTheTextShowsTheCurrentOne() {
        positionMs = 84_800
        spokenMs = 80_000
        setScreen()

        slider().assertState("1 minuto e 20 segundos de 3 minutos e 42 segundos")
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(80f / 222f, 0f..1f),
                )
            )
        composeTestRule.onNodeWithContentDescription("Tempo atual: 1 minuto e 20 segundos").assertExists()

        spokenMs = 90_000
        slider().assertState("1 minuto e 30 segundos de 3 minutos e 42 segundos")
    }

    @Test
    fun slider_stepByAccessibility_movesFromTheCurrentPosition() {
        positionMs = 84_000
        spokenMs = 80_000
        setScreen()

        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(80f / 222f + 0.05f) }

        assertEquals("seek", events.last())
        assertEquals(95_100f, (events[events.size - 2] as Long).toFloat(), 50f)
    }

    @Test
    fun unknownPosition_hidesTheThumbAndTheTime() {
        positionKnown = false
        setScreen()

        assertTrue(AppColorScheme.primary !in slider().pixels().colors())
        composeTestRule.onNode(hasContentDescription("Tempo atual", substring = true)).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Duração: 3 minutos e 42 segundos").assertExists()

        positionKnown = true

        assertTrue(AppColorScheme.primary in slider().pixels().colors())
        composeTestRule.onNodeWithContentDescription("Tempo atual: 0 segundo").assertExists()
    }

    @Test
    fun slider_withKeyboardFocus_showsARing() {
        setScreen()
        assertTrue(AppColorScheme.onSurface !in slider().pixels().colors())

        slider().performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()

        assertTrue(AppColorScheme.onSurface in slider().pixels().colors())
    }

    private fun PixelMap.colors(): Set<Color> =
        (0 until width).flatMap { x -> (0 until height).map { y -> this[x, y] } }.toSet()

    @Test
    fun slider_setByAccessibility_seeksAtOnce() {
        setScreen()

        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }

        assertEquals(listOf<Any>(111_000L, "seek"), events)
    }

    @Test
    fun slider_seeksOnlyWhenReleased() {
        setScreen()

        slider().performTouchInput {
            down(start)
            moveTo(center)
        }
        composeTestRule.waitForIdle()
        assertTrue(events.isNotEmpty())
        assertTrue("seek" !in events)

        slider().performTouchInput { up() }
        composeTestRule.waitForIdle()

        assertEquals("seek", events.last())
        assertEquals(1, events.count { it == "seek" })
        assertEquals(111_000f, (events.filterIsInstance<Long>().last()).toFloat(), 12_000f)
    }

    @Test
    fun slider_tapped_seeksThere() {
        setScreen()

        slider().performTouchInput { click(end) }
        composeTestRule.waitForIdle()

        assertEquals(listOf<Any>(222_000L, "seek"), events)
    }

    @Test
    fun slider_isTouchableInItsWholeHeight() {
        setScreen()

        slider().performTouchInput { click(center.copy(y = 1f)) }
        slider().performTouchInput { click(end.copy(y = height - 1f)) }
        composeTestRule.waitForIdle()

        assertEquals(2, events.count { it == "seek" })
    }

    @Test
    fun slider_withoutADuration_isDisabled() {
        setScreen(PLAYING.copy(durationMs = 0))

        slider().assertIsNotEnabled().performTouchInput { click(center) }

        assertEquals(listOf<Any>("cancel"), events)
        slider().assertState("0 segundo de 0 segundo")
        composeTestRule.onNode(hasContentDescription("Duração", substring = true)).assertDoesNotExist()
    }

    @Test
    fun slider_fillsUpToThePosition_withContrast() {
        positionMs = 111_000
        setScreen()

        val pixels = slider().pixels()
        val y = pixels.height / 2
        val track = pixels[pixels.width * 3 / 4, y]

        assertEquals(AppColorScheme.primary, pixels[pixels.width / 4, y])
        assertNotEquals(AppColorScheme.outlineVariant, track)
        assertContrast(track, AppColorScheme.background)
        assertContrast(AppColorScheme.primary, track)
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun slider_followsThePosition_whileTheRestOfTheScreenDoesNotRecompose() {
        val composed = mutableListOf<String>()
        Composer.setTracer(object : CompositionTracer {
            override fun traceEventStart(key: Int, dirty1: Int, dirty2: Int, info: String) {
                composed += info.substringBefore(' ').substringAfterLast('.')
            }

            override fun traceEventEnd() = Unit

            override fun isTraceInProgress(): Boolean = true
        })
        try {
            setScreen()
            val before = slider().pixels()
            val y = before.height / 2
            val x = before.width / 4
            assertNotEquals(AppColorScheme.primary, before[x, y])
            assertTrue(composed.containsAll(listOf("PlayerScreen", "PlayerControls", "PlayerSong", "PlayerTopBar")))
            composed.clear()

            repeat(3) {
                positionMs += 37_000
                composeTestRule.waitForIdle()
            }

            assertEquals(AppColorScheme.primary, slider().pixels()[x, y])
            val screen = listOf("PlayerScreen", "PortraitPlayer", "PlayerControls", "PlayerSong", "PlayerTopBar")
            assertEquals(emptyList<String>(), composed.filter { it in screen })
        } finally {
            Composer.setTracer(null)
        }
    }

    @Test
    fun slider_rightToLeft_fillsFromTheRight() {
        positionMs = 55_500
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.LayoutDirection(LayoutDirection.Rtl)) {
                TestScreen()
            }
        }

        val pixels = slider().pixels()
        val y = pixels.height / 2

        assertNotEquals(AppColorScheme.primary, pixels[pixels.width / 4, y])
        assertEquals(AppColorScheme.primary, pixels[pixels.width * 7 / 8, y])
    }

    @Test
    fun position_readsDoNotRecomposeTheControls() {
        var compositions = 0
        composeTestRule.setContent {
            AppTheme {
                PortraitPlayer(
                    cover = { PlayerCover(null) },
                    details = {
                        compositions++
                        PlayerProgress(
                            position = { position() },
                            durationMs = 222_000,
                            onSeekChange = {},
                            onSeekFinished = {},
                            onSeekCancelled = {},
                        )
                    },
                )
            }
        }
        composeTestRule.waitForIdle()
        val before = compositions

        repeat(3) {
            positionMs += 1_200
            composeTestRule.waitForIdle()
        }

        composeTestRule.onNodeWithContentDescription("Tempo atual: 3 segundos").assertExists()
        assertEquals(before, compositions)
    }

    @Test
    fun playbackError_isAnnouncedPolitely_withASkipToTheNextSong() {
        setScreen(PLAYING.copy(isPlaying = false, error = PlayerSongError(PlaybackError.FileUnavailable, true)))

        composeTestRule.onNode(hasText(FILE_UNAVAILABLE))
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        button("Tocar").assertExists()
        composeTestRule.onNode(hasClickAction() and hasText("Pular para a próxima"))
            .assertRole(Role.Button)
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(listOf<Any>("next"), events)
    }

    @Test
    fun playbackError_onTheLastSong_onlyExplains() {
        setScreen(PLAYING.copy(isPlaying = false, error = PlayerSongError(PlaybackError.FileUnavailable, false)))

        composeTestRule.onNode(hasText(FILE_UNAVAILABLE)).assertExists()
        composeTestRule.onNode(hasText("Pular para a próxima")).assertDoesNotExist()
    }

    @Test
    fun playbackError_explainsEachKind() {
        setScreen()
        val messages = mapOf(
            PlaybackError.FileUnavailable to FILE_UNAVAILABLE,
            PlaybackError.UnsupportedFormat to
                "Não foi possível tocar esta música: o arquivo está corrompido ou em um formato não suportado.",
            PlaybackError.Other to "Não foi possível tocar esta música.",
        )

        messages.forEach { (error, message) ->
            uiState = PLAYING.copy(error = PlayerSongError(error, canSkipToNext = false))
            composeTestRule.onNode(hasText(message)).assertExists()
        }
    }

    @Test
    fun playbackError_appearsAndGoesAway_insideTheSameLiveRegion() {
        setScreen()
        val liveRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        val region = composeTestRule.onNode(liveRegion).fetchSemanticsNode()
        assertTrue(region.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())

        uiState = PLAYING.copy(error = PlayerSongError(PlaybackError.FileUnavailable, true))
        val withError = composeTestRule.onNode(liveRegion).assert(hasText(FILE_UNAVAILABLE)).fetchSemanticsNode()
        assertEquals(region.id, withError.id)

        uiState = PLAYING
        val after = composeTestRule.onNode(liveRegion).fetchSemanticsNode()
        assertEquals(region.id, after.id)
        assertTrue(after.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())
        composeTestRule.onNode(hasText("Pular para a próxima")).assertDoesNotExist()
    }

    @Test
    fun playbackError_usesTheErrorColors() {
        setScreen(PLAYING.copy(error = PlayerSongError(PlaybackError.Other, true)))

        val colors = composeTestRule.onNode(hasText("Não foi possível tocar esta música.")).pixels().colors()
        assertTrue(AppColorScheme.errorContainer in colors)
        assertTrue(AppColorScheme.onErrorContainer in colors)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h480dp-mdpi")
    fun smallScreen_withLargeFont_showsTheWholeError_andKeepsTheSkipReachable() {
        val error = PlayerSongError(PlaybackError.UnsupportedFormat, canSkipToNext = true)
        setScreen(PLAYING.copy(isPlaying = false, error = error), fontScale = 2f)

        assertEquals(emptyList<String>(), composeTestRule.textLayouts().filter { it.isCut }.map { it.text })
        val skip = composeTestRule.onNode(hasClickAction() and hasText("Pular para a próxima"))
        skip.performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        assertInside(skip.bounds(), root())
        button("Tocar").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun longTitle_isCutInTwoLines() {
        setScreen(PLAYING.copy(title = LONG, artist = LONG, album = LONG))

        val layouts = composeTestRule.textLayouts().filter { it.text == LONG }
        assertEquals(listOf(2, 2, 2), layouts.map { it.lineCount })
        button("Repetir").assertIsDisplayed()
        assertInside(button("Repetir").bounds(), root())
    }

    @Test
    fun largeFont_showsTheWholeAlbum_inABarThatDoesNotTakeTheScreen() {
        setScreen(PLAYING.copy(album = LONG), fontScale = 2f)

        val album = composeTestRule.textLayouts().single { it.text == LONG }
        assertTrue("${album.lineCount}", album.lineCount > 2)
        assertTrue("${album.didOverflowHeight}", !album.didOverflowHeight)
        assertTrue((0 until album.lineCount).none { album.isLineEllipsized(it) })
        val bar = composeTestRule.onNode(hasScrollAction() and hasAnyDescendant(hasClickAction() and hasText(LONG)))
        assertTrue(bar.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].maxValue() > 0)
        val barCenter = button("Minimizar player").bounds().centerY()
        assertTrue("$barCenter", barCenter > 64.dp && barCenter <= root().height * 0.15f + 4.dp)
        button("Pausar").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun largeFont_showsTheWholeTitleAndArtist_andScrolls() {
        setScreen(PLAYING.copy(title = LONG, artist = LONG), fontScale = 2f)

        val layouts = composeTestRule.textLayouts().filter { it.text == LONG }
        assertEquals(2, layouts.size)
        assertTrue(layouts.none { it.isCut })
        button("Repetir").performScrollTo().assertIsDisplayed()
        assertInside(button("Repetir").bounds(), root())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h480dp-mdpi")
    fun smallScreen_withLargeFont_cutsNothing_andKeepsEveryTargetReachable() {
        setScreen(fontScale = 2f)

        assertEquals(emptyList<String>(), composeTestRule.textLayouts().filter { it.isCut }.map { it.text })
        listOf("Aleatório", "Música anterior", "Pausar", "Próxima música", "Repetir").forEach {
            button(it).performScrollTo().assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            assertInside(button(it).bounds(), root())
        }
        assertTrue(button("Minimizar player").bounds().right <= album().bounds().left)
        assertTrue(album().bounds().right <= button("Mais opções para Maré Alta").bounds().left)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun narrowScreen_keepsTheControlsInOneRow_withoutOverlapping() {
        setScreen()

        val controls = listOf("Aleatório", "Música anterior", "Pausar", "Próxima música", "Repetir")
            .map { button(it).bounds() }
        controls.zipWithNext { first, second -> assertTrue("$first $second", first.right <= second.left) }
        assertTrue(controls.first().left >= 16.dp && controls.last().right <= 304.dp)
        controls.forEach { assertEquals(controls[2].centerY(), it.centerY()) }
    }

    @Test
    @Config(qualifiers = "pt-rBR-w220dp-h640dp-mdpi")
    fun veryNarrowScreen_splitsTheControlsInTwoRows() {
        setScreen()

        val transport = listOf("Música anterior", "Pausar", "Próxima música").map { button(it).bounds() }
        val modes = listOf("Aleatório", "Repetir").map { button(it).bounds() }
        (transport + modes).forEach { assertInside(it, root()) }
        assertEquals(listOf(56.dp, 76.dp, 56.dp), transport.map { it.width })
        assertTrue(modes.all { mode -> mode.top >= transport.maxOf { it.bottom } })
    }

    private fun DpRect.centerY() = (top + bottom) / 2

    @Test
    fun cover_takesTheWidth_whenThereIsRoom() {
        setPortrait(width = 400, height = 800, detailsHeight = 260)

        assertEquals(DpRect(24.dp, 138.dp, 376.dp, 490.dp).width, cover().bounds().width)
        assertEquals(352.dp, cover().bounds().height)
        assertEquals(cover().bounds().bottom + 24.dp, details().bounds().top)
        assertEquals(cover().bounds().top, 800.dp - details().bounds().bottom)
    }

    @Test
    fun cover_shrinksBeforeTheContentScrolls() {
        setPortrait(width = 400, height = 500, detailsHeight = 260)

        assertEquals(500.dp - 32.dp - 24.dp - 260.dp, cover().bounds().height)
        assertEquals(cover().bounds().height, cover().bounds().width)
        assertEquals(200.dp, (cover().bounds().left + cover().bounds().right) / 2)
        assertEquals(500.dp - 16.dp, details().bounds().bottom)
        assertEquals(0f, scrollRange())
    }

    @Test
    fun cover_neverDisappears_andTheContentScrolls() {
        setPortrait(width = 400, height = 300, detailsHeight = 260)

        assertEquals(72.dp, cover().bounds().height)
        assertEquals(260.dp, details().bounds().height)
        assertTrue(scrollRange() > 0)
    }

    @Test
    fun cover_isNeverWiderThanTheScreen() {
        setPortrait(width = 100, height = 700, detailsHeight = 260)

        assertTrue(cover().bounds().width <= 100.dp)
        assertEquals(cover().bounds().height, cover().bounds().width)
    }

    private fun cover() = composeTestRule.onNodeWithTag("cover")

    private fun details() = composeTestRule.onNodeWithTag("details")

    private fun scrollRange(): Float = composeTestRule.onNode(hasScrollAction())
        .fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].maxValue()

    private fun setPortrait(width: Int, height: Int, detailsHeight: Int) {
        composeTestRule.setContent {
            AppTheme {
                Layout({
                    PortraitPlayer(
                        cover = { PlayerCover(null, Modifier.testTag("cover")) },
                        details = {
                            Layout(
                                modifier = Modifier
                                    .testTag("details")
                                    .layout { measurable, constraints ->
                                        val fixed = Constraints.fixed(constraints.maxWidth, detailsHeight)
                                        val placeable = measurable.measure(fixed)
                                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                    },
                            ) { _, constraints -> layout(constraints.maxWidth, constraints.maxHeight) {} }
                        },
                    )
                }) { measurables, _ ->
                    val placeable = measurables.single().measure(Constraints.fixed(width, height))
                    layout(width, height) { placeable.place(0, 0) }
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "pt-rBR-w800dp-h400dp-land-mdpi")
    fun content_staysInsideTheInsets() {
        setScreen(
            insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 24, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48))
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(400, 0, 0, 0))
                .build(),
        )

        assertTrue(button("Minimizar player").bounds().top >= 24.dp)
        assertTrue(button("Minimizar player").bounds().left >= 400.dp)
        assertTrue(button("Aleatório").bounds().left >= 400.dp)
        button("Repetir").performScrollTo()
        assertTrue(button("Repetir").bounds().bottom <= root().bottom - 48.dp)
        assertTrue(button("Repetir").bounds().top >= 24.dp + 64.dp)
    }

    @Test
    fun options_showTheirActions() {
        setScreen(PLAYING.copy(options = OPTIONS))

        composeTestRule.onNode(isDialog()).assertExists()
        listOf("Adicionar à playlist", "Ir para o álbum", "Ir para o artista").forEach {
            composeTestRule.onNode(hasClickAction() and hasText(it)).performClick()
        }

        assertEquals(listOf("add" to SongId(9), "album" to AlbumId(8), "artist" to ArtistId(6)), events)
    }

    @Test
    fun options_withoutLinks_onlyAddToAPlaylist() {
        setScreen(PLAYING.copy(options = OPTIONS.copy(albumId = null, artistId = null, artworkUri = null)))

        composeTestRule.onNodeWithText("Adicionar à playlist").assertExists()
        composeTestRule.onNodeWithText("Ir para o álbum").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ir para o artista").assertDoesNotExist()
    }

    private fun assertContrast(first: Color, second: Color) {
        val (darker, lighter) = listOf(first.luminance(), second.luminance()).sorted()
        val ratio = (lighter + 0.05) / (darker + 0.05)
        assertTrue("contrast $ratio between $first and $second", ratio >= 3)
    }

    private companion object {
        const val SLIDER_EDGE = 20f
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
            songId = SongId(9),
            title = "Outra",
            artist = "Pitty",
            artistId = ArtistId(6),
            album = "Anacrônico",
            albumId = AlbumId(8),
            artworkUri = "content://media/9",
        )
    }
}
