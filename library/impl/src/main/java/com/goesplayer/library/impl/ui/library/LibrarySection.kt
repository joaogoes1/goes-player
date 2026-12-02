package com.goesplayer.library.impl.ui.library

import androidx.annotation.StringRes
import com.goesplayer.library.impl.R

enum class LibrarySection(@StringRes val title: Int) {
    Songs(R.string.library_section_songs),
    Albums(R.string.library_section_albums),
    Artists(R.string.library_section_artists),
    Genres(R.string.library_section_genres),
    Folders(R.string.library_section_folders),
}
