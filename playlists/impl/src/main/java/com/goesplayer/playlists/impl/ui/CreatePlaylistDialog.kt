package com.goesplayer.playlists.impl.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.goesplayer.playlists.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.core.designsystem.component.AppDialog
import com.goesplayer.core.designsystem.component.DialogSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
internal fun CreatePlaylistDialog(
    nameError: PlaylistNameError?,
    failedAttempts: Int,
    onNameChange: (String) -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val name = rememberTextFieldState()
    val currentOnNameChange by rememberUpdatedState(onNameChange)
    LaunchedEffect(name) {
        snapshotFlow { name.text.toString() }.collect { currentOnNameChange(it) }
    }
    val confirm = { onConfirm(name.text.toString()) }
    AppDialog(onDismissRequest = onDismiss) {
        DialogSurface(
            title = {
                Text(
                    text = stringResource(R.string.create_playlist_title),
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = { NameField(name = name, error = announced(nameError, failedAttempts), onDone = confirm) },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = Spacing.medium, vertical = Spacing.small),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                Button(onClick = confirm, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.create_playlist_button))
                }
            },
            scrollable = true,
        )
    }
}

@Composable
private fun announced(error: PlaylistNameError?, failedAttempts: Int): PlaylistNameError? {
    var announcedAttempts by remember { mutableIntStateOf(failedAttempts) }
    LaunchedEffect(failedAttempts) {
        if (announcedAttempts != failedAttempts) {
            delay(ERROR_GAP_MS)
            announcedAttempts = failedAttempts
        }
    }
    return error.takeIf { announcedAttempts == failedAttempts }
}

@Composable
private fun NameField(
    name: TextFieldState,
    error: PlaylistNameError?,
    onDone: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val windowInfo = LocalWindowInfo.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(focusRequester, windowInfo, keyboard) {
        focusRequester.requestFocus()
        snapshotFlow { windowInfo.isWindowFocused }.first { it }
        keyboard?.show()
    }
    val errorText = error?.let { stringResource(it.textRes()) }
    OutlinedTextField(
        state = name,
        textStyle = MaterialTheme.typography.bodyLarge,
        labelPosition = TextFieldLabelPosition.Above(),
        label = {
            Text(
                text = stringResource(R.string.playlist_name_label),
                style = MaterialTheme.typography.labelLarge,
            )
        },
        supportingText = { NameSupportingText(errorText = errorText, length = name.text.length) },
        isError = errorText != null,
        inputTransformation = PlaylistNameTransformation,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        onKeyboardAction = { onDone() },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = MaterialTheme.shapes.medium,
        colors = nameFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .semantics { if (errorText != null) error(errorText) },
    )
}

@Composable
private fun NameSupportingText(errorText: String?, length: Int) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(errorText) { if (errorText != null) bringIntoViewRequester.bringIntoView() }
    val counterDescription = stringResource(
        R.string.playlist_name_counter_content_description,
        length,
        PLAYLIST_NAME_MAX_LENGTH,
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester),
    ) {
        Text(
            text = errorText ?: stringResource(R.string.playlist_name_required),
            modifier = Modifier
                .weight(1f)
                .semantics { if (errorText != null) liveRegion = LiveRegionMode.Polite },
        )
        Text(
            text = stringResource(R.string.playlist_name_counter, length, PLAYLIST_NAME_MAX_LENGTH),
            modifier = Modifier.semantics { contentDescription = counterDescription },
        )
    }
}

@Composable
private fun nameFieldColors(): TextFieldColors {
    val container = MaterialTheme.colorScheme.surfaceContainer
    val label = MaterialTheme.colorScheme.onSurface
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        errorContainerColor = container,
        focusedLabelColor = label,
        unfocusedLabelColor = label,
        errorLabelColor = label,
    )
}

private fun PlaylistNameError.textRes(): Int = when (this) {
    PlaylistNameError.Empty -> R.string.playlist_name_empty_message
    PlaylistNameError.Duplicate -> R.string.playlist_name_duplicate_message
}

private const val ERROR_GAP_MS = 200L
