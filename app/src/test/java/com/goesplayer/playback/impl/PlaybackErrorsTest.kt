package com.goesplayer.playback.impl

import androidx.media3.common.PlaybackException
import com.goesplayer.playback.PlaybackError
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaybackErrorsTest {

    @Test
    fun missingOrUnreadableFiles_areUnavailable() {
        assertCategory(
            PlaybackError.FileUnavailable,
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
        )
    }

    @Test
    fun filesThatCannotBeParsedOrDecoded_areUnsupported() {
        assertCategory(
            PlaybackError.UnsupportedFormat,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        )
    }

    @Test
    fun everythingElse_isAnotherError() {
        assertCategory(
            PlaybackError.Other,
            PlaybackException.ERROR_CODE_UNSPECIFIED,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
            PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
            PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK,
            PlaybackException.CUSTOM_ERROR_CODE_BASE,
        )
    }

    private fun assertCategory(expected: PlaybackError, vararg errorCodes: Int) {
        errorCodes.forEach { code ->
            assertEquals("code $code", expected, PlaybackException(null, null, code).toPlaybackError())
        }
    }
}
