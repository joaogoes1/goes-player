package com.goesplayer.playback.impl.data

import com.goesplayer.core.common.ApplicationScope
import com.goesplayer.data.AppDatabase
import com.goesplayer.library.SongId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class SavedQueue(
    val songIds: List<SongId>,
    val currentIndex: Int,
    val positionMs: Long,
)

@Singleton
class PlaybackQueueStore @Inject constructor(
    database: AppDatabase,
    @ApplicationScope applicationScope: CoroutineScope,
) {
    private sealed interface Request {
        data class SaveQueue(val songIds: List<SongId>, val currentIndex: Int, val positionMs: Long) : Request
        data class SavePosition(val currentIndex: Int, val positionMs: Long) : Request
        data class Load(val result: CompletableDeferred<SavedQueue?>) : Request
    }

    private val dao = database.savedQueueDao()
    private val requests = Channel<Request>(Channel.UNLIMITED)

    init {
        applicationScope.launch {
            for (request in requests) {
                when (request) {
                    is Request.SaveQueue ->
                        dao.replaceQueue(request.songIds, request.currentIndex, request.positionMs)
                    is Request.SavePosition -> dao.updatePosition(request.currentIndex, request.positionMs)
                    is Request.Load -> request.result.complete(dao.getSavedQueue())
                }
            }
        }
    }

    fun saveQueue(songIds: List<SongId>, currentIndex: Int, positionMs: Long) =
        enqueue(Request.SaveQueue(songIds, currentIndex, positionMs))

    fun savePosition(currentIndex: Int, positionMs: Long) =
        enqueue(Request.SavePosition(currentIndex, positionMs))

    suspend fun load(): SavedQueue? {
        val result = CompletableDeferred<SavedQueue?>()
        enqueue(Request.Load(result))
        return result.await()
    }

    private fun enqueue(request: Request) {
        check(requests.trySend(request).isSuccess) { "PlaybackQueueStore is closed" }
    }
}
