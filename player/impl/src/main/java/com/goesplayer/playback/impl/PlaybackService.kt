package com.goesplayer.playback.impl

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSession.ControllerInfo
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import androidx.media3.session.MediaSessionService
import coil3.ImageLoader
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.playback.impl.data.PlaybackQueueStore
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject
    lateinit var resolver: SongMediaItemResolver

    @Inject
    lateinit var queueStore: PlaybackQueueStore

    @Inject
    @Dispatcher(GoesDispatchers.Main)
    lateinit var mainDispatcher: CoroutineDispatcher

    @Inject
    @Dispatcher(GoesDispatchers.IO)
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    lateinit var imageLoader: ImageLoader

    private lateinit var serviceScope: CoroutineScope
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + mainDispatcher)
        val player = ExoPlayer
            .Builder(this)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.shuffleFromTheCurrentSong()
        player.addListener(QueueSaver(player))
        player.addListener(RetryOnSeekAfterError(player))
        player.addListener(SkipUnplayableSongs(player, ::announceSkipped))
        mediaSession = MediaSession.Builder(this, player)
            .setCallback(SessionCallback())
            .setSessionActivity(launchAppIntent())
            .setBitmapLoader(
                CacheBitmapLoader(ImageLoaderBitmapLoader(this, imageLoader, serviceScope, ioDispatcher))
            )
            .build()
        restoreSavedQueue(player)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        mediaSession?.player?.let(::savePosition)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.run {
            savePosition(player)
            player.release()
            release()
            mediaSession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onGetSession(controllerInfo: ControllerInfo): MediaSession? = mediaSession

    private fun launchAppIntent(): PendingIntent {
        val intent = requireNotNull(packageManager.getLaunchIntentForPackage(packageName)) {
            "The app has no launcher activity"
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun announceSkipped(song: MediaItem) {
        val session = mediaSession ?: return
        val args = song.toSkippedSongArgs()
        session.connectedControllers
            .receiversOfSkippedSongs(packageName, session::isMediaNotificationController)
            .forEach { session.sendCustomCommand(it, SkippedSongCommand, args) }
    }

    private fun restoreSavedQueue(player: Player) {
        serviceScope.launch {
            val saved = loadSavedQueue() ?: return@launch
            if (player.mediaItemCount > 0) return@launch
            player.setMediaItems(saved.mediaItems, saved.startIndex, saved.startPositionMs)
        }
    }

    private suspend fun loadSavedQueue(): MediaItemsWithStartPosition? {
        val saved = queueStore.load() ?: return null
        val requested = saved.songIds.map { MediaItem.Builder().setMediaId(it.toMediaId()).build() }
        return resolver
            .resolve(requested, saved.currentIndex, saved.positionMs)
            .takeIf { it.mediaItems.isNotEmpty() }
    }

    private fun saveQueue(player: Player) {
        val songIds = (0 until player.mediaItemCount)
            .mapNotNull { player.getMediaItemAt(it).mediaId.toSongIdOrNull() }
        queueStore.saveQueue(songIds, player.currentMediaItemIndex, player.currentPosition)
    }

    private fun savePosition(player: Player) {
        queueStore.savePosition(player.currentMediaItemIndex, player.currentPosition)
    }

    private inner class QueueSaver(private val player: Player) : Player.Listener {

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) saveQueue(player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            savePosition(player)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying) savePosition(player)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) savePosition(player)
        }
    }

    private inner class SessionCallback : MediaSession.Callback {

        override fun onConnect(session: MediaSession, controller: ControllerInfo): ConnectionResult =
            if (controller.packageName == packageName || controller.isTrusted) {
                super.onConnect(session, controller)
            } else {
                ConnectionResult.reject()
            }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> =
            serviceScope.future { resolver.resolve(mediaItems).toMutableList() }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaItemsWithStartPosition> =
            serviceScope.future { resolver.resolve(mediaItems, startIndex, startPositionMs) }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: ControllerInfo,
            isForPlayback: Boolean,
        ): ListenableFuture<MediaItemsWithStartPosition> =
            serviceScope.future {
                loadSavedQueue() ?: throw UnsupportedOperationException("There is no saved queue to resume")
            }
    }
}
