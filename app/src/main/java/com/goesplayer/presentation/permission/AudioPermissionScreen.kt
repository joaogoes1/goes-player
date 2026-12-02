package com.goesplayer.presentation.permission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.designsystem.Spacing

const val AUDIO_PERMISSION_SCREEN_TAG = "audio_permission_screen"
internal const val AUDIO_PERMISSION_CONTENT_TAG = "audio_permission_content"
internal const val AUDIO_PERMISSION_BUTTON_ICON_TAG = "audio_permission_button_icon"

@Composable
fun AudioPermissionScreen(
    state: AudioPermissionState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val isPermanentlyDenied = state == AudioPermissionState.PermanentlyDenied
    val title = stringResource(
        if (isPermanentlyDenied) R.string.audio_permission_denied_title else R.string.audio_permission_title
    )
    BoxWithConstraints(
        modifier = Modifier
            .testTag(AUDIO_PERMISSION_SCREEN_TAG)
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .semantics { paneTitle = title },
    ) {
        val viewportHeight = maxHeight
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier
                    .heightIn(min = viewportHeight)
                    .widthIn(max = MAX_CONTENT_WIDTH)
                    .fillMaxWidth()
                    .padding(Spacing.large),
            ) {
                Spacer(Modifier.weight(1f))
                Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                    modifier = Modifier.testTag(AUDIO_PERMISSION_CONTENT_TAG),
                ) {
                    if (isPermanentlyDenied) {
                        PermanentlyDeniedContent(title)
                    } else {
                        RequestContent(title)
                    }
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(Spacing.large))
                if (isPermanentlyDenied) {
                    PermissionButton(
                        text = stringResource(R.string.audio_permission_open_settings_button),
                        trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                        onClick = onOpenSettings,
                    )
                } else {
                    PermissionButton(
                        text = stringResource(R.string.audio_permission_allow_button),
                        trailingIcon = null,
                        onClick = onRequestPermission,
                    )
                }
            }
        }
    }
}

@Composable
private fun RequestContent(title: String) {
    PermissionIcon(
        icon = Icons.Outlined.MusicNote,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier
            .padding(top = Spacing.small)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        PermissionTitle(title)
    }
    PermissionDescription(stringResource(R.string.audio_permission_description))
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier.padding(top = Spacing.extraSmall),
    ) {
        PermissionFact(stringResource(R.string.audio_permission_scope))
        PermissionFact(stringResource(R.string.audio_permission_change_later))
    }
}

@Composable
private fun PermanentlyDeniedContent(title: String) {
    PermissionIcon(
        icon = Icons.Outlined.Lock,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.primary,
    )
    PermissionTitle(
        text = title,
        modifier = Modifier
            .padding(top = Spacing.small)
            .semantics { heading() },
    )
    PermissionDescription(stringResource(R.string.audio_permission_permanently_denied_description))
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier
            .padding(top = Spacing.extraSmall)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)
            .padding(Spacing.medium),
    ) {
        SettingsStep(
            number = 1,
            text = stringResource(
                R.string.audio_permission_step_open_settings,
                stringResource(R.string.audio_permission_open_settings_button),
            ),
        )
        SettingsStep(number = 2, text = stringResource(R.string.audio_permission_step_permissions))
        SettingsStep(number = 3, text = stringResource(R.string.audio_permission_step_allow))
    }
}

@Composable
private fun PermissionIcon(icon: ImageVector, containerColor: Color, contentColor: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(112.dp)
            .background(containerColor, MaterialTheme.shapes.extraLarge),
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(56.dp))
    }
}

@Composable
private fun PermissionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = MaterialTheme.typography.headlineLarge, modifier = modifier)
}

@Composable
private fun PermissionDescription(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PermissionFact(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Icon(
            Icons.Filled.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SettingsStep(number: Int, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = stringResource(R.string.audio_permission_step_number, number),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = AnnotatedString.fromHtml(text),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun PermissionButton(text: String, trailingIcon: ImageVector?, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (trailingIcon != null) {
            Spacer(Modifier.width(10.dp))
            Icon(
                trailingIcon,
                contentDescription = null,
                modifier = Modifier
                    .testTag(AUDIO_PERMISSION_BUTTON_ICON_TAG)
                    .size(20.dp),
            )
        }
    }
}

private val MAX_CONTENT_WIDTH = 560.dp

@Preview
@Composable
private fun AudioPermissionScreenDeniedPreview() {
    AppTheme {
        AudioPermissionScreen(AudioPermissionState.Denied, {}, {})
    }
}

@Preview
@Composable
private fun AudioPermissionScreenPermanentlyDeniedPreview() {
    AppTheme {
        AudioPermissionScreen(AudioPermissionState.PermanentlyDenied, {}, {})
    }
}
