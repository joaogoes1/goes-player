package com.goesplayer.presentation

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.distinctUntilChanged
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.data.model.Music
import com.goesplayer.data.repository.MusicRepository
import com.goesplayer.playback.impl.toMediaId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class PlayerViewState {
    data object None : PlayerViewState()
    data object Error : PlayerViewState()
    data object Loading : PlayerViewState()
    data class Success(
        val songName: String,
        val artist: String,
        val album: Uri?,
        val durationInMs: Long,
        val isPlaying: Boolean,
        val isShuffleEnabled: Boolean,
        val repeatMode: @Player.RepeatMode Int,
    ) : PlayerViewState()
}

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    @param:Dispatcher(GoesDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    var controller: MediaController? = null
    val songList: MutableLiveData<List<Music>> = MutableLiveData()
    private val _playerViewState: MutableLiveData<PlayerViewState> =
        MutableLiveData(PlayerViewState.None)
    val playerViewState: LiveData<PlayerViewState>
        get() = _playerViewState.distinctUntilChanged()

    fun loadSongs() {
        viewModelScope.launch(ioDispatcher) {
            songList.postValue(musicRepository.loadSongs())
        }
    }

    fun playSong(music: Music) {
        controller?.apply {
            if (mediaMetadata.title == music.title && mediaMetadata.artist == music.artist) {
                return@apply
            }
            setMediaItem(music.toMediaItem())
            prepare()
            play()
        }
    }

    fun playOrPause() {
        controller?.let { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                controller.play()
            }
        }
    }

    fun playMusicList(list: List<Music>) {
        controller?.apply {
            clearMediaItems()
            addMediaItems(
                list.map { it.toMediaItem() }
            )
            skipToNext()
            prepare()
            play()
        }
    }

    fun changeShuffleState() {
        controller?.apply {
            shuffleModeEnabled = !shuffleModeEnabled
        }
    }

    fun changeRepeatState() {
        controller?.apply {
            repeatMode = when (repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_OFF
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun skipToPrevious() {
        controller?.seekToPrevious()
    }

    fun skipToNext() {
        controller?.seekToNext()
    }

    fun updatePlayerStatus(viewState: PlayerViewState) {
        _playerViewState.postValue(viewState)
    }

    fun changeProgress(position: Long) {
        controller?.seekTo(position)
    }

    fun getPosition(): Long = controller?.contentPosition ?: 0
}

private fun Music.toMediaItem() =
    MediaItem
        .Builder()
        .setMediaId(id.toMediaId())
        .build()
