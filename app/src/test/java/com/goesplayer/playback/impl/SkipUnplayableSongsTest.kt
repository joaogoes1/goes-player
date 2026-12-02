package com.goesplayer.playback.impl

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.media3.test.utils.robolectric.RobolectricUtil
import androidx.media3.test.utils.robolectric.TestPlayerRunHelper
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.library.SongId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SkipUnplayableSongsTest {

    @get:Rule
    val files = TemporaryFolder()

    private val skipped = mutableListOf<String>()

    private val player: ExoPlayer = TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
        .setMediaSourceFactory(FileOrFakeMediaSourceFactory(ApplicationProvider.getApplicationContext()))
        .build()
        .also { player ->
            player.addListener(RetryOnSeekAfterError(player))
            player.addListener(SkipUnplayableSongs(player) { skipped += it.mediaId })
        }

    @After
    fun tearDown() {
        player.release()
    }

    @Test
    fun unplayableSong_isSkipped_andTheNextOnePlays() {
        start(broken(1), song(2), song(3))

        untilReady()

        assertEquals(1, player.currentMediaItemIndex)
        assertTrue(player.isPlaying)
        assertNull(player.playerError)
        assertEquals(listOf("1"), skipped)
    }

    @Test
    fun severalUnplayableSongsInARow_areAllSkipped() {
        start(broken(1), broken(2), song(3))

        untilReady()

        assertEquals(2, player.currentMediaItemIndex)
        assertEquals(listOf("1", "2"), skipped)
    }

    @Test
    fun pausedPlayer_skipsAndStaysPaused() {
        player.setMediaItems(listOf(broken(1), song(2)))
        player.prepare()

        untilReady()

        assertEquals(1, player.currentMediaItemIndex)
        assertFalse(player.playWhenReady)
        assertEquals(listOf("1"), skipped)
    }

    @Test
    fun lastSong_withoutRepeat_keepsTheError() {
        start(song(1), broken(2), startIndex = 1)

        untilStoppedByAnError()

        assertEquals(1, player.currentMediaItemIndex)
        assertEquals(emptyList<String>(), skipped)
    }

    @Test
    fun queueWithNothingPlayable_stopsAfterOneRound() {
        player.repeatMode = Player.REPEAT_MODE_ALL
        start(broken(1), broken(2), broken(3), startIndex = 1)

        untilStoppedByAnError()

        assertNotNull(player.playerError)
        assertEquals(Player.STATE_IDLE, player.playbackState)
        assertEquals(listOf("2", "3"), skipped)
        assertEquals(0, player.currentMediaItemIndex)
    }

    @Test
    fun repeatOne_movesOnInsteadOfRetryingTheSameSong() {
        player.repeatMode = Player.REPEAT_MODE_ONE
        start(broken(1), song(2))

        untilReady()

        assertEquals(1, player.currentMediaItemIndex)
        assertEquals(listOf("1"), skipped)
    }

    @Test
    fun repeatOne_onASingleUnplayableSong_stops() {
        player.repeatMode = Player.REPEAT_MODE_ONE
        start(broken(1))

        untilStoppedByAnError()

        assertNotNull(player.playerError)
        assertEquals(emptyList<String>(), skipped)
    }

    @Test
    fun shuffle_skipsToTheNextSongOfTheShuffledOrder() {
        player.setMediaItems(listOf(song(1), broken(2), song(3)), 1, 0)
        player.setShuffleOrder(DefaultShuffleOrder(intArrayOf(1, 2, 0), 0))
        player.shuffleModeEnabled = true
        player.prepare()
        player.play()

        untilReady()

        assertEquals(2, player.currentMediaItemIndex)
        assertEquals(listOf("2"), skipped)
    }

    @Test
    fun playableSong_startsTheCountAgain() {
        player.repeatMode = Player.REPEAT_MODE_ALL
        start(broken(1), song(2), broken(3))
        untilReady()

        player.seekToDefaultPosition(2)
        RobolectricUtil.runMainLooperUntil { player.currentMediaItemIndex == 1 && player.isPlaying }

        assertEquals(listOf("1", "3", "1"), skipped)
        assertTrue(player.isPlaying)
    }

    @Test
    fun songEndingBeforeAnUnplayableOne_skipsIt_andAnnouncesIt() {
        start(song(1), broken(2), song(3))

        RobolectricUtil.runMainLooperUntil { player.currentMediaItemIndex == 2 && player.isPlaying }

        assertEquals(listOf("2"), skipped)
    }

    @Test
    fun goingBackToAnUnplayableSong_skipsBackwards() {
        start(song(1), broken(2), song(3), startIndex = 2)
        untilReady()

        player.seekToPreviousMediaItem()
        RobolectricUtil.runMainLooperUntil { player.currentMediaItemIndex == 0 && player.isPlaying }

        assertEquals(listOf("2"), skipped)
    }

    @Test
    fun goingForwardToAnUnplayableSong_skipsForwards() {
        start(song(1), broken(2), song(3))
        untilReady()

        player.seekToNextMediaItem()
        RobolectricUtil.runMainLooperUntil { player.currentMediaItemIndex == 2 && player.isPlaying }

        assertEquals(listOf("2"), skipped)
    }

    @Test
    fun goingBackToAnUnplayableFirstSong_keepsTheError() {
        start(broken(1), song(2), startIndex = 1)
        untilReady()

        player.seekToPreviousMediaItem()
        untilStoppedByAnError()

        assertEquals(0, player.currentMediaItemIndex)
        assertEquals(emptyList<String>(), skipped)
    }

    @Test
    fun errorsOfTheSystem_areShownWithoutSkipping() {
        player.setMediaItems(listOf(song(1), song(2)))
        val listener = SkipUnplayableSongs(player) { skipped += it.mediaId }

        listOf(
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
            PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK,
            PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED,
        ).forEach { listener.onPlayerError(PlaybackException(null, null, it)) }

        assertEquals(0, player.currentMediaItemIndex)
        assertEquals(emptyList<String>(), skipped)

        listener.onPlayerError(PlaybackException(null, null, PlaybackException.ERROR_CODE_IO_UNSPECIFIED))

        assertEquals(1, player.currentMediaItemIndex)
        assertEquals(listOf("1"), skipped)
    }

    @Test
    fun userGoingOnAfterAStop_triesOneMoreRound_andStopsAgain() {
        player.repeatMode = Player.REPEAT_MODE_ALL
        start(broken(1), broken(2), broken(3))
        untilStoppedByAnError()
        assertEquals(listOf("1", "2"), skipped)

        player.seekToNextMediaItem()
        untilStoppedByAnError()

        assertEquals(listOf("1", "2", "1", "2"), skipped)
        assertEquals(Player.STATE_IDLE, player.playbackState)
    }

    @Test
    fun newQueue_startsTheCountAgain() {
        start(broken(1), broken(2))
        untilStoppedByAnError()

        start(broken(3), song(4))
        untilReady()

        assertEquals(listOf("1", "3"), skipped)
        assertEquals(1, player.currentMediaItemIndex)
    }

    private fun untilReady() =
        RobolectricUtil.runMainLooperUntil { player.playbackState == Player.STATE_READY }

    private fun untilStoppedByAnError() {
        RobolectricUtil.runMainLooperUntil { player.playerError != null }
        TestPlayerRunHelper.run(player).untilPendingCommandsAreFullyHandled()
    }

    private fun start(vararg items: MediaItem, startIndex: Int = 0) {
        player.setMediaItems(items.toList(), startIndex, 0)
        player.prepare()
        player.play()
    }

    private fun broken(id: Long) = fileItem(id, files.root.resolve("missing-$id.mp3").toURI().toString())

    private fun song(id: Long) = MediaItem.Builder()
        .setMediaId(SongId(id).toMediaId())
        .setMediaMetadata(MediaMetadata.Builder().setTitle("Song $id").build())
        .build()
}
