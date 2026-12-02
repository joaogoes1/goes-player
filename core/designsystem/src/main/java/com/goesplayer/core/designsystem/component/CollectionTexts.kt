package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.R

private const val LARGE_FONT_MAX_LINES = 3

@Composable
fun CollectionTexts(
    title: String,
    details: List<String>,
    count: String,
    titleStyle: TextStyle,
    titleMaxLines: Int,
    modifier: Modifier = Modifier,
    largeFontTitleMaxLines: Int = LARGE_FONT_MAX_LINES,
) {
    val description = (details + count).fold(title) { text, detail ->
        stringResource(R.string.collection_content_description, text, detail)
    }
    val largeFont = LocalDensity.current.fontScale > 1f
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Text(
            text = title,
            style = titleStyle,
            maxLines = if (largeFont) largeFontTitleMaxLines else titleMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        if (largeFont) {
            details.forEach { DetailText(text = it, maxLines = LARGE_FONT_MAX_LINES) }
            DetailText(text = count, maxLines = Int.MAX_VALUE)
        } else {
            DetailText(
                text = (details + count).reduce { text, detail ->
                    stringResource(R.string.collection_details, text, detail)
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DetailText(text: String, maxLines: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
