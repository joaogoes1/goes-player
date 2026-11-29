package com.goesplayer.library

fun songIds(vararg ids: Long): List<SongId> = ids.map(::SongId)
