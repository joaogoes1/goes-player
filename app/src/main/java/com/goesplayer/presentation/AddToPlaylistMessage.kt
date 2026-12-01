package com.goesplayer.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.goesplayer.R
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.presentation.components.UserMessage
import com.goesplayer.presentation.components.UserMessageEffect
import com.goesplayer.presentation.components.UserMessageHostState

private const val ADD_TO_PLAYLIST_MESSAGE_KEY = "add_to_playlist_message"

internal fun NavController.finishAddToPlaylist(outcome: AddToPlaylistOutcome?) {
    if (outcome != null) {
        previousBackStackEntry?.savedStateHandle?.set(ADD_TO_PLAYLIST_MESSAGE_KEY, UserMessage(outcome))
    }
    popBackStack<AddToPlaylistRoute>(inclusive = true)
}

@Composable
internal fun AddToPlaylistMessageEffect(
    entry: NavBackStackEntry?,
    hostState: UserMessageHostState,
) {
    val savedStateHandle = remember(entry) {
        entry?.takeIf { it.lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED) }?.savedStateHandle
    } ?: return
    val message by remember(savedStateHandle) {
        savedStateHandle.getStateFlow<UserMessage<AddToPlaylistOutcome>?>(ADD_TO_PLAYLIST_MESSAGE_KEY, null)
    }.collectAsStateWithLifecycle()
    UserMessageEffect(
        message = message,
        text = message?.let { stringResource(it.type.textRes()) },
        hostState = hostState,
        onMessageShown = { id ->
            if (savedStateHandle.get<UserMessage<*>>(ADD_TO_PLAYLIST_MESSAGE_KEY)?.id == id) {
                savedStateHandle[ADD_TO_PLAYLIST_MESSAGE_KEY] = null
            }
        },
    )
}

private fun AddToPlaylistOutcome.textRes(): Int = when (this) {
    AddToPlaylistOutcome.Added -> R.string.add_music_to_playlist_success_message
    AddToPlaylistOutcome.SongUnavailable -> R.string.song_unavailable_message
}
