package com.goesplayer.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.goesplayer.core.designsystem.R
import com.goesplayer.core.designsystem.AppColorScheme
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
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
class SongRowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()
    private var playback by mutableStateOf(SongRowPlayback.None)

    @Composable
    private fun TestRow(title: String, artist: String, durationMs: Long) {
        AppTheme {
            Box(Modifier.testTag("row")) {
                SongRow(
                    title = title,
                    artist = artist,
                    durationMs = durationMs,
                    artworkUri = "content://media/external/audio/media/1",
                    playback = playback,
                    onClick = { clicks += "play" },
                    onOptionsClick = { clicks += "options" },
                )
            }
        }
    }

    private fun setRow(
        title: String = "Vento Sul",
        artist: String = "Lia Ferraz",
        durationMs: Long = 222_000,
        fontScale: Float = 1f,
    ) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                TestRow(title, artist, durationMs)
            }
        }
    }

    private fun text(id: Int, vararg args: Any) = composeTestRule.activity.getString(id, *args)

    private fun row() = composeTestRule.onNodeWithTag("row")

    private fun song() = composeTestRule.onNode(
        hasClickAction() and !hasContentDescription(text(R.string.song_options_action), substring = true)
    )

    private fun options(title: String = "Vento Sul") =
        composeTestRule.onNodeWithContentDescription("Mais opções para $title")

    private fun pixels(): PixelMap = row().captureToImage().toPixelMap()

    private fun PixelMap.has(color: Color): Boolean =
        (0 until width).any { x -> (0 until height).any { y -> this[x, y] == color } }

    @Test
    fun song_isAButtonThatPlays() {
        setRow()

        song()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasLabel(SemanticsActions.OnClick, "Tocar"))
            .performClick()

        assertEquals(listOf("play"), clicks)
    }

    @Test
    fun longClick_hasALabel_andDoesTheSameAsTheOptionsButton() {
        setRow()

        song().assert(hasLabel(SemanticsActions.OnLongClick, "Mais opções")).performTouchInput { longClick() }
        options().performClick()

        assertEquals(listOf("options", "options"), clicks)
    }

    @Test
    fun song_isReadOnceWithTheSpokenDuration() {
        setRow()

        song().assert(hasContentDescription("Vento Sul, Lia Ferraz, 3 minutos e 42 segundos"))
        composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).assertCountEquals(0)
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(2)
    }

    @Test
    fun withoutADuration_readsOnlyTheTitleAndTheArtist() {
        setRow(durationMs = 0)

        song().assert(hasContentDescription("Vento Sul, Lia Ferraz"))
    }

    @Test
    fun current_saysItIsPlayingOnlyWhilePlaying() {
        setRow()
        song().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        playback = SongRowPlayback.Playing
        song().assert(hasState("Tocando agora"))

        playback = SongRowPlayback.Paused
        song().assert(hasState("Música atual"))
    }

    @Test
    fun current_isHighlightedWithTheColorAndAnIcon() {
        setRow(title = " ")
        assertFalse(pixels().has(AppColorScheme.primary))

        listOf(SongRowPlayback.Playing, SongRowPlayback.Paused).forEach {
            playback = it
            composeTestRule.waitForIdle()
            assertTrue(pixels().has(AppColorScheme.primary))
        }

        playback = SongRowPlayback.None
        composeTestRule.waitForIdle()
        assertFalse(pixels().has(AppColorScheme.primary))
    }

    @Test
    fun current_colorsTheTitle() {
        playback = SongRowPlayback.Playing
        setRow()

        val pixels = pixels()

        assertTrue(
            (TITLE_AFTER_ICON until pixels.width).any { x ->
                (0 until pixels.height).any { y -> pixels[x, y] == AppColorScheme.primary }
            }
        )
    }

    @Test
    fun touchTargets_haveAtLeast48Dp() {
        setRow()

        options().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        song().assertHeightIsAtLeast(72.dp)
        row().assertHeightIsEqualTo(72.dp)
    }

    @Test
    fun longTexts_areCutInOneLine() {
        playback = SongRowPlayback.Playing
        val title = "Long title ".repeat(20).trim()
        setRow(title = title, artist = "Long artist ".repeat(20))

        row().assertHeightIsEqualTo(72.dp)
        assertEquals(
            row().getUnclippedBoundsInRoot().right - 4.dp,
            options(title).getUnclippedBoundsInRoot().right,
        )
    }

    @Test
    fun largeFont_growsTheRowWithoutCuttingTheTexts() {
        setRow(fontScale = 2f)

        val row = row().getUnclippedBoundsInRoot()
        assertTrue("${row.height}", row.height > 88.dp && row.height < 150.dp)
        val texts = composeTestRule
            .onNode(hasContentDescription("Vento Sul, ", substring = true), useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue(texts.top >= row.top + 8.dp && texts.bottom <= row.bottom - 8.dp)
        options().assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun largeFont_wrapsLongTitlesAndArtists_insteadOfCuttingThem() {
        playback = SongRowPlayback.Playing
        setRow(title = LONG_TITLE, artist = LONG_ARTIST, fontScale = 2f)

        val layouts = composeTestRule.textLayouts()
        val title = layouts.single { it.text == LONG_TITLE }
        val subtitle = layouts.single { it.text.startsWith(LONG_ARTIST) }
        assertTrue("${title.lineCount}", title.lineCount > 1)
        assertTrue("${subtitle.lineCount}", subtitle.lineCount > 1)
        assertFalse(title.isCut)
        assertFalse(subtitle.isCut)
        options(LONG_TITLE).assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun largeFont_withALongArtist_keepsTheDurationOnItsOwnLine() {
        setRow(artist = "Artista com um nome muito comprido ".repeat(3).trim(), fontScale = 2f)

        val duration = composeTestRule.textLayouts().single { it.text == "3:42" }
        assertEquals(1, duration.lineCount)
        assertFalse(duration.isCut)
    }

    @Test
    fun largeFont_currentIcon_isCenteredOnTheFirstLineOfTheTitle() {
        playback = SongRowPlayback.Playing
        setRow(title = LONG_TITLE, fontScale = 2f)

        val title = composeTestRule.textLayouts().single { it.text == LONG_TITLE }
        assertTrue("${title.lineCount}", title.lineCount > 1)
        val pixels = pixels()
        val density = composeTestRule.density
        val iconColumns = with(density) { ICON_LEFT.roundToPx() until (ICON_LEFT + 24.dp).roundToPx() }
        val iconRows = (0 until pixels.height).filter { y ->
            iconColumns.any { x -> pixels[x, y] == AppColorScheme.primary }
        }
        val iconCenter = (iconRows.first() + iconRows.last()) / 2f
        val firstLineCenter = with(density) { 8.dp.toPx() } + title.getLineBottom(0) / 2
        assertEquals(firstLineCenter, iconCenter, with(density) { 3.dp.toPx() })
    }

    @Test
    fun spokenDuration_dropsTheEmptyParts() {
        val spoken = mutableMapOf<Long, String>()
        val durations = listOf(400L, 1_000L, 61_000L, 120_000L, 3_600_000L, 3_605_000L, 7_262_000L)
        composeTestRule.setContent { durations.forEach { spoken[it] = spokenDuration(it) } }

        assertEquals(
            mapOf(
                400L to "0 segundo",
                1_000L to "1 segundo",
                61_000L to "1 minuto e 1 segundo",
                120_000L to "2 minutos",
                3_600_000L to "1 hora",
                3_605_000L to "1 hora e 5 segundos",
                7_262_000L to "2 horas, 1 minuto e 2 segundos",
            ),
            composeTestRule.runOnIdle { spoken.toMap() },
        )
    }

    private fun hasState(description: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, description)

    private fun hasLabel(
        action: SemanticsPropertyKey<AccessibilityAction<() -> Boolean>>,
        label: String,
    ) = SemanticsMatcher("$action has the label $label") {
        it.config.getOrElseNullable(action) { null }?.label == label
    }

    private companion object {
        const val TITLE_AFTER_ICON = 102
        const val LONG_TITLE = "Música com um título comprido"
        const val LONG_ARTIST = "Artista com um nome comprido"
        val ICON_LEFT = 80.dp
    }
}
