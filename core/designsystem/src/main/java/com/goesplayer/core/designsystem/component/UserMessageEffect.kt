package com.goesplayer.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

@Composable
fun UserMessageEffect(
    message: UserMessage<*>?,
    text: String?,
    hostState: UserMessageHostState,
    onMessageShown: (Long) -> Unit,
) {
    val currentOnMessageShown by rememberUpdatedState(onMessageShown)
    LaunchedEffect(message?.id) {
        if (message != null && text != null) {
            hostState.show(text)
            currentOnMessageShown(message.id)
        }
    }
}
