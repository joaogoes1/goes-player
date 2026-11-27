package com.goesplayer.presentation

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.data.model.Music
import com.goesplayer.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    @param:Dispatcher(GoesDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    val songList: MutableLiveData<List<Music>> = MutableLiveData()

    fun loadSongs() {
        viewModelScope.launch(ioDispatcher) {
            songList.postValue(musicRepository.loadSongs())
        }
    }
}
