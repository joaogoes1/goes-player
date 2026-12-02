package com.goesplayer.library.impl.ui.genres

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
import com.goesplayer.library.Genre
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
class GenresTabScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String?>()

    private fun setScreen(uiState: GenresUiState) {
        composeTestRule.setContent {
            AppTheme {
                GenresTabScreen(uiState = uiState, onGenreClick = { opened += it })
            }
        }
    }

    private fun row(description: String) =
        composeTestRule.onNode(hasClickAction() and hasContentDescription(description))

    private val genres = listOf(Genre("jazz", 1), Genre("unknown", 4), Genre(null, 2))

    @Test
    fun eachGenre_isOneButtonWithItsCount() {
        setScreen(GenresUiState.Loaded(genres))

        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        listOf("jazz, 1 música", "unknown, 4 músicas", "Gênero desconhecido, 2 músicas").forEach {
            row(it).assert(button).assertIsDisplayed()
        }
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(3)
    }

    @Test
    fun clicks_passTheGenre() {
        setScreen(GenresUiState.Loaded(genres))

        row("Gênero desconhecido, 2 músicas").performClick()
        row("jazz, 1 música").performClick()

        assertEquals(listOf(null, "jazz"), opened)
    }

    @Test
    fun loading_doesNotSayThereIsNothing() {
        setScreen(GenresUiState.Loading)

        composeTestRule.onNodeWithText("Nenhum gênero musical encontrado").assertDoesNotExist()
        composeTestRule.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun empty_saysSo() {
        setScreen(GenresUiState.Empty)

        composeTestRule.onNodeWithText("Nenhum gênero musical encontrado").assertIsDisplayed()
    }
}
