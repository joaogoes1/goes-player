package com.goesplayer.playback

import com.goesplayer.library.SongId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CurrentSongTest {

    private val controller = FakePlaybackController()

    @Test
    fun emitsOnlyWhenTheSongOrThePlaybackChanges() = runTest {
        val emissions = mutableListOf<CurrentSong?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.currentSong.toList(emissions) }
        val playing = PlayerState(NowPlaying(SongId(1), "Song", "Artist", null), isPlaying = true)

        controller.setState(playing)
        controller.setState(playing.copy(durationMs = 30_000))
        controller.toggleShuffle()
        controller.cycleRepeatMode()
        controller.setPosition(1_000)
        controller.togglePlayPause()
        controller.setState(PlayerState())

        assertEquals(
            listOf(null, CurrentSong(SongId(1), isPlaying = true), CurrentSong(SongId(1), isPlaying = false), null),
            emissions,
        )
        assertEquals(0, controller.positionCollections)
    }
}
