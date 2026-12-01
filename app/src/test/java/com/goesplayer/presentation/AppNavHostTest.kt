package com.goesplayer.presentation

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.home.StartRoute
import com.goesplayer.library.ArtistId
import com.goesplayer.library.CollectionRoute
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.LibraryRoute
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.collection.CollectionScreen
import com.goesplayer.library.impl.ui.collection.CollectionUiState
import com.goesplayer.library.impl.ui.library.LibraryScreen
import com.goesplayer.library.impl.ui.library.LibrarySection
import com.goesplayer.library.song
import com.goesplayer.library.toRoute
import com.goesplayer.playback.PlayerRoute
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistsRoute
import com.goesplayer.playlists.impl.ui.addtoplaylist.AddToPlaylistRoute
import com.goesplayer.playlists.impl.ui.addtoplaylist.AddToPlaylistViewModel
import com.goesplayer.presentation.components.UserMessageHostState
import com.goesplayer.presentation.components.rememberUserMessageHostState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class AppNavHostTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val restorationTester by lazy { StateRestorationTester(composeTestRule) }
    private lateinit var state: AppNavigationState
    private var miniPlayerAppeared = false
    private var collectionGone by mutableStateOf(false)

    private val library = FakeLibraryRepository().apply { songs.value = listOf(song(1)) }
    private val playlists = FakePlaylistRepository(library).apply { playlists.value = listOf(PLAYLIST) }
    private lateinit var userMessageHostState: UserMessageHostState

    @Before
    fun setUp() {
        restorationTester.setContent {
            state = rememberAppNavigationState()
            userMessageHostState = rememberUserMessageHostState()
            AppTheme {
                AppNavHost(
                    navigationState = state,
                    userMessageHostState = userMessageHostState,
                    miniPlayer = {
                        SideEffect { miniPlayerAppeared = true }
                        Box(
                            Modifier
                                .testTag("mini")
                                .fillMaxWidth()
                                .height(56.dp)
                        )
                    },
                ) {
                    testGraph()
                }
            }
        }
    }

    private fun NavGraphBuilder.testGraph() {
        composable<StartRoute> { Text("start screen") }
        composable<LibraryRoute> { LibraryScreen { section -> Text("section ${section.name}") } }
        composable<CollectionRoute> {
            if (collectionGone) GoneCollection() else Text("collection screen")
        }
        composable<PlaylistsRoute> { Text("playlists screen") }
        composable<PlaylistDetailRoute> { Text("playlist screen") }
        composable<PlayerRoute> { Text("player screen") }
        dialog<AddToPlaylistRoute> {
            AddToPlaylistRoute(
                userMessageHostState = userMessageHostState,
                onFinish = { state.navController.popBackStack<AddToPlaylistRoute>(inclusive = true) },
                viewModel = viewModel { AddToPlaylistViewModel(createSavedStateHandle(), playlists, library) },
            )
        }
    }

    @Composable
    private fun GoneCollection() {
        CollectionScreen(
            uiState = CollectionUiState.Gone,
            onBack = { state.navController.navigateUp() },
            onPlayClick = {},
            onShuffleClick = {},
            onSongClick = {},
            onSongOptionsClick = {},
            onAddToPlaylistClick = {},
            onAlbumClick = {},
            onArtistClick = {},
            onDismissOptions = {},
        )
    }

    private fun addToPlaylist() {
        composeTestRule.onNodeWithText(PLAYLIST.name).performClick()
        composeTestRule.onNodeWithText(text(R.string.confirm)).performClick()
    }

    private fun text(@StringRes id: Int) = composeTestRule.activity.getString(id)

    private fun destination(destination: TopLevelDestination) = composeTestRule.onNode(
        hasText(text(destination.label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    )

    private fun goTo(destination: TopLevelDestination) {
        destination(destination).performClick()
        composeTestRule.waitForIdle()
    }

    private fun open(route: Any) {
        composeTestRule.runOnIdle { state.navController.navigate(route) }
        composeTestRule.waitForIdle()
    }

    private fun pressBack() {
        composeTestRule.runOnIdle { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
    }

    private fun selectSection(section: LibrarySection) {
        composeTestRule.onNodeWithText(text(section.title)).performClick()
        composeTestRule.waitForIdle()
    }

    private fun assertShows(content: String) = composeTestRule.onNodeWithText(content).assertIsDisplayed()

    private fun assertSelected(selected: TopLevelDestination) {
        TopLevelDestination.entries.forEach {
            if (it == selected) destination(it).assertIsSelected() else destination(it).assertIsNotSelected()
        }
    }

    private fun assertBars(visible: Boolean) {
        composeTestRule.waitForIdle()
        if (visible) {
            composeTestRule.onNodeWithTag("mini").assertIsDisplayed()
            destination(TopLevelDestination.Start).assertIsDisplayed()
        } else {
            composeTestRule.onNodeWithTag("mini").assertDoesNotExist()
            destination(TopLevelDestination.Start).assertDoesNotExist()
        }
    }

    private fun finishSnackbar() {
        composeTestRule.mainClock.advanceTimeBy(10_000)
        composeTestRule.waitForIdle()
    }

    @Test
    fun startsOnTheStartDestination() {
        assertShows("start screen")
        assertSelected(TopLevelDestination.Start)
        assertBars(visible = true)
    }

    @Test
    fun clickingADestination_opensIt() {
        goTo(TopLevelDestination.Library)
        assertShows("section Songs")
        assertSelected(TopLevelDestination.Library)

        goTo(TopLevelDestination.Playlists)
        assertShows("playlists screen")
        assertSelected(TopLevelDestination.Playlists)

        goTo(TopLevelDestination.Start)
        assertShows("start screen")
        assertSelected(TopLevelDestination.Start)
    }

    @Test
    fun back_fromLibraryAndPlaylists_goesToStart() {
        goTo(TopLevelDestination.Library)
        pressBack()
        assertShows("start screen")
        assertSelected(TopLevelDestination.Start)

        goTo(TopLevelDestination.Library)
        goTo(TopLevelDestination.Playlists)
        pressBack()
        assertShows("start screen")
        assertSelected(TopLevelDestination.Start)
    }

    @Test
    fun back_fromStart_leavesTheApp() {
        goTo(TopLevelDestination.Library)
        goTo(TopLevelDestination.Start)

        pressBack()

        assertTrue(composeTestRule.activity.isFinishing)
    }

    @Test
    fun eachDestination_keepsItsOwnStack() {
        goTo(TopLevelDestination.Library)
        open(COLLECTION)
        goTo(TopLevelDestination.Playlists)
        open(PlaylistDetailRoute(7))

        goTo(TopLevelDestination.Library)
        assertShows("collection screen")
        assertSelected(TopLevelDestination.Library)

        goTo(TopLevelDestination.Start)
        assertShows("start screen")

        goTo(TopLevelDestination.Library)
        assertShows("collection screen")

        goTo(TopLevelDestination.Playlists)
        assertShows("playlist screen")
        assertSelected(TopLevelDestination.Playlists)

        pressBack()
        assertShows("playlists screen")
        pressBack()
        assertShows("start screen")
    }

    @Test
    fun goingBackAndForthManyTimes_neverShowsAnotherDestination() {
        repeat(3) {
            goTo(TopLevelDestination.Library)
            assertShows("section Songs")
            goTo(TopLevelDestination.Start)
            assertShows("start screen")
            goTo(TopLevelDestination.Playlists)
            assertShows("playlists screen")
            goTo(TopLevelDestination.Start)
            assertShows("start screen")
        }
    }

    @Test
    fun reselectingTheDestination_goesToTheTopOfItsStack() {
        goTo(TopLevelDestination.Library)
        open(COLLECTION)

        goTo(TopLevelDestination.Library)

        assertShows("section Songs")
        pressBack()
        assertShows("start screen")
    }

    @Test
    fun reselectingAtTheTop_staysThere() {
        goTo(TopLevelDestination.Library)
        val entry = composeTestRule.runOnIdle { state.navController.currentBackStackEntry }

        goTo(TopLevelDestination.Library)

        assertEquals(entry, composeTestRule.runOnIdle { state.navController.currentBackStackEntry })
    }

    @Test
    fun aDetailOpenedFromAnotherDestination_belongsToThatDestination() {
        goTo(TopLevelDestination.Library)
        open(PlaylistDetailRoute(7))
        assertSelected(TopLevelDestination.Library)

        goTo(TopLevelDestination.Playlists)
        assertShows("playlists screen")
        goTo(TopLevelDestination.Library)
        assertShows("playlist screen")
        assertSelected(TopLevelDestination.Library)

        goTo(TopLevelDestination.Library)
        assertShows("section Songs")
    }

    @Test
    fun aDetailOpenedFromStart_belongsToStart() {
        open(PlaylistDetailRoute(7))
        assertSelected(TopLevelDestination.Start)

        goTo(TopLevelDestination.Start)
        assertShows("start screen")

        open(PlaylistDetailRoute(7))
        goTo(TopLevelDestination.Playlists)
        assertShows("playlists screen")
        assertSelected(TopLevelDestination.Playlists)
    }

    @Test
    fun recreating_onADetailFromAnotherDestination_keepsTheSelection() {
        goTo(TopLevelDestination.Library)
        open(PlaylistDetailRoute(7))

        restorationTester.emulateSavedInstanceStateRestore()

        assertShows("playlist screen")
        assertSelected(TopLevelDestination.Library)
    }

    @Test
    fun clickingAnotherDestination_whileThePlayerOpens_isIgnored() {
        assertClickIsIgnoredWhileThePlayerOpens(TopLevelDestination.Playlists)
    }

    @Test
    fun clickingTheSameDestination_whileThePlayerOpens_isIgnored() {
        assertClickIsIgnoredWhileThePlayerOpens(TopLevelDestination.Library)
    }

    @Test
    fun clickingStart_whileThePlayerOpens_isIgnored() {
        assertClickIsIgnoredWhileThePlayerOpens(TopLevelDestination.Start)
    }

    private fun assertClickIsIgnoredWhileThePlayerOpens(clicked: TopLevelDestination) {
        goTo(TopLevelDestination.Library)
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnIdle { state.navController.navigate(PlayerRoute) }
        advanceFrames(6)
        composeTestRule.onNodeWithTag("mini").assertExists()

        destination(clicked).performClick()
        composeTestRule.mainClock.autoAdvance = true

        assertShows("player screen")
        pressBack()
        assertShows("section Songs")
        assertSelected(TopLevelDestination.Library)
    }

    @Test
    fun switchingDestinations_duringTheTransition_keepsTheirStacks() {
        goTo(TopLevelDestination.Library)
        selectSection(LibrarySection.Genres)
        composeTestRule.mainClock.autoAdvance = false

        destination(TopLevelDestination.Playlists).performClick()
        advanceFrames(6)
        composeTestRule.onNodeWithText("section Genres").assertExists()
        composeTestRule.onNodeWithText("playlists screen").assertExists()
        destination(TopLevelDestination.Library).performClick()
        advanceFrames(6)
        composeTestRule.mainClock.autoAdvance = true

        assertShows("section Genres")
        assertSelected(TopLevelDestination.Library)
        composeTestRule.onNodeWithText("playlists screen").assertDoesNotExist()
        pressBack()
        assertShows("start screen")
    }

    private fun advanceFrames(count: Int) {
        repeat(count) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun librarySection_survivesSwitchingDestinations() {
        goTo(TopLevelDestination.Library)
        selectSection(LibrarySection.Genres)

        goTo(TopLevelDestination.Playlists)
        goTo(TopLevelDestination.Library)

        assertShows("section Genres")
    }

    @Test
    fun recreating_keepsTheDestinationTheStacksAndTheSection() {
        goTo(TopLevelDestination.Library)
        selectSection(LibrarySection.Folders)
        goTo(TopLevelDestination.Playlists)
        open(PlaylistDetailRoute(7))

        restorationTester.emulateSavedInstanceStateRestore()

        assertShows("playlist screen")
        assertSelected(TopLevelDestination.Playlists)
        goTo(TopLevelDestination.Library)
        assertShows("section Folders")
    }

    @Test
    fun bars_hideOnlyOnThePlayer() {
        listOf(TopLevelDestination.Library to COLLECTION, TopLevelDestination.Playlists to PlaylistDetailRoute(7))
            .forEach { (destination, route) ->
                goTo(destination)
                assertBars(visible = true)
                open(route)
                assertBars(visible = true)
                open(PlayerRoute)
                assertBars(visible = false)
                pressBack()
                assertBars(visible = true)
                assertSelected(destination)
            }
    }

    @Test
    fun bars_stayHiddenWhenThePlayerIsRecreated() {
        open(PlayerRoute)
        miniPlayerAppeared = false

        restorationTester.emulateSavedInstanceStateRestore()

        assertShows("player screen")
        assertFalse(miniPlayerAppeared)
    }

    @Test
    fun aDialog_keepsTheBarsAndTheSelection() {
        goTo(TopLevelDestination.Library)
        open(ADD_TO_PLAYLIST)
        assertSelected(TopLevelDestination.Library)
        composeTestRule.onNodeWithTag("mini").assertExists()

        addToPlaylist()
        open(PlayerRoute)
        open(ADD_TO_PLAYLIST)

        composeTestRule.onNodeWithTag("mini").assertDoesNotExist()
    }

    @Test
    fun addToPlaylist_showsItsMessage_fromAnyScreen() {
        val added = text(R.string.add_music_to_playlist_success_message)
        val screens = listOf(StartRoute, LibraryRoute, COLLECTION, PlaylistsRoute, PlaylistDetailRoute(7), PlayerRoute)
        screens.forEach { screen ->
            playlists.entries.value = emptyMap()
            open(screen)
            open(ADD_TO_PLAYLIST)
            addToPlaylist()

            composeTestRule.onAllNodesWithText(added).assertCountEquals(1)
            finishSnackbar()
            composeTestRule.onNodeWithText(added).assertDoesNotExist()
        }
    }

    @Test
    fun addToPlaylistMessage_followsTheDestination_andDoesNotRepeat() {
        val added = text(R.string.add_music_to_playlist_success_message)
        goTo(TopLevelDestination.Library)
        open(ADD_TO_PLAYLIST)
        addToPlaylist()

        goTo(TopLevelDestination.Playlists)
        composeTestRule.onAllNodesWithText(added).assertCountEquals(1)
        finishSnackbar()
        composeTestRule.onNodeWithText(added).assertDoesNotExist()

        goTo(TopLevelDestination.Library)
        composeTestRule.onNodeWithText(added).assertDoesNotExist()
    }

    @Test
    fun addToPlaylistMessage_survivesRecreating_andDoesNotRepeat() {
        val added = text(R.string.add_music_to_playlist_success_message)
        goTo(TopLevelDestination.Library)
        open(ADD_TO_PLAYLIST)
        addToPlaylist()
        composeTestRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.onAllNodesWithText(added).assertCountEquals(1)
        finishSnackbar()
        composeTestRule.onNodeWithText(added).assertDoesNotExist()

        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.onNodeWithText(added).assertDoesNotExist()
    }

    @Test
    fun addToPlaylist_aboveACollectionThatIsGone_showsItsMessageOnce() {
        assertShowsOnceAboveAGoneCollection(R.string.add_music_to_playlist_success_message)
    }

    @Test
    fun addToPlaylist_ofASongThatIsGoneWithItsCollection_showsItsMessageOnce() {
        library.songs.value = emptyList()

        assertShowsOnceAboveAGoneCollection(R.string.song_unavailable_message)
    }

    private fun assertShowsOnceAboveAGoneCollection(@StringRes id: Int) {
        val message = text(id)
        goTo(TopLevelDestination.Library)
        open(COLLECTION)
        open(ADD_TO_PLAYLIST)
        collectionGone = true
        composeTestRule.waitForIdle()

        addToPlaylist()

        assertShows("section Songs")
        composeTestRule.onAllNodesWithText(message).assertCountEquals(1)
        finishSnackbar()
        composeTestRule.onNodeWithText(message).assertDoesNotExist()
        goTo(TopLevelDestination.Playlists)
        goTo(TopLevelDestination.Library)
        composeTestRule.onNodeWithText(message).assertDoesNotExist()
    }

    @Test
    fun addToPlaylist_keepingTheDuplicateOut_closesWithoutAMessage() {
        playlists.entries.value = mapOf(PLAYLIST.id to listOf(FakePlaylistRepository.Entry(0, SongId(1))))
        goTo(TopLevelDestination.Library)
        open(ADD_TO_PLAYLIST)
        addToPlaylist()

        composeTestRule.onNodeWithText(text(R.string.cancel)).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(isDialog()).assertDoesNotExist()
        assertEquals(null, userMessageHostState.message)
    }

    private companion object {
        val PLAYLIST = Playlist(PlaylistId(1), "Domingo", songCount = 0)
        val COLLECTION = SongCollection.ByArtist(ArtistId(1)).toRoute()
        val ADD_TO_PLAYLIST = AddToPlaylistRoute(listOf(1))
    }
}
