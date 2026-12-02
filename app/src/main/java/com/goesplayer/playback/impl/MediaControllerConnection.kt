package com.goesplayer.playback.impl

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import com.goesplayer.playback.SkippedSong
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.guava.await

internal fun mediaControllerConnection(
    context: Context,
    onSkippedSong: (SkippedSong) -> Unit,
): Flow<Player> = flow {
    val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
    while (true) {
        val disconnected = CompletableDeferred<Unit>()
        val controller = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    disconnected.complete(Unit)
                }

                override fun onCustomCommand(
                    controller: MediaController,
                    command: SessionCommand,
                    args: Bundle,
                ): ListenableFuture<SessionResult> {
                    if (command != SkippedSongCommand) return super.onCustomCommand(controller, command, args)
                    args.toSkippedSong()?.let(onSkippedSong)
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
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
