package com.goesplayer.library.impl.data

import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.goesplayer.core.common.ApplicationScope
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import com.goesplayer.library.LibrarySynchronizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibrarySync @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val source: MediaStoreSongSource,
    private val songDao: SongDao,
    @param:ApplicationScope private val scope: CoroutineScope,
    @param:Dispatcher(GoesDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : LibrarySynchronizer {

    private val mutableStatus = MutableStateFlow(LibrarySyncStatus())
    override val status: StateFlow<LibrarySyncStatus> = mutableStatus.asStateFlow()

    private val started = AtomicBoolean(false)
    private val requestLock = Any()
    private var lastRequest = 0
    private val requests = Channel<Int>(Channel.CONFLATED)
    private val mediaStoreObserver = object : ContentObserver(null) {
        override fun onChange(selfChange: Boolean) = requestSync()
    }

    @OptIn(FlowPreview::class)
    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            requests.receiveAsFlow().debounce(DEBOUNCE_MS).collect(::sync)
        }
        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            mediaStoreObserver,
        )
    }

    override fun requestSync() {
        synchronized(requestLock) {
            lastRequest++
            mutableStatus.update { it.copy(isSyncing = true) }
            requests.trySend(lastRequest)
        }
    }

    suspend fun sync() = sync(synchronized(requestLock) { lastRequest })

    private suspend fun sync(request: Int) = withContext(ioDispatcher) {
        mutableStatus.update { it.copy(isSyncing = true) }
        val result = if (hasAudioPermission()) copyMediaStore() else mutableStatus.value.lastResult
        synchronized(requestLock) {
            mutableStatus.value = LibrarySyncStatus(isSyncing = request != lastRequest, lastResult = result)
        }
    }

    private suspend fun copyMediaStore(): LibrarySyncResult {
        val version = source.version() ?: return LibrarySyncResult.Unavailable
        val scanned = source.loadSongs() ?: return LibrarySyncResult.Unavailable
        val storedVersion = songDao.getMediaStoreVersion()
        val plan = planLibrarySync(
            stored = songDao.getAll(),
            scanned = scanned,
            mediaStoreRebuilt = storedVersion != null && storedVersion != version,
        )
        songDao.applySync(plan, version)
        return if (scanned.isEmpty()) LibrarySyncResult.NoSongs else LibrarySyncResult.SongsFound
    }

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val DEBOUNCE_MS = 500L
    }
}
