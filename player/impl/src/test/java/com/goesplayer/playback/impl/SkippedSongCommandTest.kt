package com.goesplayer.playback.impl

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaSession
import com.goesplayer.library.SongId
import com.goesplayer.playback.SkippedSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SkippedSongCommandTest {

    @Test
    fun skippedSong_travelsWithItsIdAndTitle() {
        val item = MediaItem.Builder()
            .setMediaId(SongId(7).toMediaId())
            .setMediaMetadata(MediaMetadata.Builder().setTitle("Maré Alta").build())
            .build()

        assertEquals(SkippedSong(SongId(7), "Maré Alta"), item.toSkippedSongArgs().toSkippedSong())
    }

    @Test
    fun itemWithoutASongId_isIgnored() {
        val item = MediaItem.Builder().setMediaId("not-a-song").build()

        assertNull(item.toSkippedSongArgs().toSkippedSong())
        assertNull(Bundle.EMPTY.toSkippedSong())
    }

    @Test
    fun skippedSongs_goOnlyToTheControllersOfTheApp() {
        val app = controllerOf("com.goesplayer")
        val notification = controllerOf("com.goesplayer")
        val other = controllerOf("com.example.other")

        val receivers = listOf(app, notification, other)
            .receiversOfSkippedSongs("com.goesplayer") { it === notification }

        assertEquals(listOf(app), receivers)
    }

    private fun controllerOf(packageName: String) = MediaSession.ControllerInfo.createTestOnlyControllerInfo(
        packageName,
        0,
        0,
        0,
        0,
        false,
        Bundle.EMPTY,
        true,
    )
}
