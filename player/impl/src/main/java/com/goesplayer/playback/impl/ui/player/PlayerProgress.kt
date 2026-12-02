package com.goesplayer.playback.impl.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.goesplayer.playback.impl.R
import com.goesplayer.core.designsystem.component.formatDuration
import com.goesplayer.core.designsystem.component.spokenDuration
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
internal fun PlayerProgress(
    position: () -> PlayerPosition?,
    durationMs: Long,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onSeekCancelled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentPosition by rememberUpdatedState(position)
    val elapsedMs by remember { derivedStateOf { currentPosition()?.positionMs?.wholeSeconds() } }
    val spokenMs by remember { derivedStateOf { currentPosition()?.spokenPositionMs?.wholeSeconds() } }
    val currentOnSeekCancelled by rememberUpdatedState(onSeekCancelled)
    DisposableEffect(Unit) {
        onDispose { currentOnSeekCancelled() }
    }
    if (durationMs <= 0) {
        LaunchedEffect(Unit) { onSeekCancelled() }
    }
    Column(modifier = modifier.fillMaxWidth()) {
        PlayerSlider(
            positionMs = { currentPosition()?.positionMs },
            spokenPositionMs = spokenMs ?: 0,
            durationMs = durationMs,
            onSeekChange = onSeekChange,
            onSeekFinished = onSeekFinished,
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TimeText(
                timeMs = elapsedMs,
                description = spokenMs?.let {
                    stringResource(R.string.player_elapsed_content_description, spokenDuration(it))
                },
            )
            TimeText(
                timeMs = durationMs.takeIf { it > 0 },
                description = stringResource(R.string.player_duration_content_description, spokenDuration(durationMs)),
            )
        }
    }
}

@Composable
private fun PlayerSlider(
    positionMs: () -> Long?,
    spokenPositionMs: Long,
    durationMs: Long,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
) {
    val currentPositionMs by rememberUpdatedState(positionMs)
    val currentDurationMs by rememberUpdatedState(durationMs)
    val isKnown by remember { derivedStateOf { currentPositionMs() != null } }
    val sliderState = remember { SliderState((positionMs() ?: 0).fractionOf(durationMs)) }
    LaunchedEffect(sliderState) {
        snapshotFlow { (currentPositionMs() ?: 0).fractionOf(currentDurationMs) }.collect { sliderState.value = it }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val label = stringResource(R.string.player_position_content_description)
    val spokenPosition = stringResource(
        R.string.player_position_state,
        spokenDuration(spokenPositionMs),
        spokenDuration(durationMs),
    )
    val spokenFraction = spokenPositionMs.fractionOf(durationMs)
    Slider(
        state = sliderState,
        onValueChange = { onSeekChange(it.toMs(durationMs)) },
        onValueChangeFinished = onSeekFinished,
        enabled = durationMs > 0,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                stateDescription = spokenPosition
                progressBarRangeInfo = ProgressBarRangeInfo(spokenFraction, 0f..1f)
                if (durationMs > 0) {
                    setProgress { target ->
                        val step = target - spokenFraction
                        val fraction = if (abs(abs(step) - ACCESSIBILITY_STEP) < STEP_TOLERANCE) {
                            (currentPositionMs() ?: 0).fractionOf(durationMs) + step
                        } else {
                            target
                        }
                        onSeekChange(fraction.coerceIn(0f, 1f).toMs(durationMs))
                        onSeekFinished()
                        true
                    }
                }
            },
        thumb = { SliderThumb(visible = isKnown, focused = isFocused) },
        track = { SliderTrack(it) },
    )
}

@Composable
private fun SliderThumb(visible: Boolean, focused: Boolean) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.height(48.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(FocusRingSize)
                .then(
                    if (focused) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    } else {
                        Modifier
                    }
                )
                .padding(6.dp)
                .alpha(if (visible) 1f else 0f),
        ) {
            Box(
                Modifier
                    .size(20.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
    }
}

@Composable
private fun SliderTrack(state: SliderState) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.outline.copy(alpha = TRACK_ALPHA)
    SliderDefaults.Track(
        modifier = Modifier.height(4.dp),
        sliderState = state,
        drawStopIndicator = null,
        thumbTrackGapSize = 0.dp,
        colors = SliderDefaults.colors(
            activeTrackColor = activeColor,
            inactiveTrackColor = inactiveColor,
        ),
    )
}

@Composable
private fun TimeText(timeMs: Long?, description: String?) {
    Text(
        text = formatDuration(timeMs ?: 0),
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .alpha(if (timeMs == null) 0f else 1f)
            .clearAndSetSemantics { if (timeMs != null && description != null) contentDescription = description },
    )
}

private fun Long.wholeSeconds(): Long = this / SECOND_MS * SECOND_MS

private fun Float.toMs(durationMs: Long): Long = (toDouble() * durationMs).roundToLong()

private fun Long.fractionOf(durationMs: Long): Float =
    if (durationMs <= 0) 0f else (toDouble() / durationMs).toFloat().coerceIn(0f, 1f)

private val FocusRingSize = 32.dp
private const val ACCESSIBILITY_STEP = 0.05f
private const val STEP_TOLERANCE = 0.0001f
private const val SECOND_MS = 1_000L
private const val TRACK_ALPHA = 0.8f
