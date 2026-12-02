package com.goesplayer.playlists.impl.ui

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.then
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.maxTextLength
import java.text.BreakIterator

internal const val PLAYLIST_NAME_MAX_LENGTH = 40

internal val PlaylistNameTransformation = LineBreaksAsSpaces.then(NameLimit)

private val LineBreak = "\\r\\n|[\\n\\r\\u0085\\u2028\\u2029]".toRegex()

private object LineBreaksAsSpaces : InputTransformation {

    override fun TextFieldBuffer.transformInput() {
        LineBreak.findAll(asCharSequence().toString()).toList().asReversed().forEach {
            replace(it.range.first, it.range.last + 1, " ")
        }
    }
}

private object NameLimit : InputTransformation {

    override fun SemanticsPropertyReceiver.applySemantics() {
        maxTextLength = PLAYLIST_NAME_MAX_LENGTH
    }

    override fun TextFieldBuffer.transformInput() {
        val excess = length - PLAYLIST_NAME_MAX_LENGTH
        if (excess <= 0) return
        val change = changes.getRange(changes.changeCount - 1)
        val text = asCharSequence().toString()
        val end = BreakIterator.getCharacterInstance().run {
            setText(text)
            (change.max - excess).let { if (isBoundary(it)) it else preceding(it) }
        }
        if (end < change.min) revertAllChanges() else delete(end, change.max)
    }
}
