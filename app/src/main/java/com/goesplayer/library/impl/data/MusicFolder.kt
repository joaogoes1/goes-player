package com.goesplayer.library.impl.data

data class MusicFolder(
    val path: String,
    val name: String,
)

private const val ROOT_FOLDER_NAME = "/"

fun musicFolderFromRelativePath(relativePath: String?): MusicFolder? {
    if (relativePath == null) return null
    return musicFolderFromDirectory(relativePath)
}

fun musicFolderFromFilePath(filePath: String?): MusicFolder? {
    if (filePath.isNullOrBlank()) return null
    val lastSlash = filePath.trimEnd('/').lastIndexOf('/')
    if (lastSlash < 0) return null
    return musicFolderFromDirectory(filePath.substring(0, lastSlash))
}

private fun musicFolderFromDirectory(directory: String): MusicFolder {
    val path = directory.trimEnd('/')
    val name = path.substringAfterLast('/')
    return MusicFolder(
        path = path,
        name = name.ifEmpty { ROOT_FOLDER_NAME },
    )
}
