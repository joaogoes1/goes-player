package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.goesplayer.core.designsystem.R

@Composable
fun LoadingScreen() {
    Box(
        Modifier.fillMaxSize(),
    ) {
        val description = stringResource(R.string.loading_content_description)
        CircularProgressIndicator(
            modifier = Modifier
                .align(Alignment.Center)
                .semantics { contentDescription = description },
        )
    }
}