package com.goesplayer.presentation.musiclist

import androidx.lifecycle.ViewModel
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MusicListViewModel @Inject constructor(
    private val playbackController: PlaybackController,
) : ViewModel() {

    fun play(queue: List<SongId>, startIndex: Int) = playbackController.play(queue, startIndex)
}
