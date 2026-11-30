package com.goesplayer.presentation.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

@Composable
fun UserMessageEffect(
    message: UserMessage<*>?,
    text: String?,
    snackbarHostState: SnackbarHostState,
    onMessageShown: (Long) -> Unit,
) {
    val currentOnMessageShown by rememberUpdatedState(onMessageShown)
    LaunchedEffect(message?.id) {
        if (message != null && text != null) {
            snackbarHostState.showSnackbar(text)
            currentOnMessageShown(message.id)
        }
    }
}
