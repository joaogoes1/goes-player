package com.goesplayer.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.goesplayer.core.designsystem.R

@Composable
fun SongTotalsText(count: String, totalDurationMs: Long, textAlign: TextAlign? = null) {
    val duration = roundTotalDuration(totalDurationMs)
    val text = duration?.let { stringResource(R.string.collection_details, count, shortDuration(it)) } ?: count
    val description =
        duration?.let { stringResource(R.string.collection_content_description, count, spokenDuration(it)) } ?: count
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
        modifier = Modifier.semantics { contentDescription = description },
    )
}
