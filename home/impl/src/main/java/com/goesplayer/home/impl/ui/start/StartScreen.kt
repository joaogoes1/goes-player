package com.goesplayer.home.impl.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.home.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.core.designsystem.component.DestinationHeader
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.MaxContentWidthBox
import kotlinx.coroutines.delay

@Composable
fun StartRoute(
    onOpenPlaylist: (PlaylistId) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenLibrary: () -> Unit,
    viewModel: StartViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StartScreen(
        uiState = uiState,
        onContinueClick = viewModel::togglePlayPause,
        onShuffleAllClick = viewModel::playAllShuffled,
        onPlaylistClick = onOpenPlaylist,
        onSeeAllPlaylistsClick = onOpenPlaylists,
        onOpenLibraryClick = onOpenLibrary,
    )
}

@Composable
fun StartScreen(
    uiState: StartUiState,
    onContinueClick: () -> Unit,
    onShuffleAllClick: () -> Unit,
    onPlaylistClick: (PlaylistId) -> Unit,
    onSeeAllPlaylistsClick: () -> Unit,
    onOpenLibraryClick: () -> Unit,
) {
    Scaffold(
        topBar = { DestinationHeader(stringResource(R.string.start_title)) },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (uiState) {
                StartUiState.Loading -> StartLoading()
                StartUiState.EmptyLibrary -> StartEmptyLibrary(onOpenLibraryClick = onOpenLibraryClick)
                is StartUiState.Loaded -> StartContent(
                    uiState = uiState,
                    onContinueClick = onContinueClick,
                    onShuffleAllClick = onShuffleAllClick,
                    onPlaylistClick = onPlaylistClick,
                    onSeeAllPlaylistsClick = onSeeAllPlaylistsClick,
                )
            }
        }
    }
}

@Composable
private fun StartContent(
    uiState: StartUiState.Loaded,
    onContinueClick: () -> Unit,
    onShuffleAllClick: () -> Unit,
    onPlaylistClick: (PlaylistId) -> Unit,
    onSeeAllPlaylistsClick: () -> Unit,
) {
    MaxContentWidthBox { sidePadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = sidePadding,
                top = Spacing.small,
                end = sidePadding,
                bottom = Spacing.large,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            uiState.continueListening?.let { continueListening ->
                item(key = CONTINUE_LISTENING, contentType = CONTINUE_LISTENING) {
                    ContinueListeningSection(continueListening = continueListening, onClick = onContinueClick)
                }
            }
            item(key = SHUFFLE_ALL, contentType = SHUFFLE_ALL) {
                ShuffleAllButton(onClick = onShuffleAllClick)
            }
            if (uiState.playlists.isNotEmpty()) {
                item(key = PLAYLISTS, contentType = PLAYLISTS) {
                    StartPlaylistsSection(
                        playlists = uiState.playlists,
                        onPlaylistClick = onPlaylistClick,
                        onSeeAllClick = onSeeAllPlaylistsClick,
                    )
                }
            }
        }
    }
}

@Composable
internal fun StartSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun ShuffleAllButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        contentPadding = PaddingValues(horizontal = Spacing.large, vertical = Spacing.small),
        modifier = Modifier
            .padding(horizontal = Spacing.medium)
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.start_shuffle_all_button),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StartLoading() {
    var showIndicator by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOADING_INDICATOR_DELAY_MS)
        showIndicator = true
    }
    if (showIndicator) LoadingScreen()
}

@Composable
private fun StartEmptyLibrary(onOpenLibraryClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = Spacing.large),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(96.dp)
                .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
        ) {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
        }
        Text(
            text = stringResource(R.string.start_empty_library_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.start_empty_library_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onOpenLibraryClick,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(
                Icons.Filled.LibraryMusic,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.start_open_library_button), textAlign = TextAlign.Center)
        }
    }
}

private const val CONTINUE_LISTENING = "continue_listening"
private const val SHUFFLE_ALL = "shuffle_all"
private const val PLAYLISTS = "playlists"
private const val LOADING_INDICATOR_DELAY_MS = 2_000L
