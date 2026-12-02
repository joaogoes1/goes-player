package com.goesplayer.presentation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongId
import com.goesplayer.playback.RepeatMode
import com.goesplayer.playback.impl.ui.player.PlayerScreen
import com.goesplayer.playback.impl.ui.player.PlayerUiState
import com.goesplayer.core.designsystem.component.UserMessageHostState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class PlayerUserMessageTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val userMessageHostState = UserMessageHostState()

    private fun setPlayer() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 24, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48))
            .build()
        composeTestRule.setContent {
            AppTheme {
                DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                    AppScaffold(
                        barsVisible = false,
                        usesNavigationRail = false,
                        userMessageHostState = userMessageHostState,
                        miniPlayer = {},
                        navigationBar = {},
                        navigationRail = {},
                    ) { modifier ->
                        Box(modifier) {
                            PlayerScreen(
                                uiState = PLAYING,
                                position = { null },
                                onBack = {},
                                onSeekChange = {},
                                onSeekFinished = {},
                                onSeekCancelled = {},
                                onShuffleClick = {},
                                onPreviousClick = {},
                                onPlayPauseClick = {},
                                onNextClick = {},
                                onRepeatClick = {},
                                onOptionsClick = {},
                                onDismissOptions = {},
                                onAddToPlaylistClick = {},
                                onAlbumClick = {},
                                onArtistClick = {},
                            )
                        }
                    }
                }
            }
        }
        composeTestRule.runOnIdle { userMessageHostState.show(MESSAGE) }
    }

    private fun assertTheMessageLeavesEveryTargetFree() {
        val message = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val slider = SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
        val targets = composeTestRule.onAllNodes(hasClickAction() or slider)
            .fetchSemanticsNodes()
            .map { it.boundsInRoot }
        assertTrue("${targets.size}", targets.size >= 10)
        targets.forEach { assertTrue("$message over $it", !message.overlaps(it)) }
    }

    @Test
    @Config(qualifiers = "pt-rBR-w400dp-h800dp-mdpi")
    fun portrait_messageSitsOnTheCover_andLeavesEveryTargetFree() {
        setPlayer()

        assertTheMessageLeavesEveryTargetFree()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w800dp-h400dp-land-mdpi")
    fun landscape_messageSitsOnTheCover_andLeavesEveryTargetFree() {
        setPlayer()

        assertTheMessageLeavesEveryTargetFree()
    }

    private fun Rect.overlaps(other: Rect) =
        left < other.right && other.left < right && top < other.bottom && other.top < bottom

    private companion object {
        const val MESSAGE = "Música adicionada à playlist"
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
    }
}
