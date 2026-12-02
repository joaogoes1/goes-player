package com.goesplayer.playback.impl.ui.player

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlaybackError
import com.goesplayer.playback.PlayerState
import com.goesplayer.playback.RepeatMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()
    private val library = GatedLibrary()
    private val viewModel by lazy { PlayerViewModel(controller, library) }

    private val song = NowPlaying(SongId(7), "Song", "Artist", "content://media/7")

    private fun play(isPlaying: Boolean = true) {
        controller.setState(
            PlayerState(
                nowPlaying = song,
                isPlaying = isPlaying,
                durationMs = 30_000,
                shuffleEnabled = true,
                repeatMode = RepeatMode.All,
            )
        )
    }

    private fun TestScope.collect() {
        collectInBackground(viewModel.uiState)
        collectInBackground(viewModel.position)
    }

    private fun positionMs(): Long = viewModel.position.value?.positionMs ?: -1

    private fun spokenMs(): Long = viewModel.position.value?.spokenPositionMs ?: -1

    private fun skipTo(id: Long, durationMs: Long = 30_000) = controller.setState(
        controller.state.value.copy(nowPlaying = song.copy(songId = SongId(id)), durationMs = durationMs)
    )

    private fun playing() = viewModel.uiState.value as PlayerUiState.Playing

    @Test
    fun nothingPlaying_staysLoading() = runTest {
        collect()

        assertEquals(PlayerUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun currentSong_isPlayingWithItsPosition() = runTest {
        collect()

        play()
        controller.setPosition(4_000)

        assertEquals(
            PlayerUiState.Playing(
                songId = SongId(7),
                title = "Song",
                artist = "Artist",
                artistId = null,
                album = null,
                albumId = null,
                artworkUri = "content://media/7",
                durationMs = 30_000,
                isPlaying = true,
                shuffleEnabled = true,
                repeatMode = RepeatMode.All,
            ),
            viewModel.uiState.value,
        )
        assertEquals(4_000, positionMs())
    }

    @Test
    fun queueCleared_whilePlaying_isEmpty() = runTest {
        collect()
        play()

        controller.setState(PlayerState())
        advanceTimeBy(1_499)
        assertEquals("Song", playing().title)
        advanceTimeBy(2)

        assertEquals(PlayerUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun queueBrieflyEmpty_whileItIsRestored_keepsTheSong() = runTest {
        collect()
        play()
        controller.setPosition(4_000)

        controller.setState(PlayerState())
        controller.setPosition(0)
        advanceTimeBy(1_000)
        play()
        advanceTimeBy(1_000)

        assertEquals("Song", playing().title)
        assertEquals(4_000, positionMs())
    }

    @Test
    fun dragging_keepsTheFingerPositionWhileThePlayerMoves() = runTest {
        collect()
        play()
        controller.setPosition(4_000)

        viewModel.onSeekChange(20_000)
        controller.setPosition(4_200)

        assertEquals(20_000, positionMs())
        assertEquals(4_200, controller.currentPosition)
    }

    @Test
    fun releasing_seeksAndFollowsThePlayerAgain() = runTest {
        collect()
        play()
        viewModel.onSeekChange(20_000)

        viewModel.onSeekFinished()

        assertEquals(20_000, controller.currentPosition)
        assertEquals(20_000, positionMs())
        controller.setPosition(20_200)
        assertEquals(20_200, positionMs())
    }

    @Test
    fun afterReleasing_aStalePosition_doesNotMoveTheThumbBack() = runTest {
        collect()
        play()
        controller.setPosition(4_000)
        controller.appliesSeeks = false
        viewModel.onSeekChange(20_000)

        viewModel.onSeekFinished()
        controller.setPosition(4_200)

        assertEquals(listOf(20_000L), controller.seekCalls)
        assertEquals(20_000, positionMs())
        controller.setPosition(20_100)
        controller.setPosition(20_300)
        assertEquals(20_300, positionMs())
    }

    @Test
    fun afterReleasing_anotherSong_followsThePlayer() = runTest {
        collect()
        play()
        controller.appliesSeeks = false
        viewModel.onSeekChange(29_900)
        viewModel.onSeekFinished()

        controller.setState(controller.state.value.copy(nowPlaying = song.copy(songId = SongId(8))))
        controller.setPosition(100)

        assertEquals(100, positionMs())
    }

    @Test
    fun cancelledDrag_followsThePlayerAgain() = runTest {
        collect()
        play()
        viewModel.onSeekChange(20_000)

        viewModel.onSeekCancelled()
        controller.setPosition(4_000)

        assertEquals(4_000, positionMs())
        assertEquals(emptyList<Long>(), controller.seekCalls)
    }

    @Test
    fun releasing_withoutDragging_doesNotSeek() = runTest {
        collect()
        play()
        controller.setPosition(4_000)

        viewModel.onSeekFinished()

        assertEquals(4_000, controller.currentPosition)
    }

    @Test
    fun controls_reachTheController() = runTest {
        collect()
        play(isPlaying = false)

        viewModel.togglePlayPause()
        viewModel.toggleShuffle()
        viewModel.cycleRepeatMode()
        viewModel.skipToNext()
        viewModel.skipToPrevious()

        assertEquals(true, playing().isPlaying)
        assertEquals(false, playing().shuffleEnabled)
        assertEquals(RepeatMode.Off, playing().repeatMode)
        assertEquals(1, controller.skipToNextCount)
        assertEquals(1, controller.skipToPreviousCount)
    }

    @Test
    fun playbackError_isShownWithASkip_whenThereIsANextSong() = runTest {
        collect()
        play(isPlaying = false)

        controller.setState(controller.state.value.copy(error = PlaybackError.FileUnavailable, hasNext = true))

        assertEquals(PlayerSongError(PlaybackError.FileUnavailable, canSkipToNext = true), playing().error)
    }

    @Test
    fun playbackError_onTheLastSong_hasNoSkip() = runTest {
        collect()
        play(isPlaying = false)

        controller.setState(controller.state.value.copy(error = PlaybackError.UnsupportedFormat, hasNext = false))

        assertEquals(PlayerSongError(PlaybackError.UnsupportedFormat, canSkipToNext = false), playing().error)
    }

    @Test
    fun playbackError_goesAway_whenThePlayerRecovers() = runTest {
        collect()
        play(isPlaying = false)
        controller.setState(controller.state.value.copy(error = PlaybackError.Other, hasNext = true))

        viewModel.skipToNext()
        controller.setState(controller.state.value.copy(nowPlaying = song.copy(songId = SongId(8)), error = null))

        assertEquals(1, controller.skipToNextCount)
        assertEquals(SongId(8), playing().songId)
        assertNull(playing().error)
    }

    @Test
    fun opening_withASongPlaying_neverLoads() {
        play()

        assertEquals(SongId(7), playing().songId)
        assertEquals(30_000, playing().durationMs)
    }

    @Test
    fun opening_withASongPlaying_thenClearingTheQueue_isEmpty() = runTest {
        play()
        viewModel
        controller.setState(PlayerState())

        collect()
        advanceTimeBy(1_501)

        assertEquals(PlayerUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun uiState_doesNotWaitForThePosition_norForTheLibrary() = runTest {
        library.gates[SongId(7)] = CompletableDeferred()
        collectInBackground(viewModel.uiState)

        play()

        assertEquals("Song", playing().title)
        assertEquals(0, controller.positionCollectors)
    }

    @Test
    fun uiState_doesNotChangeWithThePosition() = runTest {
        val states = mutableListOf<PlayerUiState>()
        play()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.toList(states) }
        collect()
        val before = states.size

        controller.setPosition(4_000)
        controller.setPosition(4_200)

        assertEquals(before, states.size)
    }

    @Test
    fun position_isReadOnlyWhileCollected() = runTest {
        play()
        val collecting = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.position.collect()
        }
        assertEquals(1, controller.positionCollectors)

        collecting.cancel()
        runCurrent()

        assertEquals(0, controller.positionCollectors)
    }

    @Test
    fun position_staysInsideTheDuration() = runTest {
        collect()
        play()

        controller.setPosition(31_000)
        assertEquals(30_000, positionMs())

        controller.setPosition(-1)
        assertEquals(0, positionMs())
    }

    @Test
    fun unpreparedPlayer_usesTheDurationOfTheLibrary() = runTest {
        library.songs.value = listOf(song(7, durationMs = 222_000))
        collect()
        play()

        controller.setState(controller.state.value.copy(durationMs = 0))
        controller.setPosition(100_000)

        assertEquals(222_000, playing().durationMs)
        assertEquals(100_000, positionMs())
    }

    @Test
    fun unpreparedPlayer_doesNotUseTheDurationOfThePreviousSong() = runTest {
        library.songs.value = listOf(song(7, durationMs = 222_000), song(8, durationMs = 100_000))
        library.gates[SongId(8)] = CompletableDeferred()
        collect()
        play()

        controller.setState(controller.state.value.copy(nowPlaying = song.copy(songId = SongId(8)), durationMs = 0))
        assertEquals(0, playing().durationMs)

        library.gates.getValue(SongId(8)).complete(Unit)
        assertEquals(100_000, playing().durationMs)
    }

    @Test
    fun songInTheLibrary_hasItsAlbumAndArtist() = runTest {
        library.songs.value = listOf(song(7, album = "Horizonte").copy(albumId = AlbumId(2), artistId = ArtistId(3)))
        collect()

        play()

        assertEquals("Horizonte", playing().album)
        assertEquals(AlbumId(2), playing().albumId)
        assertEquals(ArtistId(3), playing().artistId)
    }

    @Test
    fun unknownAlbumAndArtist_haveNoLinks() = runTest {
        library.songs.value = listOf(song(7, artist = null, album = null))
        collect()

        play()

        assertEquals(null, playing().album)
        assertEquals(null, playing().albumId)
        assertEquals(null, playing().artistId)
    }

    @Test
    fun songRemovedFromTheLibrary_losesItsLinks_andKeepsPlaying() = runTest {
        library.songs.value = listOf(song(7))
        collect()
        play()

        library.songs.value = emptyList()

        assertEquals("Song", playing().title)
        assertEquals(null, playing().album)
        assertEquals(null, playing().albumId)
        assertEquals(null, playing().artistId)
    }

    @Test
    fun changingSongs_keepsTheAlbumOnScreen_withoutItsLinks_untilTheNextOneArrives() = runTest {
        library.songs.value = listOf(
            song(7, album = "First"),
            song(8, album = "Second").copy(albumId = AlbumId(2), artistId = ArtistId(3)),
        )
        library.gates[SongId(8)] = CompletableDeferred()
        collect()
        play()

        controller.setState(controller.state.value.copy(nowPlaying = song.copy(songId = SongId(8), title = "Next")))
        assertEquals("Next", playing().title)
        assertEquals("First", playing().album)
        assertEquals(null, playing().albumId)
        assertEquals(null, playing().artistId)

        library.gates.getValue(SongId(8)).complete(Unit)
        assertEquals("Second", playing().album)
        assertEquals(AlbumId(2), playing().albumId)
        assertEquals(ArtistId(3), playing().artistId)
    }

    @Test
    fun comingBackAfterAWhile_keepsTheAlbumOnScreen() = runTest {
        library.songs.value = listOf(song(7, album = "Horizonte"))
        play()
        val collecting = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        collecting.cancel()
        advanceTimeBy(10_000)
        library.gates[SongId(7)] = CompletableDeferred()

        collect()

        assertEquals("Horizonte", playing().album)
    }

    @Test
    fun options_showTheCurrentSong() = runTest {
        library.songs.value = listOf(song(7, album = "Horizonte").copy(albumId = AlbumId(2), artistId = ArtistId(3)))
        collect()
        play()
        assertEquals(null, playing().options)

        viewModel.openOptions()

        assertEquals(
            PlayerSongOptions(
                songId = SongId(7),
                title = "Song",
                artist = "Artist",
                artistId = ArtistId(3),
                album = "Horizonte",
                albumId = AlbumId(2),
                artworkUri = "content://media/7",
            ),
            playing().options,
        )
    }

    @Test
    fun options_ofASongGoneFromTheLibrary_haveNoLinks() = runTest {
        collect()
        play()

        viewModel.openOptions()

        assertEquals(SongId(7), playing().options?.songId)
        assertEquals(null, playing().options?.albumId)
        assertEquals(null, playing().options?.artistId)
    }

    @Test
    fun options_ofUnknownAlbumAndArtist_haveNoLinks() = runTest {
        library.songs.value = listOf(song(7, artist = null, album = null))
        collect()
        play()

        viewModel.openOptions()

        assertEquals(null, playing().options?.albumId)
        assertEquals(null, playing().options?.artistId)
    }

    @Test
    fun options_stayOnTheirSong_whenThePlayerSkips() = runTest {
        library.songs.value = listOf(song(7), song(8))
        collect()
        play()
        viewModel.openOptions()

        controller.setState(controller.state.value.copy(nowPlaying = song.copy(songId = SongId(8), title = "Next")))

        assertEquals(SongId(8), playing().songId)
        assertEquals(SongId(7), playing().options?.songId)
        assertEquals("Song", playing().options?.title)
    }

    @Test
    fun dismissingTheOptions_closesThem() = runTest {
        collect()
        play()
        viewModel.openOptions()

        viewModel.dismissOptions()

        assertEquals(null, playing().options)
    }

    @Test
    fun clearingTheQueue_closesTheOptions_forGood() = runTest {
        collect()
        play()
        viewModel.openOptions()

        controller.setState(PlayerState())
        advanceTimeBy(1_501)
        play()

        assertEquals(null, playing().options)
    }

    @Test
    fun repeatMode_goesThroughTheThreeModes() = runTest {
        collect()
        play()

        val modes = List(3) {
            viewModel.cycleRepeatMode()
            playing().repeatMode
        }

        assertEquals(RepeatMode.entries.toSet(), modes.toSet())
        assertEquals(RepeatMode.All, modes.last())
    }

    @Test
    fun dragStartedOnASong_isNotAppliedToTheNextOne() = runTest {
        collect()
        play()
        viewModel.onSeekChange(25_000)

        skipTo(8, durationMs = 10_000)
        controller.setPosition(300)
        viewModel.onSeekChange(26_000)
        assertEquals(300, positionMs())
        viewModel.onSeekFinished()

        assertEquals(emptyList<Long>(), controller.seekCalls)
        assertEquals(300, positionMs())
        viewModel.onSeekChange(5_000)
        viewModel.onSeekFinished()
        assertEquals(listOf(5_000L), controller.seekCalls)
    }

    @Test
    fun releasing_beyondTheDuration_seeksToTheEnd() = runTest {
        collect()
        play()
        viewModel.onSeekChange(25_000)

        controller.setState(controller.state.value.copy(durationMs = 20_000))
        viewModel.onSeekFinished()

        assertEquals(listOf(20_000L), controller.seekCalls)
    }

    @Test
    fun releasing_withoutADuration_doesNotSeek() = runTest {
        collect()
        play()
        viewModel.onSeekChange(25_000)

        controller.setState(controller.state.value.copy(durationMs = 0))
        viewModel.onSeekFinished()

        assertEquals(emptyList<Long>(), controller.seekCalls)
        controller.setState(controller.state.value.copy(durationMs = 30_000))
        controller.setPosition(1_000)
        assertEquals(1_000, positionMs())
    }

    @Test
    fun aSeekNeverReached_isForgottenAfterASecond() = runTest {
        collect()
        play()
        controller.setPosition(4_000)
        controller.appliesSeeks = false
        viewModel.onSeekChange(20_000)
        viewModel.onSeekFinished()

        advanceTimeBy(999)
        assertEquals(20_000, positionMs())
        advanceTimeBy(2)

        assertEquals(4_000, positionMs())
    }

    @Test
    fun theSameSongRestarting_forgetsTheSeek() = runTest {
        collect()
        play()
        controller.setPosition(27_000)
        controller.appliesSeeks = false
        viewModel.onSeekChange(29_900)
        viewModel.onSeekFinished()

        controller.setPosition(27_200)
        assertEquals(29_900, positionMs())
        controller.setPosition(100)

        assertEquals(100, positionMs())
    }

    @Test
    fun aSkippedSong_startsAtZero_notAtThePositionOfThePreviousOne() = runTest {
        collect()
        play()
        controller.setPosition(20_000)

        skipTo(8)

        assertEquals(SongId(8), viewModel.position.value?.songId)
        assertEquals(0, positionMs())
        controller.setPosition(300)
        assertEquals(300, positionMs())
    }

    @Test
    fun position_belongsToTheSongItWasReadFrom() = runTest {
        collect()
        play()
        controller.setPosition(20_000)
        skipTo(8)
        controller.setPosition(0)

        skipTo(7)

        assertEquals(SongId(7), viewModel.position.value?.songId)
        assertEquals(0, positionMs())
    }

    @Test
    fun spokenPosition_changesEveryTenSecondsWhilePlaying() = runTest {
        collect()
        play()
        controller.setPosition(4_000)
        assertEquals(4_000, spokenMs())

        listOf(5_200L, 6_800L, 8_400L, 9_800L).forEach(controller::setPosition)
        assertEquals(9_800, positionMs())
        assertEquals(4_000, spokenMs())

        controller.setPosition(10_000)
        assertEquals(10_000, spokenMs())
    }

    @Test
    fun spokenPosition_followsSeeksPausesAndSongs_atOnce() = runTest {
        collect()
        play()
        controller.setPosition(4_000)

        viewModel.onSeekChange(6_000)
        assertEquals(6_000, spokenMs())
        viewModel.onSeekFinished()
        controller.setPosition(6_400)
        assertEquals(6_000, spokenMs())

        controller.setPosition(6_600)
        viewModel.togglePlayPause()
        assertEquals(6_600, spokenMs())

        viewModel.togglePlayPause()
        controller.setPosition(7_800)
        controller.setPosition(9_000)
        assertEquals(6_600, spokenMs())
        controller.setPosition(1_000)
        assertEquals(1_000, spokenMs())

        skipTo(8)
        assertEquals(0, spokenMs())
    }

    @Test
    fun spokenPosition_whilePaused_followsThePosition() = runTest {
        collect()
        play(isPlaying = false)

        controller.setPosition(4_000)
        controller.setPosition(5_000)

        assertEquals(5_000, spokenMs())
    }

    private class GatedLibrary(
        private val fake: FakeLibraryRepository = FakeLibraryRepository(),
    ) : LibraryRepository by fake {
        val songs get() = fake.songs
        val gates = mutableMapOf<SongId, CompletableDeferred<Unit>>()

        override fun observeSongs(ids: List<SongId>): Flow<List<Song>> =
            fake.observeSongs(ids).onStart { ids.forEach { gates[it]?.await() } }
    }
}
