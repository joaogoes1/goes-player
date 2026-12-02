package com.goesplayer.core.designsystem

import androidx.compose.material3.contentColorFor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppColorSchemeTest {

    private val surfaces = with(AppColorScheme) {
        listOf(
            background,
            surface,
            surfaceVariant,
            surfaceBright,
            surfaceContainerLow,
            surfaceContainer,
            surfaceContainerHigh,
            surfaceContainerHighest,
        )
    }

    @Test
    fun `text colors reach 4_5 to 1 on every surface`() {
        val texts = with(AppColorScheme) { listOf(onSurface, onSurfaceVariant, primary, error) }
        surfaces.forEach { surface -> texts.forEach { text -> assertContrast(4.5, text, surface) } }
    }

    @Test
    fun `text on colored containers reaches 4_5 to 1`() {
        with(AppColorScheme) {
            assertContrast(4.5, onPrimary, primary)
            assertContrast(4.5, onPrimaryContainer, primaryContainer)
            assertContrast(4.5, onSurface, primaryContainer)
            assertContrast(4.5, onSurfaceVariant, primaryContainer)
            assertContrast(4.5, onError, error)
            assertContrast(4.5, onErrorContainer, errorContainer)
            assertContrast(4.5, inverseOnSurface, inverseSurface)
            assertContrast(4.5, inversePrimary, inverseSurface)
        }
    }

    @Test
    fun `outlines reach 3 to 1 on every surface`() {
        surfaces.forEach { surface -> assertContrast(3.0, AppColorScheme.outline, surface) }
    }

    @Test
    fun `containers use the main content color`() {
        with(AppColorScheme) {
            listOf(surfaceContainerLow, surfaceContainer, surfaceContainerHigh, surfaceContainerHighest).forEach {
                assertEquals(onSurface, contentColorFor(it))
            }
        }
    }

    private fun assertContrast(minimum: Double, first: Color, second: Color) {
        val (darker, lighter) = listOf(first.luminance(), second.luminance()).sorted()
        val ratio = (lighter + 0.05) / (darker + 0.05)
        assertTrue("contrast $ratio < $minimum between $first and $second", ratio >= minimum)
    }
}
