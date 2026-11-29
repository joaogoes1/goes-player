package com.goesplayer.presentation.home

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.data.datasource.LocalDataSource
import com.goesplayer.data.repository.PlaylistRepository
import com.goesplayer.database.AppDatabase
import com.goesplayer.library.SongId
import com.goesplayer.library.songIds
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelTest {

    private lateinit var database: AppDatabase
    private val controller = FakePlaybackController()
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        viewModel = HomeViewModel(PlaylistRepository(LocalDataSource(database.musicDao(), database.playlistDao())), controller, dispatcher)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun playSongs_playsTheListFromTheClickedSong() {
        viewModel.playSongs(songIds(3, 1, 2), startIndex = 1)

        assertEquals(listOf(PlayCall(songIds(3, 1, 2), 1)), controller.playCalls)
    }

    @Test
    fun playSongs_onTheSongAlreadyPlaying_keepsTheQueue() {
        controller.setState(PlayerState(nowPlaying = NowPlaying(SongId(1), "Song", "Artist", null)))

        viewModel.playSongs(songIds(3, 1, 2), startIndex = 1)

        assertEquals(emptyList<PlayCall>(), controller.playCalls)
    }

    @Test
    fun miniPlayerControls_reachTheController() {
        viewModel.skipToNext()
        viewModel.skipToPrevious()
        viewModel.togglePlayPause()

        assertEquals(1, controller.skipToNextCount)
        assertEquals(1, controller.skipToPreviousCount)
        assertEquals(true, controller.state.value.isPlaying)
    }
}
