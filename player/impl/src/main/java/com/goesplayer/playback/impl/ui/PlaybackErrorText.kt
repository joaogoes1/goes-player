package com.goesplayer.playback.impl.ui

import androidx.annotation.StringRes
import com.goesplayer.playback.impl.R
import com.goesplayer.playback.PlaybackError

@get:StringRes
internal val PlaybackError.message: Int
    get() = when (this) {
        PlaybackError.FileUnavailable -> R.string.player_error_file_unavailable
        PlaybackError.UnsupportedFormat -> R.string.player_error_unsupported_format
        PlaybackError.Other -> R.string.player_error_other
    }

@get:StringRes
internal val PlaybackError.shortMessage: Int
    get() = when (this) {
        PlaybackError.FileUnavailable -> R.string.mini_player_error_file_unavailable
        PlaybackError.UnsupportedFormat -> R.string.mini_player_error_unsupported_format
        PlaybackError.Other -> R.string.mini_player_error_other
    }
