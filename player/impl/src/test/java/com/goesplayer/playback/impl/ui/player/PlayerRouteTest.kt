package com.goesplayer.playback.impl.ui.player

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.home.StartRoute
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerRoute
import com.goesplayer.playback.PlayerState
import com.goesplayer.playlists.AddToPlaylistRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "pt-rBR-w400dp-h800dp-mdpi")
class PlayerRouteTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val library = FakeLibraryRepository().apply { songs.value = listOf(song(7, title = "Areia")) }
    private val controller = FakePlaybackController(PLAYING)
    private val opened = mutableListOf<Any>()
    private lateinit var navController: NavHostController

    private fun setRoute() {
        composeTestRule.setContent {
            navController = rememberNavController()
            AppTheme {
                NavHost(navController, startDestination = StartRoute) {
                    composable<StartRoute> { Text("start screen") }
                    composable<PlayerRoute> {
                        PlayerRoute(
                            onBack = { navController.navigateUp() },
                            onOpenCollection = { opened += it },
                            onOpenAddToPlaylist = { opened += it },
                            viewModel = viewModel { PlayerViewModel(controller, library) },
                        )
                    }
                    dialog<AddToPlaylistRoute> { Text("add to playlist") }
                }
            }
        }
        open(PlayerRoute)
    }

    private fun open(route: Any) {
        composeTestRule.runOnIdle { navController.navigate(route) }
        composeTestRule.waitForIdle()
    }

    private fun button(description: String) =
        composeTestRule.onNode(hasClickAction() and hasContentDescription(description))

    private fun slider() = composeTestRule.onNodeWithContentDescription("Posição na música")

    private fun click(text: String) {
        composeTestRule.onNode(hasClickAction() and hasText(text)).performClick()
        composeTestRule.waitForIdle()
    }

    private fun sheet() = composeTestRule.onNode(
        SemanticsMatcher("is the options sheet") {
            it.config.getOrNull(SemanticsProperties.PaneTitle)?.startsWith("Opções para") == true
        }
    )

    private fun openOptions() {
        button("Mais opções para Areia").performClick()
        composeTestRule.waitForIdle()
        sheet().assertIsDisplayed()
    }

    @Test
    fun opening_neverShowsTheLoading() {
        composeTestRule.mainClock.autoAdvance = false
        setRoute()

        repeat(40) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.onNode(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo.Indeterminate,
                )
            ).assertDoesNotExist()
        }
        button("Pausar").assertExists()
    }

    @Test
    fun controls_reachThePlayer() {
        setRoute()

        button("Aleatório").performClick().assertExists()
        button("Repetir").performClick()
        button("Música anterior").performClick()
        button("Próxima música").performClick()
        button("Pausar").performClick()
        composeTestRule.waitForIdle()

        button("Tocar").assertExists()
        button("Aleatório").assert(hasStateDescription("Ligado"))
        button("Repetir").assert(hasStateDescription("Uma música"))
        assertEquals(1, controller.skipToPreviousCount)
        assertEquals(1, controller.skipToNextCount)
    }

    @Test
    fun dragging_seeksOnlyWhenReleased() {
        setRoute()

        slider().performTouchInput {
            down(centerLeft.copy(x = 20f))
            moveTo(center)
        }
        composeTestRule.waitForIdle()
        assertEquals(emptyList<Long>(), controller.seekCalls)
        assertEquals(0L, controller.currentPosition)

        slider().performTouchInput { up() }
        composeTestRule.waitForIdle()

        assertEquals(1, controller.seekCalls.size)
        assertEquals(90_000f, controller.seekCalls.single().toFloat(), 12_000f)
    }

    @Test
    fun position_isReadOnlyWhileOnScreen() {
        setRoute()
        assertEquals(1, controller.positionCollectors)
        controller.setPosition(65_000)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Tempo atual: 1 minuto e 5 segundos").assertExists()

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeTestRule.waitForIdle()
        assertEquals(0, controller.positionCollectors)

        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeTestRule.waitForIdle()
        assertEquals(1, controller.positionCollectors)
    }

    @Test
    fun queueCleared_goesBack() {
        setRoute()

        controller.setState(PlayerState())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1_600))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("start screen").assertIsDisplayed()
    }

    @Test
    fun queueCleared_underADialog_goesBackOnlyAfterItCloses() {
        setRoute()
        open(AddToPlaylistRoute(listOf(7)))

        controller.setState(PlayerState())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1_600))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("add to playlist").assertIsDisplayed()

        composeTestRule.runOnIdle {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("start screen").assertIsDisplayed()
        assertTrue(composeTestRule.runOnIdle { navController.previousBackStackEntry == null })
    }

    @Test
    fun albumArtistAndAddToPlaylist_openTheirScreens() {
        setRoute()

        click("Album")
        click("Artist")
        button("Adicionar Areia a uma playlist").performClick()

        assertEquals(
            listOf(SongCollection.ByAlbum(AlbumId(1)), SongCollection.ByArtist(ArtistId(1)), SongId(7)),
            opened,
        )
    }

    @Test
    fun options_closeAndOpenTheirScreens() {
        setRoute()

        listOf("Adicionar à playlist", "Ir para o álbum", "Ir para o artista").forEach { action ->
            openOptions()
            click(action)
            sheet().assertDoesNotExist()
        }

        assertEquals(
            listOf(SongId(7), SongCollection.ByAlbum(AlbumId(1)), SongCollection.ByArtist(ArtistId(1))),
            opened,
        )
    }

    @Test
    fun options_goingBack_closesOnlyTheSheet() {
        setRoute()
        openOptions()

        composeTestRule.runOnIdle {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()

        sheet().assertDoesNotExist()
        button("Pausar").assertIsDisplayed()
        openOptions()
    }

    private companion object {
        val PLAYING = PlayerState(
            nowPlaying = NowPlaying(SongId(7), "Areia", "Artist", null),
            isPlaying = true,
            durationMs = 180_000,
        )
    }
}
