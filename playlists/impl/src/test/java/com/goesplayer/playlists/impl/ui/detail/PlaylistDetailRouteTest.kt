package com.goesplayer.playlists.impl.ui.detail

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.FakePlaylistRepository.Entry
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistsRoute
import com.goesplayer.core.designsystem.component.UserMessageHostState
import com.goesplayer.core.designsystem.component.rememberUserMessageHostState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "pt-rBR-w360dp-h640dp-mdpi")
class PlaylistDetailRouteTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val restorationTester = StateRestorationTester(composeTestRule)
    private val playlist = Playlist(PlaylistId(3), "Domingo", songCount = 0)
    private val library = FakeLibraryRepository().apply {
        songs.value = listOf(song(5, title = "Areia"), song(7, title = "Fim de Tarde"))
    }
    private val playlists = FakePlaylistRepository(library).apply {
        playlists.value = listOf(playlist)
        entries.value = mapOf(playlist.id to listOf(Entry(0, SongId(5)), Entry(4, SongId(7)), Entry(7, SongId(5))))
    }
    private val controller = FakePlaybackController()
    private val opened = mutableListOf<Any>()
    private lateinit var navController: NavHostController
    private lateinit var hostState: UserMessageHostState

    private fun setRoute() {
        restorationTester.setContent {
            navController = rememberNavController()
            hostState = rememberUserMessageHostState()
            AppTheme {
                NavHost(navController, startDestination = PlaylistsRoute) {
                    composable<PlaylistsRoute> { Text("playlists screen") }
                    composable<PlaylistDetailRoute> {
                        PlaylistDetailRoute(
                            userMessageHostState = hostState,
                            onBack = { navController.navigateUp() },
                            onOpenCollection = { opened += it },
                            onOpenAddToPlaylist = { opened += it },
                            viewModel = viewModel {
                                PlaylistDetailViewModel(createSavedStateHandle(), playlists, controller)
                            },
                        )
                    }
                    dialog<AddToPlaylistRoute> { Text("add to playlist") }
                }
            }
        }
        open(PlaylistDetailRoute(playlist.id.value))
    }

    private fun open(route: Any) {
        composeTestRule.runOnIdle { navController.navigate(route) }
        composeTestRule.waitForIdle()
    }

    private fun songs(title: String) = composeTestRule.onAllNodes(
        hasClickAction() and hasContentDescription("$title, ", substring = true)
    )

    private fun options(title: String) =
        composeTestRule.onAllNodes(hasContentDescription("Mais opções para $title"))

    private fun click(text: String) {
        composeTestRule.onNode(hasClickAction() and hasText(text)).performClick()
        composeTestRule.waitForIdle()
    }

    private fun requestDelete() {
        composeTestRule.onNodeWithContentDescription("Mais opções da playlist").performClick()
        click("Excluir playlist")
    }

    private fun sheet() = composeTestRule.onNode(
        SemanticsMatcher("is the options sheet") {
            it.config.getOrNull(SemanticsProperties.PaneTitle)?.startsWith("Opções para") == true
        }
    )

    private fun assertShowsTheList() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("playlists screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Domingo").assertDoesNotExist()
        composeTestRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun buttonsAndSongs_playTheEntries() {
        setRoute()

        click("Tocar")
        click("Aleatório")
        songs("Areia")[1].performClick()

        val queue = songIds(5, 7, 5)
        assertEquals(listOf(PlayCall(queue, 0), PlayCall(queue, 2)), controller.playCalls)
        assertEquals(listOf(queue), controller.playShuffledCalls)
    }

    @Test
    fun actions_closeTheSheetAndNavigate() {
        setRoute()

        listOf("Adicionar à playlist", "Ir para o álbum", "Ir para o artista").forEach { action ->
            options("Fim de Tarde")[0].performClick()
            sheet().assertIsDisplayed()
            click(action)
            sheet().assertDoesNotExist()
        }

        assertEquals(
            listOf<Any>(
                SongId(7),
                SongCollection.ByAlbum(AlbumId(1)),
                SongCollection.ByArtist(ArtistId(1)),
            ),
            opened,
        )
    }

    @Test
    fun clickingOutsideTheSheet_closesIt() {
        setRoute()
        options("Areia")[0].performClick()

        composeTestRule.onNode(isDialog()).performTouchInput { down(center.copy(y = 20f)); up() }
        composeTestRule.waitForIdle()

        sheet().assertDoesNotExist()
    }

    @Test
    fun remove_asksAndTakesOutOnlyTheChosenEntry() {
        setRoute()
        options("Areia")[1].performClick()
        composeTestRule.onNodeWithText("Remover da playlist").performScrollTo()
        click("Remover da playlist")
        sheet().assertDoesNotExist()
        assertEquals(songIds(5, 7, 5), playlists.songsIn(playlist.id))

        click("Remover da playlist")

        assertEquals(listOf(Entry(0, SongId(5)), Entry(4, SongId(7))), playlists.entries.value[playlist.id])
        composeTestRule.onNode(isDialog()).assertDoesNotExist()
        songs("Areia").assertCountEquals(1)
    }

    @Test
    fun remove_ofTheLastSong_showsTheEmptyState() {
        playlists.entries.value = mapOf(playlist.id to listOf(Entry(0, SongId(5))))
        setRoute()

        options("Areia")[0].performClick()
        click("Remover da playlist")
        click("Remover da playlist")

        composeTestRule.onNodeWithText("Nenhuma música").assertIsDisplayed()
    }

    @Test
    fun remove_cancelled_keepsTheSong() {
        setRoute()
        options("Areia")[0].performClick()
        click("Remover da playlist")

        click("Cancelar")

        composeTestRule.onNode(isDialog()).assertDoesNotExist()
        assertEquals(songIds(5, 7, 5), playlists.songsIn(playlist.id))
    }

    @Test
    fun delete_goesBackToTheList_withTheMessage() {
        setRoute()
        val gate = CompletableDeferred<Unit>().also { playlists.deleteGate = it }
        requestDelete()

        click("Excluir playlist")
        composeTestRule.onNodeWithText("Domingo").assertIsDisplayed()
        assertNull(hostState.message)

        gate.complete(Unit)
        assertShowsTheList()
        assertEquals("Playlist excluída com sucesso", hostState.message?.type)
        assertEquals(listOf(playlist.id), playlists.deleted)
    }

    @Test
    fun deleteMessage_isShownOnce_evenAfterRecreating() {
        setRoute()
        requestDelete()
        click("Excluir playlist")
        val shown = hostState.message!!

        restorationTester.emulateSavedInstanceStateRestore()
        assertEquals(shown, hostState.message)
        composeTestRule.runOnIdle { hostState.onMessageShown(shown.id) }
        restorationTester.emulateSavedInstanceStateRestore()

        assertShowsTheList()
        assertNull(hostState.message)
    }

    @Test
    fun delete_cancelled_keepsThePlaylist() {
        setRoute()
        requestDelete()

        click("Cancelar")

        composeTestRule.onNode(isDialog()).assertDoesNotExist()
        composeTestRule.onNodeWithText("Domingo").assertIsDisplayed()
        assertEquals(emptyList<PlaylistId>(), playlists.deleted)
    }

    @Test
    fun deletedHere_behindAnotherDialog_waitsForItToClose() {
        setRoute()
        val gate = CompletableDeferred<Unit>().also { playlists.deleteGate = it }
        requestDelete()
        click("Excluir playlist")
        open(AddToPlaylistRoute(listOf(5)))

        gate.complete(Unit)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("add to playlist").assertIsDisplayed()
        assertNull(hostState.message)

        composeTestRule.runOnIdle { navController.popBackStack<AddToPlaylistRoute>(inclusive = true) }
        assertShowsTheList()
        assertEquals("Playlist excluída com sucesso", hostState.message?.type)
    }

    @Test
    fun menu_survivesRecreating() {
        setRoute()
        composeTestRule.onNodeWithContentDescription("Mais opções da playlist").performClick()

        restorationTester.emulateSavedInstanceStateRestore()

        click("Excluir playlist")
        composeTestRule.onNodeWithText("Excluir “Domingo”?").assertIsDisplayed()
    }

    @Test
    fun removing_whileTheSheetCloses_keepsTheConfirmation() {
        setRoute()
        options("Areia")[0].performClick()
        sheet().assertIsDisplayed()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNode(isDialog()).performTouchInput { down(center.copy(y = 20f)); up() }
        composeTestRule.mainClock.advanceTimeBy(150)

        composeTestRule.onNode(hasClickAction() and hasText("Remover da playlist"))
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        sheet().assertDoesNotExist()
        composeTestRule.onNodeWithText("Remover “Areia”?").assertIsDisplayed()
    }

    @Test
    fun deletedSomewhereElse_goesBackWithoutAMessage() {
        setRoute()
        options("Areia")[0].performClick()

        runBlocking { playlists.deletePlaylist(playlist.id) }

        assertShowsTheList()
        assertNull(hostState.message)
    }

    @Test
    fun goneBehindTheAddDialog_waitsForItToClose() {
        setRoute()
        open(AddToPlaylistRoute(listOf(5)))

        runBlocking { playlists.deletePlaylist(playlist.id) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("add to playlist").assertIsDisplayed()

        composeTestRule.runOnIdle { navController.popBackStack<AddToPlaylistRoute>(inclusive = true) }
        assertShowsTheList()
    }
}
