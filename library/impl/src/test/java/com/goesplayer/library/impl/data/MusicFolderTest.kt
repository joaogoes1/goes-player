package com.goesplayer.library.impl.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicFolderTest {

    @Test
    fun relativePath_usesLastSegmentAsName() {
        assertEquals(
            MusicFolder(path = "Music/Samsung", name = "Samsung"),
            musicFolderFromRelativePath("Music/Samsung/"),
        )
    }

    @Test
    fun relativePath_sameNameInDifferentPlaces_hasDifferentPaths() {
        val music = musicFolderFromRelativePath("Music/Teste A/")
        val download = musicFolderFromRelativePath("Download/Teste A/")

        assertEquals(music?.name, download?.name)
        assertEquals("Music/Teste A", music?.path)
        assertEquals("Download/Teste A", download?.path)
    }

    @Test
    fun relativePath_withoutTrailingSlash() {
        assertEquals(
            MusicFolder(path = "Music", name = "Music"),
            musicFolderFromRelativePath("Music"),
        )
    }

    @Test
    fun relativePath_root() {
        assertEquals(MusicFolder(path = "", name = "/"), musicFolderFromRelativePath(""))
        assertEquals(MusicFolder(path = "", name = "/"), musicFolderFromRelativePath("/"))
    }

    @Test
    fun relativePath_null() {
        assertNull(musicFolderFromRelativePath(null))
    }

    @Test
    fun filePath_usesParentDirectory() {
        assertEquals(
            MusicFolder(path = "/storage/emulated/0/Music/Samsung", name = "Samsung"),
            musicFolderFromFilePath("/storage/emulated/0/Music/Samsung/Over_the_Horizon.mp3"),
        )
    }

    @Test
    fun filePath_fileAtFilesystemRoot() {
        assertEquals(MusicFolder(path = "", name = "/"), musicFolderFromFilePath("/song.mp3"))
    }

    @Test
    fun filePath_invalidValues() {
        assertNull(musicFolderFromFilePath(null))
        assertNull(musicFolderFromFilePath(""))
        assertNull(musicFolderFromFilePath("song.mp3"))
    }
}
