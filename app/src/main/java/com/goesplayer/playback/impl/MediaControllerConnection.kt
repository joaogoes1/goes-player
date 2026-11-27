package com.goesplayer.playback.impl

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.guava.await

internal fun mediaControllerConnection(context: Context): Flow<Player> = flow {
    val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
    while (true) {
        val disconnected = CompletableDeferred<Unit>()
        val controller = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    disconnected.complete(Unit)
                }
            })
            .buildAsync()
            .await()
        try {
            emit(controller)
            disconnected.await()
        } finally {
            controller.release()
        }
    }
}
