package com.goesplayer.library.impl.ui.songs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SongsViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val optionsSongId = MutableStateFlow<SongId?>(null)

    val uiState: StateFlow<SongsUiState> = combine(
        libraryRepository.observeSongs(),
        optionsSongId,
    ) { songs, optionsSongId ->
        SongsUiState.Loaded(
            songs = songs,
            optionsSong = songs.firstOrNull { it.id == optionsSongId },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SongsUiState.Loading)

    fun play(songId: SongId) {
        if (playbackController.state.value.nowPlaying?.songId == songId) return
        val songs = (uiState.value as? SongsUiState.Loaded)?.songs ?: return
        val queue = songs.map { it.id }
        val startIndex = queue.indexOf(songId)
        if (startIndex < 0) return
        playbackController.play(queue, startIndex)
    }

    fun openOptions(songId: SongId) {
        optionsSongId.value = songId
    }

    fun dismissOptions() {
        optionsSongId.value = null
    }
}
