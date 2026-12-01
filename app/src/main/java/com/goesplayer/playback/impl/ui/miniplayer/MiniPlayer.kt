package com.goesplayer.playback.impl.ui.miniplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.presentation.components.AlbumImage
import com.goesplayer.presentation.components.PlayPauseButtonIcon

@Composable
fun MiniPlayerRoute(
    onOpenPlayer: () -> Unit,
    viewModel: MiniPlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MiniPlayer(
        uiState = uiState,
        onClick = onOpenPlayer,
        onPreviousClick = viewModel::skipToPrevious,
        onPlayPauseClick = viewModel::togglePlayPause,
        onNextClick = viewModel::skipToNext,
    )
}

@Composable
fun MiniPlayer(
    uiState: MiniPlayerUiState,
    onClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
) {
    if (uiState is MiniPlayerUiState.Showing) {
        val artworkUri = remember(uiState.artworkUri) { uiState.artworkUri?.toUri() }
        Box(
            modifier = Modifier
                .testTag("mini_player")
                .clip(shape = RoundedCornerShape(16.dp, 16.dp, 0.dp, 0.dp))
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier.windowInsetsPadding(
                    ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                )
            ) {
                AlbumImage(
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 2.dp, start = 4.dp, end = 0.dp)
                        .size(48.dp)
                        .clip(shape = RoundedCornerShape(12.dp)),
                    albumUri = artworkUri,
                )
                Spacer(
                    Modifier
                        .width(8.dp)
                        .align(Alignment.CenterVertically)
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .weight(1f)
                ) {
                    Text(
                        uiState.title,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        uiState.artist ?: stringResource(R.string.unknown_artist),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(
                    onClick = onPreviousClick,
                    modifier = Modifier
                        .height(30.dp)
                        .align(Alignment.CenterVertically),
                ) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = stringResource(
                            R.string.skip_previous_button_content_description
                        ),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier
                        .height(30.dp)
                        .align(Alignment.CenterVertically)
                ) {
                    PlayPauseButtonIcon(
                        uiState.isPlaying,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onNextClick,
                    modifier = Modifier
                        .height(30.dp)
                        .align(Alignment.CenterVertically),
                ) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = stringResource(
                            R.string.skip_next_button_content_description
                        ),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
