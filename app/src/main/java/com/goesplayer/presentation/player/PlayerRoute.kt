package com.goesplayer.presentation.player

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun PlayerRoute(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
) {
    PlayerScreen(
        repeatAction = viewModel::cycleRepeatMode,
        skipPreviousAction = viewModel::skipToPrevious,
        playPauseAction = viewModel::togglePlayPause,
        skipNextAction = viewModel::skipToNext,
        shuffleAction = viewModel::toggleShuffle,
        position = viewModel.position,
        changeProgressAction = viewModel::seekTo,
        playerViewState = viewModel.uiState.collectAsStateWithLifecycle(),
        onBack = onBack,
    )
}
