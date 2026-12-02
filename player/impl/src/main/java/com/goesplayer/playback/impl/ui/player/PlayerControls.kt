package com.goesplayer.playback.impl.ui.player

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.goesplayer.playback.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.playback.RepeatMode
import com.goesplayer.core.designsystem.component.PlayPauseButtonIcon

@Composable
internal fun PlayerControls(
    song: PlayerUiState.Playing,
    onShuffleClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onRepeatClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth(),
    ) {
        if (maxWidth >= SINGLE_ROW_WIDTH) {
            ControlsRow {
                ShuffleButton(song.shuffleEnabled, onShuffleClick)
                PreviousButton(onPreviousClick)
                PlayPauseButton(song.isPlaying, onPlayPauseClick)
                NextButton(onNextClick)
                RepeatButton(song.repeatMode, onRepeatClick)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                ControlsRow {
                    PreviousButton(onPreviousClick)
                    PlayPauseButton(song.isPlaying, onPlayPauseClick)
                    NextButton(onNextClick)
                }
                ControlsRow {
                    ShuffleButton(song.shuffleEnabled, onShuffleClick)
                    RepeatButton(song.repeatMode, onRepeatClick)
                }
            }
        }
    }
}

@Composable
private fun ControlsRow(buttons: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        buttons()
    }
}

@Composable
private fun ShuffleButton(enabled: Boolean, onClick: () -> Unit) {
    val state = stringResource(if (enabled) R.string.player_mode_on else R.string.player_mode_off)
    ModeIcon(
        icon = Icons.Filled.Shuffle,
        description = stringResource(R.string.shuffle_button_content_description),
        active = enabled,
        modifier = Modifier
            .clip(CircleShape)
            .toggleable(value = enabled, role = Role.Switch, onValueChange = { onClick() })
            .semantics { stateDescription = state },
    )
}

@Composable
private fun RepeatButton(mode: RepeatMode, onClick: () -> Unit) {
    val state = stringResource(mode.description)
    ModeIcon(
        icon = if (mode == RepeatMode.One) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
        description = stringResource(R.string.repeat_button_content_description),
        active = mode != RepeatMode.Off,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = state },
    )
}

@get:StringRes
private val RepeatMode.description: Int
    get() = when (this) {
        RepeatMode.Off -> R.string.player_mode_off
        RepeatMode.All -> R.string.player_repeat_all
        RepeatMode.One -> R.string.player_repeat_one
    }

@Composable
private fun ModeIcon(icon: ImageVector, description: String, active: Boolean, modifier: Modifier = Modifier) {
    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        modifier = modifier.size(48.dp),
    ) {
        Icon(icon, contentDescription = description, tint = color)
        Spacer(
            Modifier
                .size(4.dp)
                .background(if (active) color else Color.Transparent, CircleShape)
        )
    }
}

@Composable
private fun PreviousButton(onClick: () -> Unit) {
    SkipButton(Icons.Filled.SkipPrevious, R.string.skip_previous_button_content_description, onClick)
}

@Composable
private fun NextButton(onClick: () -> Unit) {
    SkipButton(Icons.Filled.SkipNext, R.string.skip_next_button_content_description, onClick)
}

@Composable
private fun SkipButton(icon: ImageVector, @StringRes description: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(56.dp)) {
        Icon(icon, contentDescription = stringResource(description), modifier = Modifier.size(36.dp))
    }
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit) {
    FilledIconButton(onClick = onClick, shape = CircleShape, modifier = Modifier.size(76.dp)) {
        PlayPauseButtonIcon(isPlaying, modifier = Modifier.size(40.dp))
    }
}

private val SINGLE_ROW_WIDTH = 284.dp
