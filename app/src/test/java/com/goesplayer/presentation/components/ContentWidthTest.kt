package com.goesplayer.presentation.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.library.Artist
import com.goesplayer.library.ArtistId
import com.goesplayer.library.impl.ui.artists.ArtistsTabScreen
import com.goesplayer.library.impl.ui.artists.ArtistsUiState
import com.goesplayer.library.impl.ui.library.LibraryScreen
import com.goesplayer.library.impl.ui.songs.SongsTabScreen
import com.goesplayer.library.impl.ui.songs.SongsUiState
import com.goesplayer.library.song
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.playlists.PlaylistsScreen
import com.goesplayer.playlists.impl.ui.playlists.PlaylistsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "pt-rBR-w1280dp-h800dp-mdpi")
class ContentWidthTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun setContent(content: @Composable () -> Unit) {
        composeTestRule.setContent { AppTheme(content = content) }
    }

    private fun setLibrary(section: @Composable () -> Unit) = setContent { LibraryScreen { section() } }

    @Composable
    private fun Artists() {
        ArtistsTabScreen(uiState = ArtistsUiState.Loaded(ARTISTS), onArtistClick = {})
    }

    private fun bounds(text: String): DpRect = composeTestRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun row(description: String): DpRect =
        composeTestRule.onNode(hasClickAction() and hasContentDescription(description, substring = true))
            .getUnclippedBoundsInRoot()

    private fun list() =
        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))

    @Test
    fun sidePadding_onlyWhenThereIsMoreRoomThanTheMaximum() {
        assertEquals(0.dp, contentSidePadding(400.dp))
        assertEquals(0.dp, contentSidePadding(840.dp))
        assertEquals(220.dp, contentSidePadding(1280.dp))
    }

    @Test
    fun library_onAWideScreen_keepsTheHeaderTheSectionsAndTheListInTheMiddle() {
        setLibrary { Artists() }

        val row = row("Bruno Sá 0,")
        assertEquals(MaxContentWidth, row.width)
        assertEquals(LEFT, row.left)
        assertEquals(LEFT + 16.dp, bounds("Biblioteca").left)
        assertEquals(LEFT + 16.dp, bounds("Músicas").left)
    }

    @Test
    fun theList_stillCoversTheWholeWidth_andScrollsFromTheSides() {
        setLibrary { Artists() }

        val list = list().getUnclippedBoundsInRoot()
        assertEquals(0.dp, list.left)
        assertEquals(1280.dp, list.right)
        list().performTouchInput {
            swipe(Offset(10f, bottom - 10f), Offset(10f, centerY), durationMillis = 300)
        }
        composeTestRule.waitForIdle()
        val range = list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue(range.value() > 0f)
    }

    @Test
    fun songs_keepTheirHeaderAndRowsInTheMiddle() {
        setContent {
            SongsTabScreen(
                uiState = SongsUiState.Loaded(listOf(song(1, title = "Maré"), song(2))),
                onSongClick = {},
                onShuffleClick = {},
                onSongOptionsClick = {},
                onAddToPlaylistClick = {},
                onAlbumClick = {},
                onArtistClick = {},
                onDismissOptions = {},
                onSyncClick = {},
            )
        }

        val row = row("Maré, ")
        assertEquals(LEFT, row.left)
        assertTrue("$row", row.right <= LEFT + MaxContentWidth && row.right >= LEFT + MaxContentWidth - 64.dp)
        assertEquals(LEFT + 16.dp, bounds("2 músicas").left)
        assertTrue(bounds("Aleatório").right <= LEFT + MaxContentWidth)
    }

    @Test
    fun playlists_keepTheirHeaderAndRowsInTheMiddle() {
        setContent {
            PlaylistsScreen(
                uiState = PlaylistsUiState.Loaded(listOf(Playlist(PlaylistId(1), "Domingo", songCount = 2))),
                onPlaylistClick = {},
                onDeleteClick = {},
                onCreateClick = {},
                onNameChange = {},
                onCreatePlaylist = {},
                onConfirmDelete = {},
                onDismissDialog = {},
            )
        }

        assertEquals(LEFT + 16.dp, bounds("Playlists").left)
        val row = row("Domingo, ")
        assertEquals(LEFT, row.left)
        assertTrue("$row", row.right <= LEFT + MaxContentWidth && row.right >= LEFT + MaxContentWidth - 64.dp)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w400dp-h800dp-mdpi")
    fun aNarrowScreen_usesTheWholeWidth() {
        setLibrary { Artists() }

        val row = row("Bruno Sá 0,")
        assertEquals(0.dp, row.left)
        assertEquals(400.dp, row.width)
        assertEquals(16.dp, bounds("Biblioteca").left)
    }

    private companion object {
        val LEFT = 220.dp
        val ARTISTS = List(30) { Artist(ArtistId(it.toLong()), "Bruno Sá $it", albumCount = 1, songCount = 2) }
    }
}
