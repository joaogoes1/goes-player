package com.goesplayer.playback.impl.ui.player

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.playback.RepeatMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h400dp-land-mdpi")
class PlayerScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun bounds(descriptionId: Int) = composeTestRule
        .onNodeWithContentDescription(composeTestRule.activity.getString(descriptionId))
        .getUnclippedBoundsInRoot()

    @Test
    fun content_staysInsideTheInsets() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 24, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(400, 0, 0, 0))
            .build()
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                AppTheme {
                    PlayerScreen(
                        uiState = PlayerUiState.Playing(
                            title = "Test music",
                            artist = "Pitty",
                            artworkUri = null,
                            durationMs = 180_000,
                            positionMs = 0,
                            isPlaying = true,
                            shuffleEnabled = false,
                            repeatMode = RepeatMode.Off,
                        ),
                        onBack = {},
                        onSeekChange = {},
                        onSeekFinished = {},
                        onShuffleClick = {},
                        onPreviousClick = {},
                        onPlayPauseClick = {},
                        onNextClick = {},
                        onRepeatClick = {},
                    )
                }
            }
        }

        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        assertTrue(bounds(R.string.back_button_content_description).top >= 24.dp)
        assertTrue(bounds(R.string.shuffle_button_content_description).left >= 400.dp)
        assertTrue(bounds(R.string.repeat_button_content_description).bottom <= root.bottom - 48.dp)
    }
}
