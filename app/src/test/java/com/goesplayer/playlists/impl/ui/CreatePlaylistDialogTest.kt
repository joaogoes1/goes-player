package com.goesplayer.playlists.impl.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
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
@Config(qualifiers = "pt-rBR-w360dp-h640dp-mdpi")
class CreatePlaylistDialogTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var nameError by mutableStateOf<PlaylistNameError?>(null)
    private var failedAttempts by mutableIntStateOf(0)
    private val names = mutableListOf<String>()
    private val confirmed = mutableListOf<String>()
    private var dismissed = 0

    private fun setDialog(): StateRestorationTester {
        val tester = StateRestorationTester(composeTestRule)
        tester.setContent {
            AppTheme {
                CreatePlaylistDialog(
                    nameError = nameError,
                    failedAttempts = failedAttempts,
                    onNameChange = { names += it },
                    onConfirm = { confirmed += it },
                    onDismiss = { dismissed++ },
                )
            }
        }
        return tester
    }

    private fun field() = composeTestRule.onNode(hasSetTextAction())

    private fun button(text: String) = composeTestRule.onNode(hasText(text) and hasClickAction())

    private fun part(text: String) = composeTestRule.onNode(
        SemanticsMatcher.expectValue(
            SemanticsProperties.Text,
            listOf(AnnotatedString(text)),
        ),
        useUnmergedTree = true,
    )

    private fun assertText(text: String) = field().assert(hasEditableText(text))

    private fun hasEditableText(text: String) = SemanticsMatcher("the field has '$text'") {
        it.config[SemanticsProperties.EditableText].text == text
    }

    @Test
    fun title_isAHeading() {
        setDialog()

        composeTestRule.onNode(hasText("Nova playlist") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun field_startsFocused() {
        setDialog()

        field().assertIsFocused()
    }

    @Test
    fun field_isReadWithItsLabelHintAndCounter() {
        setDialog()

        field()
            .assert(hasText("Nome da playlist"))
            .assert(hasText("Obrigatório"))
            .assert(hasContentDescription("Caracteres: 0 de 40"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.MaxTextLength, 40))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun counter_followsTheText() {
        setDialog()

        field().performTextInput("Rock")

        part("4/40").assertIsDisplayed()
        field().assert(hasContentDescription("Caracteres: 4 de 40"))
    }

    @Test
    fun typing_tellsTheNewName() {
        setDialog()

        field().performTextInput("Rock")

        composeTestRule.runOnIdle { assertEquals("Rock", names.last()) }
    }

    @Test
    fun create_confirmsWithTheName() {
        setDialog()
        field().performTextInput("Rock")

        button("Criar").performClick()

        assertEquals(listOf("Rock"), confirmed)
    }

    @Test
    fun create_withoutAName_stillAsksForTheError() {
        setDialog()

        button("Criar").performClick()

        assertEquals(listOf(""), confirmed)
    }

    @Test
    fun done_confirmsWithTheName() {
        setDialog()
        field().assert(hasImeAction(ImeAction.Done)).performTextInput("Rock")

        field().performImeAction()

        assertEquals(listOf("Rock"), confirmed)
    }

    @Test
    fun cancel_dismisses() {
        setDialog()

        button("Cancelar").performClick()

        assertEquals(1, dismissed)
        assertEquals(emptyList<String>(), confirmed)
    }

    @Test
    fun emptyName_isAnnouncedAndReadInTheField() {
        setDialog()
        part("Obrigatório").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))

        nameError = PlaylistNameError.Empty

        assertError("Digite um nome para criar a playlist")
    }

    @Test
    fun duplicateName_isAnnouncedAndReadInTheField() {
        setDialog()

        nameError = PlaylistNameError.Duplicate

        assertError("Já existe uma playlist com esse nome")
    }

    private fun assertError(message: String) {
        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, message))
        part(message)
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    private fun showError(error: PlaylistNameError) {
        nameError = error
        failedAttempts++
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
    }

    private fun assertNoError() {
        field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        part("Obrigatório").assertExists()
    }

    @Test
    fun theSameErrorAgain_leavesAndComesBack() {
        setDialog()
        showError(PlaylistNameError.Empty)
        assertError("Digite um nome para criar a playlist")
        composeTestRule.mainClock.autoAdvance = false

        failedAttempts++
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(150)
        assertNoError()

        composeTestRule.mainClock.advanceTimeBy(1_000)
        assertError("Digite um nome para criar a playlist")
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h120dp-mdpi")
    fun shortWindow_showsTheSameErrorAgain() {
        setDialog()
        showError(PlaylistNameError.Empty)
        composeTestRule.onNodeWithText("Nova playlist").performScrollTo()
        part("Digite um nome para criar a playlist").assertIsNotDisplayed()

        showError(PlaylistNameError.Empty)

        part("Digite um nome para criar a playlist").assertIsDisplayed()
    }

    @Test
    fun recreating_keepsTheError() {
        val tester = setDialog()
        showError(PlaylistNameError.Empty)

        tester.emulateSavedInstanceStateRestore()

        assertError("Digite um nome para criar a playlist")
    }

    @Test
    fun lineBreaks_becomeSpaces() {
        setDialog()

        field().performTextInput("Um\nDois\r\nTrês\rQuatro\u2028Cinco")

        assertText("Um Dois Três Quatro Cinco")
    }

    @Test
    fun pastedLineBreaks_becomeSpaces() {
        setDialog()
        val clipboard = composeTestRule.activity.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("", "Para\r\ncorrer\n"))

        field().performSemanticsAction(SemanticsActions.PasteText)

        assertText("Para correr ")
    }

    @Test
    fun lineBreaks_areReplacedBeforeTheLimit() {
        setDialog()

        field().performTextInput("a".repeat(38) + "\r\n" + "b")

        assertText("a".repeat(38) + " b")
    }

    @Test
    fun longTextWithLineBreaks_isTrimmedWithoutThem() {
        setDialog()
        field().performTextInput("z".repeat(30))
        field().performTextInputSelection(TextRange(0))

        field().performTextInput("1234\r\n6789\nBCDE")

        assertText("1234 6789 " + "z".repeat(30))
    }

    @Test
    fun field_acceptsTheLimit() {
        setDialog()

        field().performTextInput("a".repeat(40))

        assertText("a".repeat(40))
    }

    @Test
    fun longText_isTrimmedToTheLimit() {
        setDialog()

        field().performTextInput("0123456789".repeat(5))

        assertText("0123456789".repeat(4))
    }

    @Test
    fun typingInTheMiddle_atTheLimit_changesNothing() {
        setDialog()
        field().performTextInput("a".repeat(40))
        field().performTextInputSelection(TextRange(3))

        field().performTextInput("b")

        assertText("a".repeat(40))
    }

    @Test
    fun longTextInTheMiddle_keepsWhatWasAlreadyThere() {
        setDialog()
        field().performTextInput("a".repeat(38))
        field().performTextInputSelection(TextRange(1))

        field().performTextInput("bcdef")

        assertText("abc" + "a".repeat(37))
    }

    @Test
    fun trimming_doesNotSplitAnEmoji() {
        setDialog()

        field().performTextInput("a".repeat(39) + EMOJI)

        assertText("a".repeat(39))
    }

    @Test
    fun trimming_doesNotSplitAZwjSequence() {
        setDialog()

        field().performTextInput("a".repeat(37) + FAMILY)

        assertText("a".repeat(37))
    }

    @Test
    fun trimming_doesNotSplitACombiningMark() {
        setDialog()

        field().performTextInput("a".repeat(39) + "e\u0301")

        assertText("a".repeat(39))
    }

    @Test
    fun trimming_keepsAnEmojiThatFits() {
        setDialog()

        field().performTextInput("a".repeat(38) + EMOJI + "b")

        assertText("a".repeat(38) + EMOJI)
    }

    @Test
    fun recreating_keepsTheText() {
        val tester = setDialog()
        field().performTextInput("Estrada")

        tester.emulateSavedInstanceStateRestore()

        assertText("Estrada")
    }

    @Test
    fun touchTargets_haveAtLeast48Dp() {
        setDialog()

        button("Criar").assertHeightIsAtLeast(48.dp)
        button("Cancelar").assertHeightIsAtLeast(48.dp)
        field().assertHeightIsAtLeast(56.dp)
    }

    @Test
    fun buttons_areSideBySide_withCreateAtTheEnd() {
        setDialog()

        val create = button("Criar").getUnclippedBoundsInRoot()
        val cancel = button("Cancelar").getUnclippedBoundsInRoot()
        assertEquals(cancel.top, create.top)
        assertTrue(cancel.right <= create.left)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi", fontScale = 2f)
    fun largeFont_cutsNoText_andStacksTheButtons() {
        nameError = PlaylistNameError.Empty
        setDialog()
        field().performTextInput("R")

        composeTestRule.textLayouts().forEach { assertFalse(it.text, it.isCut) }
        assertTrue(
            button("Criar").getUnclippedBoundsInRoot().bottom <= button("Cancelar").getUnclippedBoundsInRoot().top
        )
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h120dp-mdpi")
    fun shortWindow_reachesTheTitleTheFieldAndTheButtons() {
        setDialog()

        button("Criar").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Nova playlist").performScrollTo().assertIsDisplayed()
        field().performScrollTo().assertIsDisplayed()
        composeTestRule.onNode(isDialog()).assertExists()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h120dp-mdpi")
    fun shortWindow_showsTheErrorWhenItAppears() {
        setDialog()
        composeTestRule.onNodeWithText("Nova playlist").performScrollTo()
        part("Obrigatório").assertIsNotDisplayed()

        nameError = PlaylistNameError.Empty

        part("Digite um nome para criar a playlist").assertIsDisplayed()
    }

    private companion object {
        const val FAMILY = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
        const val EMOJI = "🎵"
    }
}
