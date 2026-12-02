package com.goesplayer.library.impl.ui.artists

import java.text.Normalizer

private val WHITESPACE = Regex("\\s+")

internal fun artistInitials(name: String): String? {
    val initials = Normalizer.normalize(name, Normalizer.Form.NFC).split(WHITESPACE).mapNotNull { it.initial() }
    return when (initials.size) {
        0 -> null
        1 -> initials.single()
        else -> initials.first() + initials.last()
    }
}

private fun String.initial(): String? {
    var index = 0
    while (index < length) {
        val codePoint = codePointAt(index)
        if (Character.isLetterOrDigit(codePoint)) return String(Character.toChars(Character.toUpperCase(codePoint)))
        index += Character.charCount(codePoint)
    }
    return null
}
