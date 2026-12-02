package com.goesplayer.playback.impl.ui.skipped

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.goesplayer.playback.impl.R
import com.goesplayer.core.designsystem.component.UserMessageHostState

@Composable
fun SkippedSongNotice(
    userMessageHostState: UserMessageHostState,
    viewModel: SkippedSongNoticeViewModel = hiltViewModel(),
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resources = LocalResources.current
    LaunchedEffect(viewModel, lifecycle, userMessageHostState) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.skippedSongs.collect { song ->
                val text = if (song.title.isBlank()) {
                    resources.getString(R.string.skipped_untitled_song_message)
                } else {
                    resources.getString(R.string.skipped_song_message, song.title)
                }
                userMessageHostState.show(text)
            }
        }
    }
}
