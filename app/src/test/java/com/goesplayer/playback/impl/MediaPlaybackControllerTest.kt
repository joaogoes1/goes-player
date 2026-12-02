package com.goesplayer.playback.impl

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.media3.test.utils.robolectric.TestPlayerRunHelper
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.library.SongId
import com.goesplayer.library.songIds
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlaybackError
import com.goesplayer.playback.RepeatMode
import com.goesplayer.playback.SkippedSong
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MediaPlaybackControllerTest {

    @get:Rule
    val files = TemporaryFolder()

    private val player: ExoPlayer = TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
        .setMediaSourceFactory(FileOrFakeMediaSourceFactory(ApplicationProvider.getApplicationContext()))
        .build()
        .also {
            it.addListener(RetryOnSeekAfterError(it))
            it.shuffleFromTheCurrentSong()
        }

    @After
    fun tearDown() {
        player.release()
    }

    @Test
    fun play_setsWholeQueueAndStartsFromStartIndex() = runTest {
        val controller = controller(connectedTo(player))

        controller.play(songIds(10, 20, 30), startIndex = 1)
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)

        assertEquals(listOf("10", "20", "30"), player.mediaIds())
        assertEquals(1, player.currentMediaItemIndex)
        assertTrue(player.isPlaying)
    }

    @Test
    fun play_theCurrentSongOfTheSameQueue_keepsPlayingWhereItIs() = runTest {
        val controller = controller(connectedTo(player))
        playResolved(songIds(10, 20, 30), startIndex = 1)
        player.seekTo(1, 3_000)

        controller.play(songIds(10, 20, 30), startIndex = 1)

        assertEquals(1, player.currentMediaItemIndex)
        assertTrue(player.currentPosition >= 3_000)
        assertTrue(player.playWhenReady)
    }

    @Test
    fun play_theCurrentSongOfTheSameQueue_resumesWhenPaused() = runTest {
        val controller = controller(connectedTo(player))
        playResolved(songIds(10, 20, 30), startIndex = 1)
        player.seekTo(1, 3_000)
        player.pause()

        controller.play(songIds(10, 20, 30), startIndex = 1)

        assertTrue(player.playWhenReady)
        assertTrue(player.currentPosition >= 3_000)
    }

    @Test
    fun play_theFirstSongWhileTheShuffledQueueResolves_replacesTheQueue() = runTest {
        val controller = controller(connectedTo(player))
        controller.playShuffled(songIds(10, 20, 30))
        player.seekTo(0, 3_000)

        controller.play(songIds(10, 20, 30), startIndex = 0)

        assertEquals(0, player.currentMediaItemIndex)
        assertEquals(0, player.currentPosition)
        assertTrue(player.playWhenReady)
    }

    @Test
    fun play_anotherSongOrQueue_replacesTheQueue() = runTest {
        val controller = controller(connectedTo(player))
        playResolved(songIds(10, 20, 30), startIndex = 1)
        player.seekTo(1, 3_000)

        controller.play(songIds(10, 20, 30), startIndex = 2)
        assertEquals(2, player.currentMediaItemIndex)
        assertEquals(0, player.currentPosition)

        controller.play(songIds(20, 30), startIndex = 1)
        assertEquals(listOf("20", "30"), player.mediaIds())
        assertEquals(1, player.currentMediaItemIndex)
    }

    @Test
    fun playShuffled_turnsShuffleOnAndPlaysTheWholeQueue() = runTest {
        val controller = controller(connectedTo(player))

        controller.playShuffled(songIds(10, 20, 30))
        assertEquals(0, player.currentPosition)
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)

        assertEquals(listOf("10", "20", "30"), player.mediaIds())
        assertTrue(player.shuffleModeEnabled)
        assertTrue(player.isPlaying)
    }

    @Test
    fun playShuffled_startsTheRandomOrder_soEverySongPlaysOnce() = runTest {
        val controller = controller(connectedTo(player))

        repeat(20) {
            controller.playShuffled(List(10) { SongId(it.toLong()) })

            val played = mutableListOf(player.currentMediaItemIndex)
            while (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                played += player.currentMediaItemIndex
            }
            assertEquals((0 until 10).toSet(), played.toSet())
            assertEquals(10, played.size)
        }
    }

    @Test
    fun playShuffled_doesNotAlwaysStartAtTheSameSong() = runTest {
        val controller = controller(connectedTo(player))

        val starts = List(40) {
            controller.playShuffled(List(10) { SongId(it.toLong()) })
            player.currentMediaItemIndex
        }

        assertTrue("$starts", starts.distinct().size > 1)
    }

    @Test
    fun playShuffled_theSameQueueAgain_startsOver() = runTest {
        val controller = controller(connectedTo(player))
        controller.playShuffled(songIds(10))
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)
        player.seekTo(3_000)
        player.pause()

        controller.playShuffled(songIds(10))

        assertEquals(0, player.currentPosition)
        assertTrue(player.playWhenReady)
        assertTrue(player.shuffleModeEnabled)
    }

    @Test
    fun playShuffled_anEmptyQueue_keepsWhatIsPlaying() = runTest {
        val controller = controller(connectedTo(player))
        controller.play(songIds(10, 20), startIndex = 1)
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)

        controller.playShuffled(emptyList())

        assertEquals(listOf("10", "20"), player.mediaIds())
        assertEquals(1, player.currentMediaItemIndex)
        assertTrue(player.isPlaying)
        assertFalse(player.shuffleModeEnabled)
    }

    @Test
    fun play_withShuffleOn_startsAtTheClickedSongAndKeepsShuffle() = runTest {
        val controller = controller(connectedTo(player))
        controller.playShuffled(songIds(10, 20, 30))

        controller.play(songIds(10, 20, 30, 40), startIndex = 2)

        assertEquals(2, player.currentMediaItemIndex)
        assertTrue(player.shuffleModeEnabled)
        assertTrue(player.playWhenReady)
    }

    @Test
    fun play_withShuffleOn_playsTheClickedSongFirst_andThenEveryOtherOnce() = runTest {
        val controller = controller(connectedTo(player))
        controller.toggleShuffle()

        repeat(3) {
            for (startIndex in 0 until 5) {
                controller.play(songIds(10, 20, 30, 40, 50), startIndex)

                val played = mutableListOf(player.currentMediaItemIndex)
                while (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    played += player.currentMediaItemIndex
                }
                assertEquals(startIndex, played.first())
                assertEquals((0 until 5).toList(), played.sorted())
                assertTrue(player.shuffleModeEnabled)
            }
        }
    }

    @Test
    fun play_withShuffleOnAndRepeatOff_endsAfterEverySongPlayedOnce() = runTest {
        val controller = controller(connectedTo(player))
        controller.toggleShuffle()
        val played = mutableListOf<String>()
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mediaItem?.let { played += it.mediaId }
            }
        })

        controller.play(songIds(10, 20, 30, 40, 50), startIndex = 2)
        TestPlayerRunHelper.run(player).untilState(Player.STATE_ENDED)

        assertEquals("30", played.first())
        assertEquals(listOf("10", "20", "30", "40", "50"), played.sorted())
        assertTrue(player.shuffleModeEnabled)
    }

    @Test
    fun play_theCurrentSongOfTheSameQueue_withShuffleOn_keepsPlayingWhereItIs() = runTest {
        val controller = controller(connectedTo(player))
        controller.toggleShuffle()
        playResolved(songIds(10, 20, 30), startIndex = 1)
        player.seekTo(1, 3_000)

        controller.play(songIds(10, 20, 30), startIndex = 1)

        assertEquals(1, player.currentMediaItemIndex)
        assertTrue(player.currentPosition >= 3_000)
        assertTrue(player.playWhenReady)
    }

    @Test
    fun toggleShuffle_onMidSong_keepsTheCurrentSongFirst_andPlaysEveryOtherAfterIt() = runTest {
        val controller = controller(connectedTo(player))
        playResolved(songIds(10, 20, 30, 40, 50), startIndex = 0)

        repeat(3) { round ->
            player.seekTo(3, 3_000)
            if (round > 0) controller.toggleShuffle()
            controller.toggleShuffle()

            assertTrue(player.shuffleModeEnabled)
            assertEquals(3, player.currentMediaItemIndex)
            assertTrue(player.currentPosition >= 3_000)
            assertFalse(player.hasPreviousMediaItem())
            val played = mutableListOf(player.currentMediaItemIndex)
            while (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                played += player.currentMediaItemIndex
            }
            assertEquals((0 until 5).toList(), played.sorted())
        }
    }

    @Test
    fun afterEveryoneStopsObserving_commandsGoToANewConnection() = runTest {
        val reconnected = TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
        val connections = ArrayDeque(listOf<Player>(player, reconnected))
        val controller = controller(flow { emit(connections.removeFirst()); awaitCancellation() })
        val observer = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        controller.toggleShuffle()

        observer.cancel()
        advanceTimeBy(11_000)
        controller.toggleShuffle()

        assertTrue(player.shuffleModeEnabled)
        assertTrue(reconnected.shuffleModeEnabled)
        reconnected.release()
    }

    @Test
    fun commandsSentBeforeConnecting_runInOrderOnceConnected() = runTest {
        val connection = CompletableDeferred<Player>()
        val controller = controller(flow { emit(connection.await()); awaitCancellation() })

        controller.play(songIds(1, 2, 3), startIndex = 0)
        controller.skipToNext()
        controller.toggleShuffle()
        assertEquals(0, player.mediaItemCount)

        connection.complete(player)

        assertEquals(listOf("1", "2", "3"), player.mediaIds())
        assertEquals(1, player.currentMediaItemIndex)
        assertTrue(player.shuffleModeEnabled)
    }

    @Test
    fun togglePlayPause_onRestoredQueue_preparesAndPlays() = runTest {
        player.setMediaItems(listOf(songItem(1), songItem(2)), 1, 4_000)
        val controller = controller(connectedTo(player))

        controller.togglePlayPause()
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)

        assertTrue(player.isPlaying)
        assertEquals(1, player.currentMediaItemIndex)

        controller.togglePlayPause()

        assertFalse(player.playWhenReady)
    }

    @Test
    fun skipToPrevious_andSeekTo_moveThePlayer() = runTest {
        player.setMediaItems(listOf(songItem(1), songItem(2)), 1, 0)
        val controller = controller(connectedTo(player))

        controller.skipToPrevious()
        controller.seekTo(3_000)

        assertEquals(0, player.currentMediaItemIndex)
        assertEquals(3_000, player.currentPosition)
    }

    @Test
    fun unresolvedNextSong_keepsShowingTheLastResolvedOne() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        player.setMediaItem(songItem(7, title = "Song", artist = "Artist"))
        deliverPlayerEvents()

        player.setMediaItem(songItem(8))
        deliverPlayerEvents()
        assertEquals(NowPlaying(SongId(7), "Song", "Artist", null), controller.state.value.nowPlaying)

        player.setMediaItem(songItem(8, title = "Next", artist = "Other"))
        deliverPlayerEvents()
        assertEquals(NowPlaying(SongId(8), "Next", "Other", null), controller.state.value.nowPlaying)
    }

    @Test
    fun cycleRepeatMode_goesOffOneAllOff() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }

        val modes = List(4) {
            controller.cycleRepeatMode()
            deliverPlayerEvents()
            controller.state.value.repeatMode
        }

        assertEquals(listOf(RepeatMode.One, RepeatMode.All, RepeatMode.Off, RepeatMode.One), modes)
    }

    @Test
    fun state_followsThePlayer() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }

        controller.toggleShuffle()
        player.setMediaItem(songItem(7, title = "Song"))
        controller.togglePlayPause()
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)
        deliverPlayerEvents()

        val state = controller.state.value
        assertEquals(SongId(7), state.nowPlaying?.songId)
        assertTrue(state.isPlaying)
        assertTrue(state.shuffleEnabled)
        assertTrue(state.durationMs > 0)
    }

    @Test
    fun state_mapsMetadataOfTheCurrentSong() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }

        player.setMediaItem(songItem(7, title = "Song", artist = "Artist", artwork = "content://art/7"))
        deliverPlayerEvents()

        assertEquals(NowPlaying(SongId(7), "Song", "Artist", "content://art/7"), controller.state.value.nowPlaying)
    }

    @Test
    fun state_withoutSongId_hasNoNowPlaying() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }

        player.setMediaItem(songItem(7, title = "Song"))
        deliverPlayerEvents()
        player.setMediaItem(
            MediaItem.Builder()
                .setMediaId("not-a-song")
                .setMediaMetadata(MediaMetadata.Builder().setTitle("Other").build())
                .build()
        )
        deliverPlayerEvents()

        assertNull(controller.state.value.nowPlaying)
    }

    @Test
    fun clearedQueue_forgetsTheLastResolvedSong() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        player.setMediaItem(songItem(7, title = "Song"))
        deliverPlayerEvents()

        player.clearMediaItems()
        deliverPlayerEvents()
        player.setMediaItem(songItem(8))
        deliverPlayerEvents()

        assertNull(controller.state.value.nowPlaying)
    }

    @Test
    fun position_followsSeeks() = runTest {
        player.setMediaItem(songItem(1))
        val controller = controller(connectedTo(player))

        controller.seekTo(2_500)

        assertEquals(2_500, controller.position.first())
    }

    @Test
    fun missingFile_isReportedAsUnavailable_andTheQueueStaysOnIt() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        player.setMediaItems(listOf(fileItem(1, missingFile()), songItem(2, title = "Next")))
        player.prepare()
        player.play()

        TestPlayerRunHelper.run(player).untilPlayerError()
        deliverPlayerEvents()

        val state = controller.state.value
        assertEquals(PlaybackError.FileUnavailable, state.error)
        assertEquals(SongId(1), state.nowPlaying?.songId)
        assertFalse(state.isPlaying)
        assertEquals(Player.STATE_IDLE, player.playbackState)
        assertEquals(0, player.currentMediaItemIndex)
    }

    @Test
    fun corruptFile_isReportedAsUnsupported() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }

        failOn(fileItem(1, corruptFile()))

        assertEquals(PlaybackError.UnsupportedFormat, controller.state.value.error)
    }

    @Test
    fun errorBeforeObserving_isReported() = runTest {
        failOn(fileItem(1, missingFile()))
        val controller = controller(connectedTo(player))

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }

        assertEquals(PlaybackError.FileUnavailable, controller.state.value.error)
    }

    @Test
    fun skipToNext_afterAnError_playsTheNextSong() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        failOn(fileItem(1, missingFile()), songItem(2, title = "Next"))

        controller.skipToNext()
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)
        deliverPlayerEvents()

        assertEquals(1, player.currentMediaItemIndex)
        assertTrue(player.isPlaying)
        assertNull(controller.state.value.error)
        assertEquals(SongId(2), controller.state.value.nowPlaying?.songId)
    }

    @Test
    fun skipToPrevious_afterAnError_playsThePreviousSong() = runTest {
        val controller = controller(connectedTo(player))
        failOn(songItem(1, title = "Previous"), fileItem(2, missingFile()), startIndex = 1)

        controller.skipToPrevious()
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)

        assertEquals(0, player.currentMediaItemIndex)
        assertTrue(player.isPlaying)
    }

    @Test
    fun skipToNext_afterAnErrorOnTheLastSong_staysOnIt() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        failOn(fileItem(1, missingFile()))

        controller.skipToNext()
        deliverPlayerEvents()

        assertEquals(Player.STATE_IDLE, player.playbackState)
        assertEquals(PlaybackError.FileUnavailable, controller.state.value.error)
    }

    @Test
    fun togglePlayPause_afterAnError_triesTheSongAgain() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        failOn(fileItem(1, missingFile()))

        controller.togglePlayPause()
        TestPlayerRunHelper.run(player).untilState(Player.STATE_BUFFERING)
        deliverPlayerEvents()
        assertNull(controller.state.value.error)
        assertTrue(player.playWhenReady)

        TestPlayerRunHelper.run(player).untilPlayerError()
        deliverPlayerEvents()
        assertEquals(PlaybackError.FileUnavailable, controller.state.value.error)
    }

    @Test
    fun skippingAnErrorOnThePlayer_leavesNoErrorForTheNextObserver() = runTest {
        val controller = controller(connectedTo(player))
        val observer = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        failOn(fileItem(1, missingFile()), songItem(2, title = "Next"))
        assertEquals(PlaybackError.FileUnavailable, controller.state.value.error)
        observer.cancel()
        advanceTimeBy(6_000)

        player.seekToNextMediaItem()
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        deliverPlayerEvents()

        assertEquals(SongId(2), controller.state.value.nowPlaying?.songId)
        assertNull(controller.state.value.error)
    }

    @Test
    fun hasNext_followsTheQueueAndRepeatMode() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        fun hasNext(): Boolean {
            deliverPlayerEvents()
            return controller.state.value.hasNext
        }

        player.setMediaItems(listOf(songItem(1, title = "A"), songItem(2, title = "B")))
        assertTrue(hasNext())
        player.seekToNextMediaItem()
        assertFalse(hasNext())
        player.repeatMode = Player.REPEAT_MODE_ONE
        assertFalse(hasNext())
        player.repeatMode = Player.REPEAT_MODE_ALL
        assertTrue(hasNext())
        player.setMediaItem(songItem(1, title = "A"))
        assertFalse(hasNext())
    }

    @Test
    fun hasNext_followsTheShuffledOrder() = runTest {
        val controller = controller(connectedTo(player))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect {} }
        fun hasNext(): Boolean {
            deliverPlayerEvents()
            return controller.state.value.hasNext
        }
        player.setMediaItems(List(3) { songItem(it.toLong(), title = "Song $it") }, 2, 0)
        assertFalse(hasNext())

        player.shuffleModeEnabled = true
        player.setShuffleOrder(DefaultShuffleOrder(intArrayOf(2, 0, 1), 0))
        assertTrue(hasNext())
        player.seekTo(1, 0)
        assertFalse(hasNext())
        player.seekTo(0, 0)
        assertTrue(hasNext())
    }

    @Test
    fun skippedSongs_arriveWhileObserved_andKeepThePlayerConnected() = runTest {
        val session = MutableSharedFlow<SkippedSong>(extraBufferCapacity = 1)
        var connections = 0
        val controller = controller(
            flow {
                connections++
                emit(player)
                awaitCancellation()
            },
            session,
        )
        session.tryEmit(SkippedSong(SongId(1), "Before"))
        val received = mutableListOf<SkippedSong>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.skippedSongs.toList(received) }
        session.tryEmit(SkippedSong(SongId(2), "Broken"))
        advanceTimeBy(11_000)
        session.tryEmit(SkippedSong(SongId(3), "Later"))

        assertEquals(1, connections)
        assertEquals(listOf(SkippedSong(SongId(2), "Broken"), SkippedSong(SongId(3), "Later")), received)
    }

    private fun failOn(vararg items: MediaItem, startIndex: Int = 0) {
        player.setMediaItems(items.toList(), startIndex, 0)
        player.prepare()
        player.play()
        TestPlayerRunHelper.run(player).untilPlayerError()
        deliverPlayerEvents()
    }

    private fun missingFile(): String = files.root.resolve("missing.mp3").toURI().toString()

    private fun corruptFile(): String {
        val file = files.newFile("corrupt.mp3")
        file.writeBytes(Random(7).nextBytes(64 * 1024))
        return file.toURI().toString()
    }

    private fun playResolved(queue: List<SongId>, startIndex: Int) {
        player.setMediaItems(queue.map { songItem(it.value, title = "Song ${it.value}") }, startIndex, 0)
        player.prepare()
        player.play()
        TestPlayerRunHelper.run(player).untilState(Player.STATE_READY)
    }

    private fun TestScope.controller(
        connection: Flow<Player>,
        skippedSongs: Flow<SkippedSong> = emptyFlow(),
    ) = MediaPlaybackController(
        playerConnection = connection,
        applicationScope = backgroundScope,
        mainDispatcher = UnconfinedTestDispatcher(testScheduler),
        sessionSkippedSongs = skippedSongs,
    )

    // The test player delivers onEvents through its fake clock, not right away.
    private fun deliverPlayerEvents() = TestPlayerRunHelper.run(player).untilPendingCommandsAreFullyHandled()

    private fun connectedTo(player: Player): Flow<Player> = flow {
        emit(player)
        awaitCancellation()
    }

    private fun songItem(
        id: Long,
        title: String? = null,
        artist: String? = null,
        artwork: String? = null,
    ) = MediaItem.Builder()
        .setMediaId(SongId(id).toMediaId())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setArtworkUri(artwork?.let(Uri::parse))
                .build()
        )
        .build()

    private fun Player.mediaIds() = List(mediaItemCount) { getMediaItemAt(it).mediaId }
}
