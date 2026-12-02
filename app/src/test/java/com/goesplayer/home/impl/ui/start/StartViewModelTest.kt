package com.goesplayer.home.impl.ui.start

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.FakeLibrarySynchronizer
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StartViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()
    private val library = FakeLibraryRepository()
    private val synchronizer = FakeLibrarySynchronizer()
    private val playlists = FakePlaylistRepository(library)
    private val viewModel by lazy { StartViewModel(controller, library, synchronizer, playlists) }

    private val mascara =
        song(7, title = "Máscara", artist = "Pitty", album = "Admirável Chip Novo", durationMs = 200_000)

    private fun nowPlaying(id: Long = 7, title: String = "Máscara") =
        NowPlaying(SongId(id), title, "Pitty", "content://media/$id")

    private fun TestScope.startWithSongs() {
        library.songs.value = listOf(mascara, song(8))
        collectInBackground(viewModel.uiState)
    }

    private fun loaded() = viewModel.uiState.value as StartUiState.Loaded

    private fun status() = loaded().continueListening?.status

    @Test
    fun beforeTheLibraryIsKnown_isLoading() = runTest {
        collectInBackground(viewModel.uiState)

        assertEquals(StartUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun syncWithoutSongs_isAnEmptyLibrary() = runTest {
        collectInBackground(viewModel.uiState)

        synchronizer.setStatus(LibrarySyncStatus(lastResult = LibrarySyncResult.NoSongs))

        assertEquals(StartUiState.EmptyLibrary, viewModel.uiState.value)
    }

    @Test
    fun emptyLibrary_staysEmptyWhileSyncingAgain() = runTest {
        collectInBackground(viewModel.uiState)
        synchronizer.setStatus(LibrarySyncStatus(lastResult = LibrarySyncResult.Unavailable))

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true))

        assertEquals(StartUiState.EmptyLibrary, viewModel.uiState.value)
    }

    @Test
    fun songsFoundAfterAnEmptyLibrary_loads() = runTest {
        collectInBackground(viewModel.uiState)
        synchronizer.setStatus(LibrarySyncStatus(lastResult = LibrarySyncResult.NoSongs))
        advanceTimeBy(1_501)

        library.songs.value = listOf(mascara)

        assertEquals(StartUiState.Loaded(continueListening = null, playlists = emptyList()), viewModel.uiState.value)
    }

    @Test
    fun withoutAQueue_waitsForARestoredOneBeforeLoading() = runTest {
        startWithSongs()

        advanceTimeBy(1_499)
        assertEquals(StartUiState.Loading, viewModel.uiState.value)

        advanceTimeBy(2)
        assertEquals(StartUiState.Loaded(continueListening = null, playlists = emptyList()), viewModel.uiState.value)
    }

    @Test
    fun queueRestoredDuringTheWait_loadsStraightWithIt() = runTest {
        startWithSongs()
        val states = mutableListOf<StartUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { states += it } }

        advanceTimeBy(500)
        controller.setState(PlayerState(nowPlaying = nowPlaying(), durationMs = 0))
        advanceTimeBy(1_500)

        assertEquals(StartUiState.Loading, states.first())
        assertTrue(states.drop(1).all { it is StartUiState.Loaded && it.continueListening != null })
    }

    @Test
    fun queueAlreadyThere_loadsWithoutWaiting() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = true))

        startWithSongs()

        assertEquals(
            ContinueListening(
                title = "Máscara",
                artist = "Pitty",
                album = "Admirável Chip Novo",
                artworkUri = "content://media/7",
                status = ListeningStatus.Playing,
            ),
            loaded().continueListening,
        )
    }

    @Test
    fun paused_saysWhereItStopped_withTheLibraryDurationWhileThePlayerHasNone() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = false, durationMs = 0))
        controller.setPosition(84_400)

        startWithSongs()

        assertEquals(ListeningStatus.Paused(positionMs = 84_000, durationMs = 200_000), status())
    }

    @Test
    fun paused_prefersThePlayerDuration() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = false, durationMs = 222_000))
        controller.setPosition(1_000)

        startWithSongs()

        assertEquals(ListeningStatus.Paused(positionMs = 1_000, durationMs = 222_000), status())
    }

    @Test
    fun songMissingFromTheLibrary_hasNoAlbumNorDuration() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(id = 99, title = "Sumida"), isPlaying = false))
        controller.setPosition(5_000)

        startWithSongs()

        val continueListening = loaded().continueListening
        assertEquals("Sumida", continueListening?.title)
        assertEquals(null, continueListening?.album)
        assertEquals(ListeningStatus.Paused(positionMs = 5_000, durationMs = 0), continueListening?.status)
    }

    @Test
    fun seekWhilePaused_updatesWhereItStopped() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = false))
        startWithSongs()

        controller.setPosition(30_000)

        assertEquals(ListeningStatus.Paused(positionMs = 30_000, durationMs = 200_000), status())
    }

    @Test
    fun whilePlaying_doesNotFollowThePosition() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = true))
        startWithSongs()
        val states = mutableListOf<StartUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { states += it } }

        repeat(5) { controller.setPosition(it * 1_000L) }

        assertEquals(1, states.size)
        assertEquals(0, controller.positionCollectors)
    }

    @Test
    fun whilePaused_positionsWithinTheSameSecond_doNotEmit() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = false))
        controller.setPosition(10_000)
        startWithSongs()
        val states = mutableListOf<StartUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { states += it } }

        listOf(10_200L, 10_400L, 10_999L).forEach(controller::setPosition)

        assertEquals(1, states.size)
    }

    @Test
    fun pausingAndResuming_switchesTheStatus() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = true))
        controller.setPosition(42_000)
        startWithSongs()

        viewModel.togglePlayPause()
        assertEquals(ListeningStatus.Paused(positionMs = 42_000, durationMs = 200_000), status())

        viewModel.togglePlayPause()
        assertEquals(ListeningStatus.Playing, status())
    }

    @Test
    fun anotherSong_replacesTheCard() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = true))
        startWithSongs()

        controller.setState(PlayerState(nowPlaying = nowPlaying(id = 8, title = "Song 8"), isPlaying = true))

        assertEquals("Song 8", loaded().continueListening?.title)
        assertEquals("Album", loaded().continueListening?.album)
    }

    @Test
    fun queueCleared_hidesTheCardAtOnce() = runTest {
        controller.setState(PlayerState(nowPlaying = nowPlaying(), isPlaying = true))
        startWithSongs()

        controller.setState(PlayerState())

        assertEquals(null, loaded().continueListening)
    }

    @Test
    fun playlists_areTheFirstTen() = runTest {
        playlists.playlists.value = (1L..12L).map { Playlist(PlaylistId(it), "Playlist $it", songCount = 0) }
        startWithSongs()
        advanceTimeBy(1_501)

        assertEquals((1L..10L).map { PlaylistId(it) }, loaded().playlists.map { it.id })
    }

    @Test
    fun playlists_followTheRepository() = runTest {
        startWithSongs()
        advanceTimeBy(1_501)

        playlists.createPlaylist("Domingo")

        assertEquals(listOf("Domingo"), loaded().playlists.map { it.name })
    }

    @Test
    fun playAllShuffled_ignoresTapsWhileReadingTheLibrary() = runTest {
        startWithSongs()
        val gate = CompletableDeferred<Unit>()
        library.allSongsGate = gate

        viewModel.playAllShuffled()
        viewModel.playAllShuffled()
        gate.complete(Unit)

        assertEquals(1, controller.playShuffledCalls.size)

        viewModel.playAllShuffled()

        assertEquals(2, controller.playShuffledCalls.size)
    }

    @Test
    fun playAllShuffled_shufflesTheWholeLibrary() = runTest {
        startWithSongs()

        viewModel.playAllShuffled()

        assertEquals(listOf(listOf(SongId(7), SongId(8))), controller.playShuffledCalls)
    }
}
