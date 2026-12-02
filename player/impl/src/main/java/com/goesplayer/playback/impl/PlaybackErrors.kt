package com.goesplayer.playback.impl

import androidx.media3.common.PlaybackException
import com.goesplayer.playback.PlaybackError

internal fun PlaybackException.toPlaybackError(): PlaybackError = when (errorCode) {
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
    -> PlaybackError.FileUnavailable

    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    -> PlaybackError.UnsupportedFormat

    else -> PlaybackError.Other
}

internal fun PlaybackException.isCausedByTheSong(): Boolean =
    errorCode in FILE_READ_ERRORS || toPlaybackError() != PlaybackError.Other

private val FILE_READ_ERRORS = PlaybackException.ERROR_CODE_IO_UNSPECIFIED until 3000
