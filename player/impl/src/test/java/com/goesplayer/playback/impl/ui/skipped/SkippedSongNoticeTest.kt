package com.goesplayer.playback.impl.ui.skipped

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.goesplayer.playback.impl.R
import com.goesplayer.library.SongId
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.SkippedSong
import com.goesplayer.core.designsystem.component.UserMessageHostState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SkippedSongNoticeTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val controller = FakePlaybackController()
    private val hostState = UserMessageHostState()

    private fun setNotice() {
        val viewModel = SkippedSongNoticeViewModel(controller)
        composeTestRule.setContent { SkippedSongNotice(hostState, viewModel) }
        composeTestRule.waitForIdle()
    }

    private fun skip(title: String) {
        composeTestRule.runOnIdle { controller.skip(SkippedSong(SongId(7), title)) }
        composeTestRule.waitForIdle()
    }

    private fun moveTo(state: Lifecycle.State) {
        composeTestRule.activityRule.scenario.moveToState(state)
        composeTestRule.waitForIdle()
    }

    private fun shownText(): String? = composeTestRule.runOnIdle { hostState.message?.type }

    private fun clearMessage() = composeTestRule.runOnIdle {
        hostState.message?.let { hostState.onMessageShown(it.id) }
    }

    @Test
    fun skippedSong_inTheForeground_isAnnouncedOnceWithItsTitle() {
        setNotice()

        skip("Maré Alta")

        assertEquals("Não foi possível tocar Maré Alta. A música foi pulada.", shownText())
        clearMessage()
        moveTo(Lifecycle.State.CREATED)
        moveTo(Lifecycle.State.RESUMED)
        assertNull(shownText())
    }

    @Test
    fun skippedSong_inTheBackground_isNotAnnounced_evenWhenTheAppComesBack() {
        setNotice()
        moveTo(Lifecycle.State.CREATED)
        assertEquals(0, controller.skippedSongCollectors)

        skip("Maré Alta")
        moveTo(Lifecycle.State.RESUMED)

        assertNull(shownText())
        assertEquals(1, controller.skippedSongCollectors)
        skip("Vento Sul")
        assertEquals("Não foi possível tocar Vento Sul. A música foi pulada.", shownText())
    }

    @Test
    fun skippedSongWithoutATitle_isStillAnnounced() {
        setNotice()

        skip(" ")

        assertEquals(composeTestRule.activity.getString(R.string.skipped_untitled_song_message), shownText())
    }
}
