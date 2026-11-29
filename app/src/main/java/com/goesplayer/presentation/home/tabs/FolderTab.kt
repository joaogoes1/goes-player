package com.goesplayer.presentation.home.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import com.goesplayer.library.impl.data.MusicFolder
import com.goesplayer.data.model.Music
import com.goesplayer.presentation.MusicListRouteConfig
import com.goesplayer.presentation.components.SingleTextList

@Composable
fun FolderTab(
    openFolderMusics: (MusicListRouteConfig) -> Unit,
    songList: List<Music>,
) {
    val foldersList = songList.filterFolders()
    val folderNames = foldersList.displayNames()
    SingleTextList(
        title = stringResource(R.string.folder_fragment_title),
        items = folderNames,
        emptyStateMessage = stringResource(R.string.folder_tab_empty_state_message),
        onClick = { position ->
            val folder = foldersList[position]
            openFolderMusics(
                MusicListRouteConfig(
                    pageTitle = folderNames[position],
                    folder = folder.path,
                )
            )
        },
    )
}

private fun List<Music>.filterFolders(): List<MusicFolder> =
    this
        .mapNotNull { music ->
            val path = music.folderPath ?: return@mapNotNull null
            MusicFolder(path = path, name = music.folderName ?: path)
        }
        .distinctBy { it.path }
        .sortedWith(compareBy<MusicFolder> { it.name.lowercase() }.thenBy { it.path })

internal fun List<MusicFolder>.displayNames(): List<String> {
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
