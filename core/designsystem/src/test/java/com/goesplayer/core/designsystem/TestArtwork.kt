package com.goesplayer.core.designsystem

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import java.io.ByteArrayOutputStream

internal fun artworkBytes(sizePx: Int): ByteArray =
    ByteArrayOutputStream().use { output ->
        createBitmap(sizePx, sizePx).compress(Bitmap.CompressFormat.PNG, 100, output)
        output.toByteArray()
    }
