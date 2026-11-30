package com.goesplayer.presentation.home

import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val controller = FakePlaybackController()
    private val library = FakeLibraryRepository().apply { songs.value = listOf(song(1)) }
    private val playlists = FakePlaylistRepository(library)
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = HomeViewModel(playlists, controller)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun createPlaylist(name: String): Playlist {
        val id = (playlists.createPlaylist(name) as CreatePlaylistResult.Created).id
        return Playlist(id, name)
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

    @Test
    fun playlistTab_followsThePlaylists() = runTest {
        val rock = createPlaylist("Rock")

        assertEquals(PlaylistTabViewState.Success(listOf(rock)), viewModel.playlistTabViewState.first { it is PlaylistTabViewState.Success })
    }

    @Test
    fun createPlaylist_withBlankName_showsAMessage() {
        viewModel.createPlaylist("  ")

        assertEquals(HomeMessage.PlaylistNameEmpty, viewModel.userMessage.value)
    }

    @Test
    fun createPlaylist_withATakenName_showsAMessage() = runTest {
        createPlaylist("Rock")

        viewModel.createPlaylist("rock")

        assertEquals(HomeMessage.PlaylistNameDuplicate, viewModel.userMessage.value)
        viewModel.onMessageShown()
        assertNull(viewModel.userMessage.value)
    }

    @Test
    fun addSong_thatIsNew_isAddedWithAMessage() = runTest {
        val rock = createPlaylist("Rock")

        viewModel.addSongToPlaylist(song(1), rock)

        assertEquals(listOf(SongId(1)), playlists.songsIn(rock.id))
        assertEquals(HomeMessage.SongAddedToPlaylist, viewModel.userMessage.value)
    }

    @Test
    fun addSong_goneFromTheLibrary_showsAMessage() = runTest {
        val rock = createPlaylist("Rock")

        viewModel.addSongToPlaylist(song(2), rock)

        assertEquals(emptyList<SongId>(), playlists.songsIn(rock.id))
        assertEquals(HomeMessage.SongUnavailable, viewModel.userMessage.value)
    }

    @Test
    fun addSong_alreadyInThePlaylist_asksFirst() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))

        viewModel.addSongToPlaylist(song(1), rock)

        assertEquals(DuplicateSongPrompt(song(1), rock), viewModel.duplicateSongPrompt.value)
        assertEquals(listOf(SongId(1)), playlists.songsIn(rock.id))
    }

    @Test
    fun duplicateSong_confirmed_isAddedAgain() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))
        viewModel.addSongToPlaylist(song(1), rock)

        viewModel.confirmDuplicateSong()

        assertNull(viewModel.duplicateSongPrompt.value)
        assertEquals(listOf(SongId(1), SongId(1)), playlists.songsIn(rock.id))
        assertEquals(HomeMessage.SongAddedToPlaylist, viewModel.userMessage.value)
    }

    @Test
    fun duplicateSong_dismissed_isNotAdded() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))
        viewModel.addSongToPlaylist(song(1), rock)

        viewModel.dismissDuplicateSong()

        assertNull(viewModel.duplicateSongPrompt.value)
        assertEquals(listOf(SongId(1)), playlists.songsIn(rock.id))
    }

    @Test
    fun deletePlaylist_removesIt() = runTest {
        val rock = createPlaylist("Rock")

        viewModel.deletePlaylist(rock.id)

        assertEquals(emptyList<PlaylistId>(), playlists.playlists.value.map { it.id })
    }
}
