package com.goesplayer.core.designsystem.component

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ContentWidthTest {

    @Test
    fun sidePadding_onlyWhenThereIsMoreRoomThanTheMaximum() {
        assertEquals(0.dp, contentSidePadding(400.dp))
        assertEquals(0.dp, contentSidePadding(840.dp))
        assertEquals(220.dp, contentSidePadding(1280.dp))
    }
}
