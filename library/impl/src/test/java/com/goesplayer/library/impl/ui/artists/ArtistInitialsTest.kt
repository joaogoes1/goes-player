package com.goesplayer.library.impl.ui.artists

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtistInitialsTest {

    @Test
    fun oneWord_hasOneInitial() {
        assertEquals("P", artistInitials("pitty"))
    }

    @Test
    fun moreWords_useTheFirstAndTheLast() {
        assertEquals("BS", artistInitials("Bruno Sá"))
        assertEquals("OS", artistInitials("Os Paralamas do Sucesso"))
        assertEquals("CX", artistInitials("  chitãozinho &  Xororó "))
    }

    @Test
    fun accentsAndDigits_areKept() {
        assertEquals("ÉÁ", artistInitials("élis águas"))
        assertEquals("2", artistInitials("2Pac"))
    }

    @Test
    fun decomposedAccents_becomeOneCharacter() {
        assertEquals("\u00C9\u00C1", artistInitials("e\u0301lis a\u0301guas"))
    }

    @Test
    fun lettersWithoutASingleUppercase_stayOneLetter() {
        assertEquals("\u00DF", artistInitials("\u00DFeta"))
        assertEquals("\uFB01", artistInitials("\uFB01ta"))
    }

    @Test
    fun lettersOutsideTheBasicPlane_areUppercased() {
        assertEquals("\uD801\uDC00", artistInitials("\uD801\uDC28na"))
    }

    @Test
    fun symbols_areSkipped() {
        assertEquals("N", artistInitials("*NSYNC"))
        assertEquals("BC", artistInitials("🎵Banda (Cover)"))
        assertEquals("𝐀", artistInitials("𝐀na"))
    }

    @Test
    fun namesWithoutLettersOrDigits_haveNone() {
        assertNull(artistInitials(""))
        assertNull(artistInitials("!!! ???"))
        assertNull(artistInitials("🎵"))
    }
}
