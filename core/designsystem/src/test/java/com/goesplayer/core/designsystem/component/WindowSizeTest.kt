package com.goesplayer.core.designsystem.component

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowSizeTest {

    @Test
    fun sideBySide_onlyWhenTheWindowIsWiderThanTallAndHasRoomForBothSides() {
        assertTrue(isSideBySide(844.dp, 390.dp))
        assertTrue(isSideBySide(640.dp, 360.dp))
        assertTrue(isSideBySide(1280.dp, 800.dp))
        assertTrue(isSideBySide(841.dp, 701.dp))
        assertFalse(isSideBySide(800.dp, 1280.dp))
        assertFalse(isSideBySide(673.dp, 841.dp))
        assertFalse(isSideBySide(700.dp, 700.dp))
        assertFalse(isSideBySide(500.dp, 300.dp))
        assertTrue(isSideBySide(560.dp, 400.dp))
        assertFalse(isSideBySide(559.9.dp, 400.dp))
    }

    @Test
    fun navigationRail_onPhonesInLandscapeAndOnTablets() {
        assertTrue(usesNavigationRail(844.dp, 390.dp))
        assertTrue(usesNavigationRail(640.dp, 360.dp))
        assertTrue(usesNavigationRail(560.dp, 400.dp))
        assertTrue(usesNavigationRail(800.dp, 1280.dp))
        assertTrue(usesNavigationRail(1280.dp, 800.dp))
        assertTrue(usesNavigationRail(600.dp, 960.dp))
        assertTrue(usesNavigationRail(700.dp, 700.dp))
    }

    @Test
    fun navigationBar_onPhonesInPortraitAndOnSmallWindows() {
        assertFalse(usesNavigationRail(412.dp, 915.dp))
        assertFalse(usesNavigationRail(320.dp, 640.dp))
        assertFalse(usesNavigationRail(599.9.dp, 960.dp))
        assertFalse(usesNavigationRail(500.dp, 300.dp))
        assertFalse(usesNavigationRail(559.9.dp, 400.dp))
    }

    @Test
    fun largeWindow_isWideAndNotLow() {
        assertTrue(isLargeWindow(DpSize(800.dp, 1280.dp)))
        assertTrue(isLargeWindow(DpSize(1280.dp, 800.dp)))
        assertTrue(isLargeWindow(DpSize(600.dp, 480.dp)))
        assertFalse(isLargeWindow(DpSize(599.9.dp, 960.dp)))
        assertFalse(isLargeWindow(DpSize(914.dp, 411.dp)))
        assertFalse(isLargeWindow(DpSize(600.dp, 479.9.dp)))
    }

    @Test
    fun lowWindow_isLowerThan480() {
        assertTrue(isLowWindow(411.dp))
        assertFalse(isLowWindow(480.dp))
    }
}
