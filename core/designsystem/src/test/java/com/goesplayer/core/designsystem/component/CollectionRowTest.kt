package com.goesplayer.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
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
class CollectionRowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var clicks = 0

    private fun setRow(
        title: String = "Bruno Sá",
        details: List<String> = listOf("1 álbum"),
        count: String = "2 músicas",
        fontScale: Float = 1f,
    ) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                AppTheme {
                    CollectionRow(title = title, count = count, details = details, onClick = { clicks++ }) {
                        Box(Modifier.testTag("avatar")) { CollectionIconAvatar(Icons.Filled.Folder) }
                    }
                }
            }
        }
    }

    private fun row() = composeTestRule.onNode(hasClickAction())

    private fun texts(title: String) = composeTestRule
        .onNode(hasContentDescription("$title, ", substring = true), useUnmergedTree = true)
        .getUnclippedBoundsInRoot()

    @Test
    fun row_isOneButtonReadOnce() {
        setRow()

        row()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasContentDescription("Bruno Sá, 1 álbum, 2 músicas"))
        composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).assertCountEquals(0)
        composeTestRule.onAllNodes(hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun row_withOnlyTheCount_readsIt() {
        setRow(title = "Rock", details = emptyList())

        row().assert(hasContentDescription("Rock, 2 músicas"))
    }

    @Test
    fun namesWithFormatCharacters_areReadAsTheyAre() {
        setRow(title = "100% \$s", details = listOf("50%d"))

        row().assert(hasContentDescription("100% \$s, 50%d, 2 músicas"))
    }

    @Test
    fun click_worksOnTheWholeRow() {
        setRow()

        row().assertWidthIsEqualTo(320.dp).assertHeightIsEqualTo(72.dp).performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun longNames_wrapAndThenAreCut() {
        val name = "Long name ".repeat(20).trim()
        setRow(title = name)

        val row = row().getUnclippedBoundsInRoot()
        assertTrue("${row.height}", row.height > 72.dp && row.height < 100.dp)
        assertTrue(texts(name).right <= row.right - 32.dp)
    }

    @Test
    fun details_shareOneLineWithTheCount() {
        setRow()

        assertWhole("Bruno Sá", "1 álbum · 2 músicas")
    }

    @Test
    fun largeFont_showsTheWholeNameAndDetails() {
        setRow(
            title = "Gênero desconhecido",
            details = listOf("1.234 álbuns"),
            count = "12.345 músicas",
            fontScale = 2f,
        )

        assertWhole("Gênero desconhecido", "1.234 álbuns", "12.345 músicas")
    }

    @Test
    fun largeFont_wrapsTheNameInThreeLines() {
        setRow(title = "Artista verdadeiramente desconhecido", fontScale = 2f)

        assertWhole("Artista verdadeiramente desconhecido", "1 álbum", "2 músicas")
    }

    @Test
    fun largeFont_growsTheRowAndNotTheAvatar() {
        setRow(title = "Artista desconhecido", fontScale = 2f)

        val row = row().getUnclippedBoundsInRoot()
        val texts = texts("Artista desconhecido")
        assertTrue(texts.top >= row.top + 8.dp && texts.bottom <= row.bottom - 8.dp)
        val avatar = composeTestRule.onNode(hasTag("avatar"), useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(48.dp, avatar.width)
        assertEquals(48.dp, avatar.height)
        assertTrue(avatar.right <= texts.left)
    }

    private fun assertWhole(vararg texts: String) {
        val layouts = composeTestRule.textLayouts()
        assertEquals(texts.toList(), layouts.map { it.text })
        layouts.forEach { assertFalse(it.text, it.isCut) }
    }

    private fun hasTag(tag: String) = SemanticsMatcher.expectValue(SemanticsProperties.TestTag, tag)
}
