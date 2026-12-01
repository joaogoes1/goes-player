package com.goesplayer.playback.impl.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.playback.RepeatMode
import com.goesplayer.presentation.components.AlbumImage
import com.goesplayer.presentation.components.BackButton
import com.goesplayer.presentation.components.LoadingScreen
import com.goesplayer.presentation.components.PlayPauseButtonIcon

@Composable
fun PlayerRoute(
    onBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DisposableEffect(viewModel) {
        onDispose { viewModel.onSeekCancelled() }
    }
    if (uiState is PlayerUiState.Empty) {
        LaunchedEffect(Unit) { onBack() }
    }
    PlayerScreen(
        uiState = uiState,
        onBack = onBack,
        onSeekChange = viewModel::onSeekChange,
        onSeekFinished = viewModel::onSeekFinished,
        onShuffleClick = viewModel::toggleShuffle,
        onPreviousClick = viewModel::skipToPrevious,
        onPlayPauseClick = viewModel::togglePlayPause,
        onNextClick = viewModel::skipToNext,
        onRepeatClick = viewModel::cycleRepeatMode,
    )
}

@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    onBack: () -> Unit,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onShuffleClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onRepeatClick: () -> Unit,
) {
    when (uiState) {
        PlayerUiState.Loading,
        PlayerUiState.Empty -> LoadingScreen()

        is PlayerUiState.Playing -> {
            val artworkUri = remember(uiState.artworkUri) { uiState.artworkUri?.toUri() }
            Scaffold(topBar = {
                TopAppBar(
                    navigationIcon = { BackButton(onBack) },
                    title = { Text(stringResource(R.string.app_name)) },
                    colors = TopAppBarDefaults.topAppBarColors().copy(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            }) { innerPadding ->
                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                ) {
                    Box(
                        Modifier
                            .aspectRatio(1f)
                            .align(Alignment.CenterHorizontally)
                            .weight(1f)
                            .padding(horizontal = 24.dp)
                    ) {
                        AlbumImage(
                            modifier = Modifier.fillMaxSize(),
                            albumUri = artworkUri,
                        )
                    }
                    Text(
                        text = uiState.title,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = uiState.artist ?: stringResource(R.string.unknown_artist),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    PlayerSlider(
                        positionMs = uiState.positionMs,
                        durationMs = uiState.durationMs,
                        onSeekChange = onSeekChange,
                        onSeekFinished = onSeekFinished,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        IconButton(
                            onClick = onShuffleClick,
                            colors = IconButtonDefaults.iconButtonColors().copy(
                                containerColor = Color.Transparent,
                                contentColor = if (uiState.shuffleEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        ) {
                            Icon(
                                Icons.Filled.Shuffle,
                                contentDescription = stringResource(R.string.shuffle_button_content_description)
                            )
                        }
                        Row(modifier = Modifier.padding(bottom = 32.dp)) {
                            IconButton(
                                onClick = onPreviousClick,
                                colors = IconButtonDefaults.iconButtonColors().copy(
                                    containerColor = Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                )
                            ) {
                                Icon(
                                    Icons.Filled.SkipPrevious,
                                    contentDescription = stringResource(
                                        R.string.skip_previous_button_content_description
                                    )
                                )
                            }
                            IconButton(
                                onClick = onPlayPauseClick,
                                colors = IconButtonDefaults.iconButtonColors().copy(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                )
                            ) {
                                PlayPauseButtonIcon(uiState.isPlaying)
                            }
                            IconButton(
                                onClick = onNextClick,
                                colors = IconButtonDefaults.iconButtonColors().copy(
                                    containerColor = Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                )
                            ) {
                                Icon(
                                    Icons.Filled.SkipNext,
                                    contentDescription = stringResource(R.string.skip_next_button_content_description)
                                )
                            }
                        }
                        IconButton(
                            onClick = onRepeatClick,
                            colors = IconButtonDefaults.iconButtonColors().copy(
                                containerColor = Color.Transparent,
                                contentColor = if (uiState.repeatMode == RepeatMode.Off) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        ) {
                            Icon(
                                if (uiState.repeatMode == RepeatMode.One) Icons.Filled.RepeatOne
                                else Icons.Filled.Repeat,
                                contentDescription = stringResource(R.string.repeat_button_content_description)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerSlider(
    positionMs: Long,
    durationMs: Long,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
) {
    val sliderState = remember(durationMs) { SliderState(positionMs.toFloat(), 0, 0F..durationMs.toFloat()) }
    SideEffect { sliderState.value = positionMs.toFloat() }
    Slider(
        state = sliderState,
        onValueChange = { onSeekChange(it.toLong()) },
        onValueChangeFinished = onSeekFinished,
        modifier = Modifier.padding(16.dp),
        thumb = {
            Box(
                Modifier
                    .size(16.dp)
                    .background(
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(16.dp),
                    )
            )
        },
        track = { sliderState ->
            SliderDefaults.Track(
                modifier = Modifier.height(4.dp),
                sliderState = sliderState,
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp,
                colors = SliderDefaults.colors().copy(
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline,
                ),
            )
        },
    )
}
