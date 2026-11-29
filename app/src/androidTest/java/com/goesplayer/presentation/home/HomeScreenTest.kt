package com.goesplayer.presentation.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import com.goesplayer.AppTheme
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.playback.RepeatMode
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.presentation.MusicListRouteConfig
import com.goesplayer.presentation.PlayerViewState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun loadHomeScreen_playerIsOffAndFloatingButtonIsHidden() {
        composeTestRule.setContent {
            AppTheme {
                InitHomeScreen()
            }
        }
        val floatingButtonContentDescription =
            composeTestRule.activity.getString(R.string.home_screen_create_new_playlist_fab_content_description)

        composeTestRule
            .onNodeWithTag("mini_player")
            .assertDoesNotExist()
        composeTestRule
            .onNodeWithContentDescription(floatingButtonContentDescription)
            .assertDoesNotExist()
    }

    @Test
    fun loadHomeScreen_playerIsOnAndFloatingButtonIsHidden() {
        composeTestRule.setContent {
            AppTheme {
                InitHomeScreen(
                    playerViewState = remember {
                        derivedStateOf {
                            PlayerViewState.Success(
                                songName = "Test music",
                                artist = "Test singer",
                                album = null,
                                durationInMs = 40000,
                                isPlaying = false,
                                isShuffleEnabled = false,
                                repeatMode = RepeatMode.Off,
                            )
                        }
                    })
            }
        }
        val floatingButtonContentDescription =
            composeTestRule.activity.getString(R.string.home_screen_create_new_playlist_fab_content_description)
        val skipToPreviousContentDescription = composeTestRule.activity.getString(R.string.skip_previous_button_content_description)
        val playButtonContentDescription =
            composeTestRule.activity.getString(R.string.play_button_content_description)
        val skipToNextContentDescription = composeTestRule.activity.getString(R.string.skip_next_button_content_description)

        composeTestRule
            .onNodeWithTag("mini_player")
            .assertExists()
        composeTestRule
            .onNodeWithContentDescription(skipToPreviousContentDescription)
            .assertExists()
        composeTestRule
            .onNodeWithContentDescription(playButtonContentDescription)
            .assertExists()
        composeTestRule
            .onNodeWithContentDescription(skipToNextContentDescription)
            .assertExists()
        composeTestRule
            .onNodeWithContentDescription(floatingButtonContentDescription)
            .assertDoesNotExist()
    }

    @Composable
    private fun InitHomeScreen(
        playSongs: (List<SongId>, Int) -> Unit = { _, _ -> },
        createPlaylistAction: (String) -> Unit = {},
        deletePlaylistAction: (PlaylistId) -> Boolean = { false },
        showPlaylistDetailsAction: (Playlist) -> Unit = {},
        addMusicToPlaylistAction: (Song, Playlist) -> Unit = { _, _ -> },
        getPlaylistsAction: () -> Flow<SearchPlaylistsState> = { flow {} },
        navigateToMusicList: (MusicListRouteConfig) -> Unit = {},
        navigateToPlayer: () -> Unit = {},
        skipToPreviousAction: () -> Unit = {},
        playOrPauseAction: () -> Unit = {},
        skipToNextAction: () -> Unit = {},
        songList: List<Song> = emptyList(),
        playerViewState: State<PlayerViewState> = remember { derivedStateOf { PlayerViewState.None } },
        playlistTabViewState: State<PlaylistTabViewState> = remember { derivedStateOf { PlaylistTabViewState.Loading } },
    ) {
        HomeScreen(
            playSongs = playSongs,
            createPlaylistAction = createPlaylistAction,
            deletePlaylistAction = deletePlaylistAction,
            showPlaylistDetailsAction = showPlaylistDetailsAction,
            addMusicToPlaylistAction = addMusicToPlaylistAction,
            getPlaylistsAction = getPlaylistsAction,
            navigateToMusicList = navigateToMusicList,
            navigateToPlayer = navigateToPlayer,
            skipToPreviousAction = skipToPreviousAction,
            playOrPauseAction = playOrPauseAction,
            skipToNextAction = skipToNextAction,
            songList = songList,
            playerViewState = playerViewState,
            playlistTabViewState = playlistTabViewState,
            userMessage = null,
            onMessageShown = {},
            duplicateSongPrompt = null,
            onConfirmDuplicateSong = {},
            onDismissDuplicateSong = {},
        )
    }
}