package com.goesplayer.library.impl.data

import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.goesplayer.core.common.ApplicationScope
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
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
) {
    private val started = AtomicBoolean(false)
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val mediaStoreObserver = object : ContentObserver(null) {
        override fun onChange(selfChange: Boolean) = requestSync()
    }

    @OptIn(FlowPreview::class)
    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            requests.receiveAsFlow().debounce(DEBOUNCE_MS).collect { sync() }
        }
        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            mediaStoreObserver,
        )
    }

    fun requestSync() {
        requests.trySend(Unit)
    }

    suspend fun sync() = withContext(ioDispatcher) {
        if (!hasAudioPermission()) return@withContext
        val version = source.version() ?: return@withContext
        val scanned = source.loadSongs() ?: return@withContext
        val storedVersion = songDao.getMediaStoreVersion()
        val plan = planLibrarySync(
            stored = songDao.getAll(),
            scanned = scanned,
            mediaStoreRebuilt = storedVersion != null && storedVersion != version,
        )
        songDao.applySync(plan, version)
    }

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val DEBOUNCE_MS = 500L
    }
}
