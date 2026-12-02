package com.goesplayer.playback.impl

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import com.goesplayer.library.SongId
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.PlayerState
import com.goesplayer.playback.RepeatMode
import com.goesplayer.playback.SkippedSong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus

@kotlin.OptIn(ExperimentalCoroutinesApi::class)
class MediaPlaybackController internal constructor(
    playerConnection: Flow<Player>,
    applicationScope: CoroutineScope,
    private val mainDispatcher: CoroutineDispatcher,
    sessionSkippedSongs: Flow<SkippedSong>,
) : PlaybackController {

    private val scope = applicationScope + mainDispatcher

    private val player: Flow<Player> = playerConnection
        .shareIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS, replayExpirationMillis = 0), replay = 1)

    private val commands = Channel<Player.() -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (command in commands) {
                player.first().command()
            }
        }
    }

    override val state: StateFlow<PlayerState> = player
        .flatMapLatest { it.states() }
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlayerState())

    override val position: Flow<Long> = player
        .flatMapLatest { player ->
            flow {
                while (true) {
                    emit(player.currentPosition)
                    delay(POSITION_INTERVAL_MS)
                }
            }
        }
        .distinctUntilChanged()
        .flowOn(mainDispatcher)

    override val skippedSongs: Flow<SkippedSong> = player.flatMapLatest { sessionSkippedSongs }

    @OptIn(UnstableApi::class)
    override fun play(queue: List<SongId>, startIndex: Int) {
        require(startIndex in queue.indices) { "startIndex $startIndex outside a queue of ${queue.size}" }
        val mediaIds = queue.toMediaIds()
        send {
            if (hasQueue(mediaIds, startIndex)) {
                Util.handlePlayButtonAction(this)
            } else {
                setMediaItems(mediaIds.toMediaItems(), startIndex, C.TIME_UNSET)
                prepare()
                play()
            }
        }
    }

    override fun playShuffled(queue: List<SongId>) {
        if (queue.isEmpty()) return
        val mediaItems = queue.toMediaIds().toMediaItems()
        send {
            shuffleModeEnabled = true
            setMediaItems(mediaItems, true)
            prepare()
            play()
        }
    }

    @OptIn(UnstableApi::class)
    override fun togglePlayPause() = send { Util.handlePlayPauseButtonAction(this) }

    override fun skipToNext() = send { seekToNext() }

    override fun skipToPrevious() = send { seekToPrevious() }

    override fun seekTo(positionMs: Long) = send { seekTo(positionMs) }

    override fun toggleShuffle() = send { shuffleModeEnabled = !shuffleModeEnabled }

    override fun cycleRepeatMode() = send {
        repeatMode = when (repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
    }

    private fun send(command: Player.() -> Unit) {
        check(commands.trySend(command).isSuccess) { "MediaPlaybackController is closed" }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val POSITION_INTERVAL_MS = 200L
    }
}

private fun List<SongId>.toMediaIds(): List<String> = map { it.toMediaId() }

private fun List<String>.toMediaItems(): List<MediaItem> = map { MediaItem.Builder().setMediaId(it).build() }

private fun Player.hasQueue(mediaIds: List<String>, startIndex: Int): Boolean =
    currentMediaItem?.isResolved() == true &&
        currentMediaItemIndex == startIndex &&
        mediaItemCount == mediaIds.size &&
        mediaIds.indices.all { getMediaItemAt(it).mediaId == mediaIds[it] }

private fun Player.states(): Flow<PlayerState> = callbackFlow {
    var lastResolved: NowPlaying? = null
    fun currentState(): PlayerState {
        val state = toPlayerState()
        if (currentMediaItem?.isResolved() == false) return state.copy(nowPlaying = lastResolved)
        lastResolved = state.nowPlaying
        return state
    }
    val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            trySend(currentState())
        }
    }
    send(currentState())
    addListener(listener)
    awaitClose { removeListener(listener) }
}

private fun MediaItem.isResolved(): Boolean = mediaMetadata.title != null

private fun Player.toPlayerState() = PlayerState(
    nowPlaying = currentMediaItem?.toNowPlaying(),
    isPlaying = isPlaying,
    durationMs = duration.takeUnless { it == C.TIME_UNSET } ?: 0,
    shuffleEnabled = shuffleModeEnabled,
    repeatMode = when (repeatMode) {
        Player.REPEAT_MODE_ONE -> RepeatMode.One
        Player.REPEAT_MODE_ALL -> RepeatMode.All
        else -> RepeatMode.Off
    },
    hasNext = nextMediaItemIndex.let { it != C.INDEX_UNSET && it != currentMediaItemIndex },
    error = playerError?.toPlaybackError(),
)

private fun MediaItem.toNowPlaying(): NowPlaying? {
    val songId = mediaId.toSongIdOrNull() ?: return null
    return NowPlaying(
        songId = songId,
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString(),
        artworkUri = mediaMetadata.artworkUri?.toString(),
    )
}
