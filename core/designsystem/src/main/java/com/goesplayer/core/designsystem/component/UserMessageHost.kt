package com.goesplayer.core.designsystem.component

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Stable
class UserMessageHostState(message: UserMessage<String>? = null) {

    var message by mutableStateOf(message)
        private set

    fun show(text: String) {
        message = UserMessage(text)
    }

    fun onMessageShown(id: Long) {
        if (message?.id == id) message = null
    }

    companion object {
        val Saver = Saver<UserMessageHostState, UserMessage<String>>(
            save = { it.message },
            restore = { UserMessageHostState(it) },
        )
    }
}

@Composable
fun rememberUserMessageHostState(): UserMessageHostState =
    rememberSaveable(saver = UserMessageHostState.Saver) { UserMessageHostState() }

@Composable
fun UserMessageHost(state: UserMessageHostState, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.message
    LaunchedEffect(message?.id) {
        if (message != null) {
            snackbarHostState.showSnackbar(message.type)
            state.onMessageShown(message.id)
        }
    }
    SnackbarHost(snackbarHostState, modifier = modifier)
}
