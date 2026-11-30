package com.goesplayer.presentation.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import com.goesplayer.presentation.PlayerViewState
import com.goesplayer.presentation.components.MiniPlayer
import com.goesplayer.presentation.components.UserMessageEffect
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    playerViewState: State<PlayerViewState>,
    snackbarHostState: SnackbarHostState,
    userMessage: HomeMessage?,
    onMessageShown: () -> Unit,
    duplicateSongPrompt: DuplicateSongPrompt?,
    onConfirmDuplicateSong: () -> Unit,
    onDismissDuplicateSong: () -> Unit,
    navigateToPlayer: () -> Unit,
    skipToPreviousAction: () -> Unit,
    playOrPauseAction: () -> Unit,
    skipToNextAction: () -> Unit,
    tabContent: @Composable (HomeTab) -> Unit,
) {
    val scope = rememberCoroutineScope()
    UserMessageEffect(
        message = userMessage?.let { stringResource(it.textRes()) },
        snackbarHostState = snackbarHostState,
        onMessageShown = onMessageShown,
    )
    duplicateSongPrompt?.let {
        DuplicateSongDialog(it, onConfirmDuplicateSong, onDismissDuplicateSong)
    }
    val tabs = HomeTab.entries
    val pagerState = rememberPagerState(pageCount = { tabs.size })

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
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        icon = { Icon(tab.icon, contentDescription = null) },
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
                tabContent(tabs[page])
            }
        }
    }
}

private fun HomeMessage.textRes(): Int = when (this) {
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
