package com.goesplayer.core.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.goesplayer.core.designsystem.R

@Composable
fun PlayPauseButtonIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onPrimary,
) {
    if (isPlaying)
        Icon(
            Icons.Filled.Pause,
            contentDescription = stringResource(R.string.pause_button_content_description),
            modifier = modifier,
            tint = tint,
        )
    else
        Icon(
            Icons.Filled.PlayArrow,
            contentDescription = stringResource(R.string.play_button_content_description),
            modifier = modifier,
            tint = tint,
        )
}