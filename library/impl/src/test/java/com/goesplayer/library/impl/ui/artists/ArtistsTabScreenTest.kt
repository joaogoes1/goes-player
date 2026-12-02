package com.goesplayer.library.impl.ui.artists

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.library.Artist
import com.goesplayer.library.ArtistId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
class ArtistsTabScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<ArtistId>()

    private fun setScreen(uiState: ArtistsUiState) {
        composeTestRule.setContent {
            AppTheme {
                ArtistsTabScreen(uiState = uiState, onArtistClick = { opened += it })
            }
        }
    }

    private fun row(description: String) =
        composeTestRule.onNode(hasClickAction() and hasContentDescription(description))

    private val artists = listOf(
        Artist(ArtistId(7), "Bruno Sá", albumCount = 2, songCount = 5),
        Artist(ArtistId(3), "Pitty", albumCount = 1, songCount = 1),
        Artist(ArtistId(9), null, albumCount = 0, songCount = 2),
    )

    @Test
    fun eachArtist_isOneButtonWithItsCounts() {
        setScreen(ArtistsUiState.Loaded(artists))

        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        row("Bruno Sá, 2 álbuns, 5 músicas").assert(button).assertIsDisplayed()
        row("Pitty, 1 álbum, 1 música").assert(button).assertIsDisplayed()
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(3)
        composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).assertCountEquals(0)
    }

    @Test
    fun withoutKnownAlbums_onlyTheSongsAreCounted() {
        setScreen(ArtistsUiState.Loaded(artists))

        row("Artista desconhecido, 2 músicas").assertIsDisplayed()
    }

    @Test
    fun clicks_passTheArtistId() {
        setScreen(ArtistsUiState.Loaded(artists))

        row("Artista desconhecido, 2 músicas").performClick()
        row("Bruno Sá, 2 álbuns, 5 músicas").performClick()

        assertEquals(listOf(ArtistId(9), ArtistId(7)), opened)
    }

    @Test
    fun loading_doesNotSayThereIsNothing() {
        setScreen(ArtistsUiState.Loading)

        composeTestRule.onNodeWithText("Nenhum artista encontrado").assertDoesNotExist()
        composeTestRule.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun empty_saysSo() {
        setScreen(ArtistsUiState.Empty)

        composeTestRule.onNodeWithText("Nenhum artista encontrado").assertIsDisplayed()
    }
}
