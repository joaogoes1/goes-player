package com.goesplayer.presentation.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.presentation.MusicListRouteConfig
import com.goesplayer.presentation.PlayerViewState
import com.goesplayer.presentation.components.MiniPlayer
import com.goesplayer.presentation.home.tabs.AlbumTab
import com.goesplayer.presentation.home.tabs.ArtistTab
import com.goesplayer.presentation.home.tabs.FolderTab
import com.goesplayer.presentation.home.tabs.GenreTab
import com.goesplayer.presentation.home.tabs.HomeTab
import com.goesplayer.presentation.home.tabs.MusicTab
import com.goesplayer.presentation.home.tabs.PlaylistTab
import com.goesplayer.presentation.home.tabs.PlaylistTabDialogState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    playSongs: (List<SongId>, Int) -> Unit,
    createPlaylistAction: (String) -> Unit,
    deletePlaylistAction: (PlaylistId) -> Boolean,
    showPlaylistDetailsAction: (Playlist) -> Unit,
    addMusicToPlaylistAction: (Song, Playlist) -> Unit,
    getPlaylistsAction: () -> Flow<SearchPlaylistsState>,
    navigateToMusicList: (MusicListRouteConfig) -> Unit,
    navigateToPlayer: () -> Unit,
    skipToPreviousAction: () -> Unit,
    playOrPauseAction: () -> Unit,
    skipToNextAction: () -> Unit,
    songList: List<Song>,
    playerViewState: State<PlayerViewState>,
    playlistTabViewState: State<PlaylistTabViewState>,
    userMessage: HomeMessage?,
    onMessageShown: () -> Unit,
    duplicateSongPrompt: DuplicateSongPrompt?,
    onConfirmDuplicateSong: () -> Unit,
    onDismissDuplicateSong: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = userMessage?.let { stringResource(it.textRes()) }
    LaunchedEffect(userMessage) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onMessageShown()
        }
    }
    duplicateSongPrompt?.let {
        DuplicateSongDialog(it, onConfirmDuplicateSong, onDismissDuplicateSong)
    }
    val pagerState = rememberPagerState(pageCount = { 7 })
    val playlistTabDialogState =
        remember { mutableStateOf<PlaylistTabDialogState>(PlaylistTabDialogState.None) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            // TODO: Add search button
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        stringResource(R.string.app_name),
                    )
                },
            )
        },
        floatingActionButton = {
            HomeFloatingButton(
                { playlistTabDialogState.value = PlaylistTabDialogState.CreatePlaylist },
                pagerState,
            )
        },
        bottomBar = {
            MiniPlayer(
                skipToPreviousAction,
                playOrPauseAction,
                skipToNextAction,
                navigateToPlayer,
                playerViewState,
            )
        }
    ) { innerPadding ->
        val tabs = listOf(
            Icons.Filled.Home,
            Icons.AutoMirrored.Filled.PlaylistPlay,
            Icons.Filled.MusicNote,
            Icons.Filled.Person,
            Icons.Filled.Album,
            Icons.Filled.LibraryMusic,
            Icons.Filled.Folder,
        )
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            SecondaryTabRow(
                containerColor = MaterialTheme.colorScheme.background,
                selectedTabIndex = pagerState.currentPage,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                tabs.forEachIndexed { index, icon ->
                    Tab(
                        icon = { Icon(icon, contentDescription = null) },
                        selected = pagerState.currentPage == index,
                        onClick = { scope.launch { pagerState.scrollToPage(index) } },
                        selectedContentColor = Color.White,
                        unselectedContentColor = Color.LightGray,
                    )
                }
            }
            HorizontalPager(
                state = pagerState, modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> HomeTab()
                    1 -> PlaylistTab(
                        deletePlaylistAction = deletePlaylistAction,
                        createPlaylistAction = createPlaylistAction,
                        showDeletePlaylistDialog = { id, name ->
                            playlistTabDialogState.value =
                                PlaylistTabDialogState.DeletePlaylist(id, name)
                        },
                        showPlaylistDetailsAction = showPlaylistDetailsAction,
                        onDismissRequest = {
                            playlistTabDialogState.value = PlaylistTabDialogState.None
                        },
                        playlistTabViewState = playlistTabViewState,
                        playlistTabDialogState = playlistTabDialogState.value,
                    )

                    2 -> MusicTab(
                        playSongs = playSongs,
                        addMusicToPlaylistAction = addMusicToPlaylistAction,
                        getPlaylistsAction = getPlaylistsAction,
                        songList = songList,
                    )

                    3 -> ArtistTab(
                        openArtistMusics = navigateToMusicList,
                        songList = songList,
                    )

                    4 -> AlbumTab(
                        openAlbumMusics = navigateToMusicList,
                        songList = songList,
                    )

                    5 -> GenreTab(
                        openGenreMusics = navigateToMusicList,
                        songList = songList,
                    )

                    6 -> FolderTab(
                        openFolderMusics = navigateToMusicList,
                        songList = songList,
                    )
                }
            }
        }
    }
}

private fun HomeMessage.textRes(): Int = when (this) {
    HomeMessage.PlaylistNameEmpty -> R.string.playlist_name_empty_message
    HomeMessage.PlaylistNameDuplicate -> R.string.playlist_name_duplicate_message
    HomeMessage.SongAddedToPlaylist -> R.string.add_music_to_playlist_success_message
    HomeMessage.SongUnavailable -> R.string.song_unavailable_message
}

@Composable
private fun DuplicateSongDialog(
    prompt: DuplicateSongPrompt,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151515),
        title = { Text(stringResource(R.string.duplicate_song_dialog_title)) },
        text = { Text(stringResource(R.string.duplicate_song_dialog_text, prompt.song.title, prompt.playlist.name)) },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.duplicate_song_dialog_confirm), color = MaterialTheme.colorScheme.onPrimary)
            }
        },
    )
}

@Composable
private fun HomeFloatingButton(
    showCreatePlaylistAction: () -> Unit,
    viewPagerState: PagerState,
) {
    if (viewPagerState.currentPage != 1) return

    FloatingActionButton(
        onClick = showCreatePlaylistAction,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = CircleShape,
    ) {
        Icon(
            Icons.Filled.Add,
            contentDescription = stringResource(R.string.home_screen_create_new_playlist_fab_content_description),
        )
    }
}
