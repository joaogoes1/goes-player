package com.goesplayer.playback.impl.ui.skipped

import androidx.lifecycle.ViewModel
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.SkippedSong
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class SkippedSongNoticeViewModel @Inject constructor(
    playbackController: PlaybackController,
) : ViewModel() {

    val skippedSongs: Flow<SkippedSong> = playbackController.skippedSongs
}
