package com.goesplayer.playback.impl

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.media3.test.utils.robolectric.TestPlayerRunHelper
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.library.SongId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RetryOnSeekAfterErrorTest {

    @get:Rule
    val files = TemporaryFolder()

    private val errors = mutableListOf<PlaybackException>()

    private val player: ExoPlayer = TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
        .setMediaSourceFactory(FileOrFakeMediaSourceFactory(ApplicationProvider.getApplicationContext()))
        .build()
        .also { player ->
            player.addListener(RetryOnSeekAfterError(player))
            player.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    errors += error
                }
            })
        }

    @After
    fun tearDown() {
        player.release()
    }

    @Test
    fun seekingToAnotherSong_afterAnError_playsIt() {
        failOn(fileItem(1, missingFile()), song(2))

        player.seekToNextMediaItem()
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)

        assertEquals(1, player.currentMediaItemIndex)
        assertTrue(player.isPlaying)
        assertNull(player.playerError)
    }

    @Test
    fun seekingInsideTheFailedSong_triesItAgain() {
        failOn(fileItem(1, missingFile()))

        player.seekToPrevious()
        assertNull(player.playerError)
        assertEquals(Player.STATE_BUFFERING, player.playbackState)

        TestPlayerRunHelper.run(player).untilPlayerError()
        assertEquals(2, errors.size)
    }

    @Test
    fun seekingWithoutAnError_doesNotPrepare() {
        player.setMediaItems(listOf(song(1), song(2)))

        player.seekToNextMediaItem()
        TestPlayerRunHelper.run(player).untilPendingCommandsAreFullyHandled()

        assertEquals(Player.STATE_IDLE, player.playbackState)
        assertEquals(1, player.currentMediaItemIndex)
    }

    private fun failOn(vararg items: MediaItem) {
        player.setMediaItems(items.toList())
        player.prepare()
        player.play()
        TestPlayerRunHelper.run(player).untilPlayerError()
    }

    private fun missingFile(): String = files.root.resolve("missing.mp3").toURI().toString()

    private fun song(id: Long) = MediaItem.Builder()
        .setMediaId(SongId(id).toMediaId())
        .setMediaMetadata(MediaMetadata.Builder().setTitle("Song $id").build())
        .build()
}
