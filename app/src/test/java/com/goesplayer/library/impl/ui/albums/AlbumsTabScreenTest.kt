package com.goesplayer.library.impl.ui.albums

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import com.goesplayer.library.Album
import com.goesplayer.library.AlbumId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
class AlbumsTabScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<AlbumId>()

    private val albums = listOf(
        album(7, "Areia", "Marina Lobo", songCount = 2),
        album(3, "Estação", "Trio Baldio", songCount = 1),
        album(9, "Mixtape", null, songCount = 3),
        album(4, null, null, songCount = 4),
    )

    private fun album(id: Long, title: String?, artist: String?, songCount: Int) =
        Album(AlbumId(id), title, artist, songCount, "content://media/external/audio/media/$id")

    private fun setScreen(uiState: AlbumsUiState, fontScale: Float = 1f) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                AppTheme {
                    AlbumsTabScreen(uiState = uiState, onAlbumClick = { opened += it })
                }
            }
        }
    }

    private fun card(title: String) =
        composeTestRule.onNode(hasClickAction() and hasContentDescription("$title, ", substring = true))

    private fun bounds(title: String) = card(title).getUnclippedBoundsInRoot()

    private fun texts(title: String) = composeTestRule
        .onNode(hasContentDescription("$title, ", substring = true), useUnmergedTree = true)
        .getUnclippedBoundsInRoot()

    @Test
    fun eachAlbum_isOneButtonWithItsArtistAndCount() {
        setScreen(AlbumsUiState.Loaded(albums))

        card("Areia")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasContentDescription("Areia, Marina Lobo, 2 músicas"))
        card("Estação").assert(hasContentDescription("Estação, Trio Baldio, 1 música"))
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(4)
        composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).assertCountEquals(0)
    }

    @Test
    fun unknownNames_areNamed() {
        setScreen(AlbumsUiState.Loaded(albums))

        card("Mixtape").assert(hasContentDescription("Mixtape, Artista desconhecido, 3 músicas"))
        card("Álbum desconhecido")
            .assert(hasContentDescription("Álbum desconhecido, Artista desconhecido, 4 músicas"))
    }

    @Test
    fun clicks_passTheAlbumId() {
        setScreen(AlbumsUiState.Loaded(albums))

        card("Álbum desconhecido").performClick()
        card("Areia").performClick()

        assertEquals(listOf(AlbumId(4), AlbumId(7)), opened)
    }

    @Test
    fun narrowScreen_hasTwoColumns() {
        setScreen(AlbumsUiState.Loaded(albums))

        assertEquals(bounds("Areia").top, bounds("Estação").top)
        assertEquals(16.dp, bounds("Areia").left)
        assertEquals(16.dp, bounds("Estação").left - bounds("Areia").right)
        assertEquals(304.dp, bounds("Estação").right)
        assertEquals(bounds("Areia").left, bounds("Mixtape").left)
        assertEquals(12.dp, bounds("Mixtape").top - bounds("Areia").bottom)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun wideScreen_hasMoreColumns() {
        setScreen(AlbumsUiState.Loaded(albums))

        assertEquals(1, albums.map { bounds(it.title ?: "Álbum desconhecido").top }.distinct().size)
    }

    @Test
    fun longTexts_areCutInOneLine() {
        val long = "Long title ".repeat(10).trim()
        setScreen(AlbumsUiState.Loaded(listOf(albums.first(), album(5, long, "Long artist ".repeat(10), 2))))

        assertEquals(bounds("Areia").height, bounds(long).height)
    }

    @Test
    fun largeFont_onANarrowScreen_hasOneColumn_andWrapsTheTexts() {
        setScreen(AlbumsUiState.Loaded(albums), fontScale = 2f)

        assertEquals(bounds("Areia").left, bounds("Estação").left)
        assertTrue(bounds("Estação").top > bounds("Areia").bottom)
        val card = bounds("Areia")
        val texts = texts("Areia")
        assertEquals(288.dp, card.width)
        assertTrue("$card $texts", texts.left >= card.left && texts.right <= card.right)
        assertTrue("$card $texts", texts.top >= card.top + card.width && texts.bottom <= card.bottom)
    }

    @Test
    fun largeFont_neverBreaksAWord() {
        setScreen(AlbumsUiState.Loaded(listOf(album(4, null, null, songCount = 1_234))), fontScale = 2f)

        composeTestRule.textLayouts().forEach { layout ->
            (0 until layout.lineCount - 1).forEach { line ->
                val end = layout.getLineEnd(line)
                assertTrue(layout.text, layout.text[end - 1].isWhitespace() || layout.text[end].isWhitespace())
            }
        }
    }

    @Test
    @Config(qualifiers = "pt-rBR-w800dp-h1280dp-mdpi")
    fun tablet_hasLargerCardsInMoreColumns() {
        setScreen(AlbumsUiState.Loaded(albums))

        assertEquals(1, albums.map { bounds(it.title ?: "Álbum desconhecido").top }.distinct().size)
        assertTrue(bounds("Areia").width >= 168.dp)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w1280dp-h800dp-mdpi")
    fun wideTablet_keepsTheGridInTheMiddle() {
        setScreen(AlbumsUiState.Loaded(albums))

        assertEquals(236.dp, bounds("Areia").left)
        assertTrue(bounds("Álbum desconhecido").right <= 1044.dp)
        assertTrue(bounds("Areia").width >= 168.dp)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w800dp-h1280dp-mdpi")
    fun largeFont_onATablet_keepsSeveralColumns() {
        setScreen(AlbumsUiState.Loaded(albums), fontScale = 2f)

        assertEquals(bounds("Areia").top, bounds("Estação").top)
        assertWhole("Areia", "Marina Lobo", "2 músicas", "Estação", "Trio Baldio", "1 música")
    }

    @Test
    fun largeFont_showsTheWholeUnknownArtistAndCount() {
        setScreen(AlbumsUiState.Loaded(listOf(album(4, "Álbum desconhecido", null, songCount = 1_234))), fontScale = 2f)

        assertWhole("Álbum desconhecido", "Artista desconhecido", "1234 músicas")
    }

    @Test
    fun largeFont_withALongArtist_cutsItAndKeepsTheCount() {
        val artist = "Long artist ".repeat(10).trim()
        setScreen(AlbumsUiState.Loaded(listOf(album(4, "Areia", artist, songCount = 1_234))), fontScale = 2f)

        val (title, artistText, count) = composeTestRule.textLayouts()
        assertFalse(title.isCut)
        assertEquals(artist, artistText.text)
        assertEquals(3, artistText.lineCount)
        assertTrue(artistText.isCut)
        assertEquals("1234 músicas", count.text)
        assertFalse(count.isCut)
    }

    @Test
    fun artistAndCount_shareOneLine() {
        setScreen(AlbumsUiState.Loaded(albums.take(1)))

        assertEquals(listOf("Areia", "Marina Lobo · 2 músicas"), composeTestRule.textLayouts().map { it.text })
    }

    private fun assertWhole(vararg texts: String) {
        val layouts = composeTestRule.textLayouts().filter { it.text in texts }
        assertEquals(texts.toList(), layouts.map { it.text })
        layouts.forEach { assertFalse(it.text, it.isCut) }
    }

    @Test
    fun minimumCellSize_growsOnTabletsAndWithTheFont() {
        assertEquals(136.dp, albumMinCellSize(DpSize(412.dp, 915.dp), titleSize = 16.dp))
        assertEquals(136.dp, albumMinCellSize(DpSize(915.dp, 412.dp), titleSize = 16.dp))
        assertEquals(168.dp, albumMinCellSize(DpSize(800.dp, 1280.dp), titleSize = 16.dp))
        assertEquals(168.dp, albumMinCellSize(DpSize(1280.dp, 800.dp), titleSize = 16.dp))
        assertEquals(240.dp, albumMinCellSize(DpSize(320.dp, 640.dp), titleSize = 32.dp))
        assertEquals(240.dp, albumMinCellSize(DpSize(800.dp, 1280.dp), titleSize = 32.dp))
    }

    @Test
    fun loading_doesNotSayThereIsNothing() {
        setScreen(AlbumsUiState.Loading)

        composeTestRule.onNodeWithText("Nenhum álbum encontrado").assertDoesNotExist()
        composeTestRule.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun empty_saysSo() {
        setScreen(AlbumsUiState.Empty)

        composeTestRule.onNodeWithText("Nenhum álbum encontrado").assertIsDisplayed()
    }
}
