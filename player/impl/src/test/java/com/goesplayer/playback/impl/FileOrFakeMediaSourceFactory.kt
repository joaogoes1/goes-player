package com.goesplayer.playback.impl

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.test.utils.FakeMediaSourceFactory
import com.goesplayer.library.SongId

internal class FileOrFakeMediaSourceFactory(context: Context) : MediaSource.Factory {
    private val files = DefaultMediaSourceFactory(context)
    private val fakes = FakeMediaSourceFactory()

    override fun setDrmSessionManagerProvider(provider: DrmSessionManagerProvider): MediaSource.Factory = apply {
        files.setDrmSessionManagerProvider(provider)
        fakes.setDrmSessionManagerProvider(provider)
    }

    override fun setLoadErrorHandlingPolicy(policy: LoadErrorHandlingPolicy): MediaSource.Factory = apply {
        files.setLoadErrorHandlingPolicy(policy)
        fakes.setLoadErrorHandlingPolicy(policy)
    }

    override fun getSupportedTypes(): IntArray = files.supportedTypes

    override fun createMediaSource(mediaItem: MediaItem): MediaSource =
        (if (mediaItem.localConfiguration == null) fakes else files).createMediaSource(mediaItem)
}

internal fun fileItem(id: Long, uri: String): MediaItem = MediaItem.Builder()
    .setMediaId(SongId(id).toMediaId())
    .setUri(uri)
    .setMediaMetadata(MediaMetadata.Builder().setTitle("File $id").build())
    .build()
