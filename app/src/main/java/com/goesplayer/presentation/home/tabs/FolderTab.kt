package com.goesplayer.presentation.home.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.library.Folder
import com.goesplayer.library.SongCollection
import com.goesplayer.library.impl.ui.displayNames
import com.goesplayer.presentation.components.SingleTextList

@Composable
fun FolderTab(
    openCollection: (SongCollection) -> Unit,
    songList: List<Song>,
) {
    val foldersList = songList.filterFolders()
    val folderNames = foldersList.displayNames()
    SingleTextList(
        title = stringResource(R.string.folder_fragment_title),
        items = foldersList.zip(folderNames),
        key = { (folder, _) -> folder.path },
        text = { (_, name) -> name },
        emptyStateMessage = stringResource(R.string.folder_tab_empty_state_message),
        onClick = { (folder, _) -> openCollection(SongCollection.ByFolder(folder.path)) },
    )
}

private fun List<Song>.filterFolders(): List<Folder> =
    this
        .filter { it.folderPath != null }
        .groupBy { it.folderPath!! }
        .map { (path, songs) -> Folder(path = path, name = songs.first().folderName ?: path, songCount = songs.size) }
        .sortedWith(compareBy<Folder> { it.name.lowercase() }.thenBy { it.path })
