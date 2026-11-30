package com.goesplayer.library.impl.ui

import com.goesplayer.library.Folder

internal fun List<Folder>.withDisplayNames(): List<Pair<Folder, String>> = zip(displayNames())

internal fun List<Folder>.displayNames(): List<String> {
    val segmentsByPath = associate { folder ->
        folder.path to folder.path.split('/').filter { it.isNotEmpty() }
    }
    val foldersByName = groupBy { it.name }
    return map { folder ->
        val others = foldersByName.getValue(folder.name).filter { it.path != folder.path }
        if (others.isEmpty()) return@map folder.name

        val segments = segmentsByPath.getValue(folder.path)
        val otherSegments = others.map { segmentsByPath.getValue(it.path) }
        val size = (1..segments.size).firstOrNull { size ->
            otherSegments.none { it.takeLast(size) == segments.takeLast(size) }
        } ?: segments.size
        segments.takeLast(size).joinToString("/").ifEmpty { folder.name }
    }
}
