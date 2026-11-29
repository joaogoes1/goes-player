package com.goesplayer.presentation.home.tabs

import com.goesplayer.library.impl.data.MusicFolder
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderDisplayNamesTest {

    private fun folder(path: String) = MusicFolder(path = path, name = path.substringAfterLast('/'))

    @Test
    fun uniqueNames_areShownAsIs() {
        val folders = listOf(folder("Music/Samsung"), folder("Music/Teste B"))

        assertEquals(listOf("Samsung", "Teste B"), folders.displayNames())
    }

    @Test
    fun repeatedNames_showPathFromTheFolderThatTellsThemApart() {
        val folders = listOf(
            folder("Download/Teste A"),
            folder("Music/Teste A"),
            folder("Music/Teste B"),
        )

        assertEquals(
            listOf("Download/Teste A", "Music/Teste A", "Teste B"),
            folders.displayNames(),
        )
    }

    @Test
    fun repeatedNames_showWholePathBetweenTheTieBreakerAndTheFolder() {
        val folders = listOf(
            folder("Download/Rock/2020/Teste A"),
            folder("Music/Rock/2020/Teste A"),
        )

        assertEquals(
            listOf("Download/Rock/2020/Teste A", "Music/Rock/2020/Teste A"),
            folders.displayNames(),
        )
    }

    @Test
    fun repeatedNames_hideFoldersAboveTheTieBreaker() {
        val folders = listOf(
            folder("/storage/emulated/0/Download/Teste A"),
            folder("/storage/emulated/0/Music/Teste A"),
        )

        assertEquals(listOf("Download/Teste A", "Music/Teste A"), folders.displayNames())
    }

    @Test
    fun repeatedNames_eachFolderUsesItsOwnTieBreaker() {
        val folders = listOf(
            folder("Music/Rock/Teste A"),
            folder("Music/Pop/Teste A"),
            folder("Download/Teste A"),
        )

        assertEquals(
            listOf("Rock/Teste A", "Pop/Teste A", "Download/Teste A"),
            folders.displayNames(),
        )
    }

    @Test
    fun repeatedNames_pathInsideTheOther_showsWholePath() {
        val folders = listOf(folder("Teste A"), folder("Music/Teste A"))

        assertEquals(listOf("Teste A", "Music/Teste A"), folders.displayNames())
    }
}
