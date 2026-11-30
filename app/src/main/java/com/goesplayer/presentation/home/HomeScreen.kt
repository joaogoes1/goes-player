package com.goesplayer.presentation.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.presentation.PlayerViewState
import com.goesplayer.presentation.components.MiniPlayer
import com.goesplayer.presentation.components.UserMessage
import com.goesplayer.presentation.components.UserMessageEffect
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    playerViewState: State<PlayerViewState>,
    snackbarHostState: SnackbarHostState,
    userMessage: UserMessage<AddToPlaylistOutcome>?,
    onMessageShown: (Long) -> Unit,
    navigateToPlayer: () -> Unit,
    skipToPreviousAction: () -> Unit,
    playOrPauseAction: () -> Unit,
    skipToNextAction: () -> Unit,
    tabContent: @Composable (HomeTab) -> Unit,
) {
    val scope = rememberCoroutineScope()
    UserMessageEffect(
        message = userMessage,
        text = userMessage?.let { stringResource(it.type.textRes()) },
        snackbarHostState = snackbarHostState,
        onMessageShown = onMessageShown,
    )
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

private fun AddToPlaylistOutcome.textRes(): Int = when (this) {
    AddToPlaylistOutcome.Added -> R.string.add_music_to_playlist_success_message
    AddToPlaylistOutcome.SongUnavailable -> R.string.song_unavailable_message
}
