package com.goesplayer.playlists.impl.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PlaylistNameKeyTest {

    @Test
    fun ignoresCaseAccentsAndOuterSpaces() {
        assertEquals(playlistNameKey("Música Brasileira"), playlistNameKey("  MUSICA brasileira "))
        assertEquals(playlistNameKey("Ação"), playlistNameKey("acao"))
        assertEquals(playlistNameKey("Pão de Açúcar"), playlistNameKey("PAO DE ACUCAR"))
    }

    @Test
    fun keepsDifferentNamesApart() {
        assertNotEquals(playlistNameKey("Rock"), playlistNameKey("Rock 2"))
        assertNotEquals(playlistNameKey("Rock Pop"), playlistNameKey("RockPop"))
    }
}
