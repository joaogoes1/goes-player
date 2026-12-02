package com.goesplayer.presentation.permission

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
class AudioPermissionScreenContentTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<String>()
    private var state: AudioPermissionState by mutableStateOf(AudioPermissionState.Denied)

    private fun setScreen(state: AudioPermissionState, fontScale: Float = 1f) {
        this.state = state
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                AppTheme {
                    AudioPermissionScreen(
                        state = this.state,
                        onRequestPermission = { events += "request" },
                        onOpenSettings = { events += "settings" },
                    )
                }
            }
        }
    }

    private fun showState(state: AudioPermissionState) {
        this.state = state
        composeTestRule.waitForIdle()
    }

    private fun button(text: String) = composeTestRule.onNode(hasText(text) and hasClickAction())

    private fun assertNoTextContains(text: String) {
        composeTestRule.onAllNodesWithText(text, substring = true, ignoreCase = true, useUnmergedTree = true)
            .assertCountEquals(0)
    }

    private fun assertMusicAndAudioIsNotNamed() {
        assertNoTextContains("música e áudio")
        assertNoTextContains("músicas e áudio")
    }

    @Test
    fun denied_asksForAccess_andRequestsOnClick() {
        setScreen(AudioPermissionState.Denied)

        composeTestRule.onNodeWithText(DESCRIPTION).assertIsDisplayed()
        composeTestRule.onNodeWithText(CHANGE_LATER).assertIsDisplayed()
        button(OPEN_SETTINGS).assertDoesNotExist()
        button(ALLOW).performClick()

        assertEquals(listOf("request"), events)
    }

    @Test
    fun permanentlyDenied_explainsTheSteps_andOpensSettingsOnClick() {
        setScreen(AudioPermissionState.PermanentlyDenied)

        listOf(
            "Toque em Abrir configurações.",
            "Entre em Permissões.",
        ).forEach { composeTestRule.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed() }
        listOf("1.", "2.", "3.").forEach {
            composeTestRule.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed()
        }
        button(ALLOW).assertDoesNotExist()
        button(OPEN_SETTINGS).performClick()

        assertEquals(listOf("settings"), events)
    }

    @Test
    @Config(sdk = [37])
    fun android13AndUp_promisesOnlyAudio_andNamesMusicAndAudio() {
        setScreen(AudioPermissionState.Denied)

        composeTestRule.onNodeWithText("Só arquivos de áudio. Fotos e documentos ficam de fora.").assertIsDisplayed()

        showState(AudioPermissionState.PermanentlyDenied)

        composeTestRule.onNodeWithText(DENIED_DESCRIPTION_START + "a música e áudio.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Escolha Música e áudio e marque Permitir.", useUnmergedTree = true)
            .assertIsDisplayed()
        assertNoTextContains("Arquivos e mídia")
    }

    @Test
    @Config(sdk = [31])
    fun android12_tellsWhatTheSystemAsks_andNamesFilesAndMedia() {
        setScreen(AudioPermissionState.Denied)

        composeTestRule.onNodeWithText(SCOPE_ANDROID_11_AND_12).assertIsDisplayed()
        assertNoTextContains("Só arquivos de áudio")
        assertNoTextContains("mídia e arquivos")

        showState(AudioPermissionState.PermanentlyDenied)

        composeTestRule.onNodeWithText(DENIED_DESCRIPTION_START + "a arquivos e mídia.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Escolha Arquivos e mídia e permita o acesso.", useUnmergedTree = true)
            .assertIsDisplayed()
        assertMusicAndAudioIsNotNamed()
    }

    @Test
    @Config(sdk = [29])
    fun android10_namesStorage() {
        setScreen(AudioPermissionState.Denied)

        composeTestRule.onNodeWithText(SCOPE_UP_TO_ANDROID_10).assertIsDisplayed()

        showState(AudioPermissionState.PermanentlyDenied)

        composeTestRule.onNodeWithText(DENIED_DESCRIPTION_START + "ao armazenamento.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Escolha Armazenamento e permita o acesso.", useUnmergedTree = true)
            .assertIsDisplayed()
        assertMusicAndAudioIsNotNamed()
        assertNoTextContains("Arquivos e mídia")
    }

    @Test
    @Config(sdk = [37])
    fun title_isTheFirstHeading_andThePaneTitle() {
        setScreen(AudioPermissionState.Denied)

        assertTitle(REQUEST_TITLE)
        composeTestRule.onNode(isHeading()).assert(hasText(APP_NAME))

        showState(AudioPermissionState.PermanentlyDenied)

        assertTitle(DENIED_TITLE)
    }

    private fun assertTitle(title: String) {
        val heading = composeTestRule.onNode(isHeading()).assert(hasText(title))
        composeTestRule.onNodeWithTag(AUDIO_PERMISSION_SCREEN_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title))
        val firstText = composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes()
            .minBy { it.boundsInRoot.top }
        assertEquals(heading.fetchSemanticsNode().id, firstText.id)
    }

    @Test
    fun iconsAreDecorative_andButtonsAreTallEnough() {
        setScreen(AudioPermissionState.Denied)
        assertNoDescribedNodes()
        button(ALLOW).assert(hasRole(Role.Button)).assertHeightIsAtLeast(48.dp)

        showState(AudioPermissionState.PermanentlyDenied)
        assertNoDescribedNodes()
        button(OPEN_SETTINGS).assert(hasRole(Role.Button)).assertHeightIsAtLeast(48.dp)
    }

    private fun assertNoDescribedNodes() {
        composeTestRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription),
            useUnmergedTree = true,
        ).assertCountEquals(0)
    }

    @Test
    fun contentFits_isCenteredAboveTheButton_withoutScrolling() {
        setScreen(AudioPermissionState.Denied)
        assertCenteredWithoutScrolling()

        showState(AudioPermissionState.PermanentlyDenied)
        assertCenteredWithoutScrolling()
    }

    private fun assertCenteredWithoutScrolling() {
        val root = composeTestRule.onNode(isRoot()).getUnclippedBoundsInRoot()
        val content = composeTestRule.onNodeWithTag(AUDIO_PERMISSION_CONTENT_TAG).getUnclippedBoundsInRoot()
        val button = composeTestRule.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        val gapAbove = content.top - root.top - PADDING
        val gapBelow = button.top - PADDING - content.bottom
        assertTrue("$content $button", gapAbove > 0.dp)
        assertEquals(gapAbove.value, gapBelow.value, 1f)
        assertEquals(root.bottom.value - PADDING.value, button.bottom.value, 1f)
        assertEquals(0f, scrollRange())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun landscape_scrollsToTheButton() {
        setScreen(AudioPermissionState.Denied)
        assertScrollsToTheButton(ALLOW)

        showState(AudioPermissionState.PermanentlyDenied)
        assertScrollsToTheButton(OPEN_SETTINGS)
    }

    @Test
    @Config(sdk = [37], qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun largeFont_onANarrowScreen_scrollsAndCutsNothing() {
        setScreen(AudioPermissionState.Denied, fontScale = 2f)
        assertScrollsToTheButton(ALLOW)
        assertNothingIsCut()

        showState(AudioPermissionState.PermanentlyDenied)
        assertScrollsToTheButton(OPEN_SETTINGS)
        assertNothingIsCut()
        assertTheButtonIconIsVisible()
    }

    private fun assertTheButtonIconIsVisible() {
        val button = button(OPEN_SETTINGS).getUnclippedBoundsInRoot()
        val icon = composeTestRule.onNodeWithTag(AUDIO_PERMISSION_BUTTON_ICON_TAG, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue("$icon $button", icon.right - icon.left > 0.dp && icon.right <= button.right)
    }

    @Test
    @Config(sdk = [31], qualifiers = "pt-rBR-w320dp-h640dp-mdpi")
    fun largeFont_onAndroid12_scalesLinearly_andCutsNothing() {
        largeFont_onANarrowScreen_scrollsAndCutsNothing()
    }

    private fun assertScrollsToTheButton(text: String) {
        assertTrue(scrollRange() > 0f)
        button(text).performScrollTo().assertIsFullyDisplayed()
        composeTestRule.onNode(isHeading()).performScrollTo().assertIsFullyDisplayed()
    }

    private fun assertNothingIsCut() {
        composeTestRule.textLayouts().forEach { assertFalse(it.text, it.isCut) }
    }

    private fun scrollRange(): Float =
        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
            .maxValue()

    private fun SemanticsNodeInteraction.assertIsFullyDisplayed() {
        val bounds = getUnclippedBoundsInRoot()
        val root = composeTestRule.onNode(isRoot()).getUnclippedBoundsInRoot()
        assertTrue("$bounds", bounds.top >= root.top && bounds.bottom <= root.bottom)
        assertTrue("$bounds", bounds.left >= root.left && bounds.right <= root.right)
    }

    private fun hasRole(role: Role) = SemanticsMatcher("role $role") {
        it.config.getOrNull(SemanticsProperties.Role) == role
    }

    private companion object {
        const val APP_NAME = "Góes Player"
        const val REQUEST_TITLE = "Acesso às suas músicas"
        const val DENIED_TITLE = "O acesso às músicas está desligado"
        const val DESCRIPTION = "Para listar e tocar as músicas, " +
            "o Góes Player precisa acessar os arquivos de áudio do seu dispositivo."
        const val CHANGE_LATER = "Você pode mudar isso depois nas configurações do Android."
        const val ONLY_AUDIO = ", mas o Góes Player só procura os arquivos de áudio."
        const val SCOPE_UP_TO_ANDROID_10 = "O Android vai pedir acesso a fotos, mídia e arquivos$ONLY_AUDIO"
        const val SCOPE_ANDROID_11_AND_12 = "O Android vai pedir acesso a fotos e mídia$ONLY_AUDIO"
        const val DENIED_DESCRIPTION_START = "O acesso às músicas foi negado. " +
            "Para usar o Góes Player, abra as configurações do app e permita o acesso "
        const val ALLOW = "Permitir acesso"
        const val OPEN_SETTINGS = "Abrir configurações"
        val PADDING = 24.dp
    }
}
