package com.goesplayer.presentation

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.home.StartRoute
import com.goesplayer.library.ArtistId
import com.goesplayer.library.CollectionRoute
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.LibraryRoute
import com.goesplayer.library.SongCollection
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
import com.goesplayer.core.designsystem.component.BottomPanelDialogProperties
import com.goesplayer.core.designsystem.component.UserMessageHostState
import com.goesplayer.core.designsystem.component.rememberUserMessageHostState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

internal abstract class AppNavHostTestBase {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    protected val restorationTester by lazy { StateRestorationTester(composeTestRule) }
    protected lateinit var state: AppNavigationState
    protected var miniPlayerAppeared = false
    protected var collectionGone by mutableStateOf(false)

    protected val library = FakeLibraryRepository().apply { songs.value = listOf(song(1)) }
    protected val playlists = FakePlaylistRepository(library).apply { playlists.value = listOf(PLAYLIST) }
    protected lateinit var userMessageHostState: UserMessageHostState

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

    protected fun NavGraphBuilder.testGraph() {
        composable<StartRoute> {
            Column {
                Text("start screen")
                TextButton(onClick = { state.openTopLevelRoot(TopLevelDestination.Playlists) }) {
                    Text("see all playlists")
                }
                TextButton(onClick = { state.openTopLevelRoot(TopLevelDestination.Library) }) { Text("open library") }
                TextButton(onClick = { state.openPlaylist(PlaylistId(7)) }) { Text("open playlist") }
            }
        }
        composable<LibraryRoute> { LibraryScreen { section -> Text("section ${section.name}") } }
        composable<CollectionRoute> {
            if (collectionGone) GoneCollection() else Text("collection screen")
        }
        composable<PlaylistsRoute> { Text("playlists screen") }
        composable<PlaylistDetailRoute> { Text("playlist screen") }
        composable<PlayerRoute> { Text("player screen") }
        dialog<AddToPlaylistRoute>(dialogProperties = BottomPanelDialogProperties) {
            AddToPlaylistRoute(
                userMessageHostState = userMessageHostState,
                onClose = { state.navController.popBackStack<AddToPlaylistRoute>(inclusive = true) },
                viewModel = viewModel { AddToPlaylistViewModel(createSavedStateHandle(), playlists, library) },
            )
        }
    }

    @Composable
    protected fun GoneCollection() {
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

    protected fun addToPlaylist() {
        playlistRow().performClick()
    }

    protected fun playlistRow() = composeTestRule.onNodeWithContentDescription(PLAYLIST.name, substring = true)

    protected fun text(@StringRes id: Int) = composeTestRule.activity.getString(id)

    protected fun destination(destination: TopLevelDestination) = composeTestRule.onNode(
        hasText(text(destination.label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    )

    protected fun goTo(destination: TopLevelDestination) {
        destination(destination).performClick()
        composeTestRule.waitForIdle()
    }

    protected fun open(route: Any) {
        composeTestRule.runOnIdle { state.navController.navigate(route) }
        composeTestRule.waitForIdle()
    }

    protected fun clickStartAction(text: String) {
        composeTestRule.onNodeWithText(text).performClick()
        composeTestRule.waitForIdle()
    }

    protected fun rootsInTheBackStack() = composeTestRule.runOnIdle {
        val backStack = state.navController.navigatorProvider.getNavigator(ComposeNavigator::class.java).backStack
        backStack.value.mapNotNull { entry ->
            TopLevelDestination.entries.firstOrNull { it.isRootOf(entry.destination) }?.route?.let { it::class }
        }
    }

    protected fun pressBack() {
        composeTestRule.runOnIdle { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
    }

    protected fun selectSection(section: LibrarySection) {
        composeTestRule.onNodeWithText(text(section.title)).performClick()
        composeTestRule.waitForIdle()
    }

    protected fun assertShows(content: String) = composeTestRule.onNodeWithText(content).assertIsDisplayed()

    protected fun assertSelected(selected: TopLevelDestination) {
        TopLevelDestination.entries.forEach {
            if (it == selected) destination(it).assertIsSelected() else destination(it).assertIsNotSelected()
        }
    }

    protected fun assertBars(visible: Boolean) {
        composeTestRule.waitForIdle()
        if (visible) {
            composeTestRule.onNodeWithTag("mini").assertIsDisplayed()
            destination(TopLevelDestination.Start).assertIsDisplayed()
        } else {
            composeTestRule.onNodeWithTag("mini").assertDoesNotExist()
            destination(TopLevelDestination.Start).assertDoesNotExist()
        }
    }

    protected fun finishSnackbar() {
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
    fun seeAllPlaylistsFromStart_opensPlaylists_andBackReturnsToStart() {
        clickStartAction("see all playlists")
        assertShows("playlists screen")
        assertSelected(TopLevelDestination.Playlists)

        pressBack()
        assertShows("start screen")
        assertSelected(TopLevelDestination.Start)
    }

    @Test
    fun seeAllPlaylistsFromStart_opensTheListEvenWithASavedDetail() {
        goTo(TopLevelDestination.Library)
        goTo(TopLevelDestination.Playlists)
        open(PlaylistDetailRoute(7))
        goTo(TopLevelDestination.Start)

        clickStartAction("see all playlists")

        assertShows("playlists screen")
        assertSelected(TopLevelDestination.Playlists)
        assertEquals(listOf(StartRoute::class, PlaylistsRoute::class), rootsInTheBackStack())
        goTo(TopLevelDestination.Start)
        goTo(TopLevelDestination.Playlists)
        assertShows("playlists screen")
        pressBack()
        assertShows("start screen")
    }

    @Test
    fun openLibraryFromStart_opensItsRootEvenWithASavedCollection() {
        goTo(TopLevelDestination.Library)
        open(COLLECTION)
        goTo(TopLevelDestination.Start)

        clickStartAction("open library")

        assertShows("section Songs")
        assertSelected(TopLevelDestination.Library)
        pressBack()
        assertShows("start screen")
    }

    @Test
    fun openLibraryFromStart_opensTheLibrary_andBackReturnsToStart() {
        clickStartAction("open library")
        assertShows("section Songs")
        assertSelected(TopLevelDestination.Library)

        pressBack()
        assertShows("start screen")
    }

    @Test
    fun aPlaylistOpenedFromStart_marksStart_andLeavesASingleRootAboveStart() {
        clickStartAction("open playlist")
        assertShows("playlist screen")
        assertSelected(TopLevelDestination.Start)

        goTo(TopLevelDestination.Playlists)
        assertShows("playlists screen")
        assertEquals(listOf(StartRoute::class, PlaylistsRoute::class), rootsInTheBackStack())

        goTo(TopLevelDestination.Start)
        assertShows("start screen")
        assertEquals(listOf(StartRoute::class), rootsInTheBackStack())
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

    protected fun assertClickIsIgnoredWhileThePlayerOpens(clicked: TopLevelDestination) {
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

    protected fun advanceFrames(count: Int) {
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

    protected companion object {
        val PLAYLIST = Playlist(PlaylistId(50), "Domingo", songCount = 0)
        val COLLECTION = SongCollection.ByArtist(ArtistId(1)).toRoute()
        val ADD_TO_PLAYLIST = AddToPlaylistRoute(listOf(1))
    }
}
