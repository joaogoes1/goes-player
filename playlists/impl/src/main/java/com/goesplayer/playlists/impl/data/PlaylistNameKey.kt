package com.goesplayer.playlists.impl.data

import java.text.Normalizer
import java.util.Locale

private val combiningMarks = "\\p{Mn}+".toRegex()

fun playlistNameKey(name: String): String =
    Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .lowercase(Locale.ROOT)
