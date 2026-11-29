package com.goesplayer.presentation

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.data.mapper.toMusic
import com.goesplayer.data.model.Music
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.impl.data.LibrarySync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    private val librarySync: LibrarySync,
) : ViewModel() {

    val songList: MutableLiveData<List<Music>> = MutableLiveData()

    init {
        viewModelScope.launch {
            libraryRepository.observeSongs().collect { songs ->
                songList.value = songs.map { it.toMusic() }
            }
        }
    }

    fun loadSongs() = librarySync.requestSync()
}
