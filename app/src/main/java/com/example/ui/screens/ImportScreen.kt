package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.m3u.PasteKind
import com.example.ui.ImportMethod
import com.example.ui.ImportUiState
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LiveRuby
import com.example.ui.theme.LiveRubyContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalGoldContainer
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleBorderGold

@Composable
fun ImportScreen(
    uiState: ImportUiState,
    onSelectMethod: (ImportMethod) -> Unit,
    onPlaylistNameChange: (String) -> Unit,
    onPasteTextChange: (String) -> Unit,
    onUrlTextChange: (String) -> Unit,
    onUserAgentChange: (String) -> Unit,
    onReplaceExistingChange: (Boolean) -> Unit,
    onFilePicked: (android.net.Uri?) -> Unit,
    onClearFields: () -> Unit,
    onSubmitImport: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardEmptyMsg = stringResource(R.string.clipboard_empty_toast)
    val clipboardPastedMsg = stringResource(R.string.clipboard_pasted_toast)

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onFilePicked(uri)
        }
    }

    fun readClipboard(): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.import_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )
                Text(
                    text = stringResource(R.string.import_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
            }

            // Segmented Import Method Selector
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MethodTabButton(
                        label = stringResource(R.string.import_tab_paste),
                        icon = Icons.Rounded.ContentPaste,
                        selected = uiState.method == ImportMethod.PASTE,
                        onClick = { onSelectMethod(ImportMethod.PASTE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_tab_paste")
                    )
                    MethodTabButton(
                        label = stringResource(R.string.import_tab_url),
                        icon = Icons.Rounded.Link,
                        selected = uiState.method == ImportMethod.URL,
                        onClick = { onSelectMethod(ImportMethod.URL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_tab_url")
                    )
                    MethodTabButton(
                        label = stringResource(R.string.import_tab_file),
                        icon = Icons.Rounded.UploadFile,
                        selected = uiState.method == ImportMethod.FILE,
                        onClick = { onSelectMethod(ImportMethod.FILE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_tab_file")
                    )
                }
            }

            // Playlist Name (Optional)
            OutlinedTextField(
                value = uiState.playlistName,
                onValueChange = onPlaylistNameChange,
                label = { Text(stringResource(R.string.playlist_name_label)) },
                placeholder = { Text(stringResource(R.string.playlist_name_hint), color = SlateText.copy(alpha = 0.7f)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = royalTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_playlist_name_input")
            )

            // Active Import Method Body
            when (uiState.method) {
                ImportMethod.PASTE -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val pasted = readClipboard()
                                        if (pasted.isNullOrBlank()) {
                                            onNotifyMessage(clipboardEmptyMsg)
                                        } else {
                                            onPasteTextChange(pasted)
                                            onNotifyMessage(clipboardPastedMsg)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalGoldContainer,
                                        contentColor = RoyalGoldBright
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("paste_from_clipboard_button")
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_paste))
                                }

                                OutlinedButton(
                                    onClick = onClearFields,
                                    enabled = uiState.pasteText.isNotEmpty(),
                                    border = BorderStroke(1.dp, SubtleBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SlateText),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("clear_paste_button")
                                ) {
                                    Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_clear))
                                }
                            }

                            OutlinedTextField(
                                value = uiState.pasteText,
                                onValueChange = onPasteTextChange,
                                label = { Text(stringResource(R.string.paste_content_label)) },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.paste_content_hint),
                                        color = SlateText.copy(alpha = 0.65f)
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = IvoryText
                                ),
                                minLines = 6,
                                maxLines = 12,
                                shape = RoundedCornerShape(12.dp),
                                colors = royalTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("paste_m3u_textarea")
                            )

                            // Live Format Detection Pill
                            AnimatedVisibility(visible = uiState.pasteInspection.kind != PasteKind.EMPTY) {
                                val badgeText = when (uiState.pasteInspection.kind) {
                                    PasteKind.M3U_CONTENT -> stringResource(
                                        R.string.import_format_detected_m3u,
                                        uiState.pasteInspection.detectedEntries
                                    )
                                    PasteKind.PLAYLIST_URL -> stringResource(R.string.import_format_detected_url)
                                    PasteKind.DIRECT_STREAM_URL -> stringResource(R.string.import_format_detected_stream)
                                    PasteKind.EMPTY -> ""
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldContainer,
                                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EmeraldSuccess
                                        )
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.paste_helper),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText
                            )
                        }
                    }
                }

                ImportMethod.URL -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.urlText,
                                onValueChange = onUrlTextChange,
                                label = { Text(stringResource(R.string.url_input_label)) },
                                placeholder = { Text(stringResource(R.string.url_input_hint), color = SlateText.copy(alpha = 0.7f)) },
                                singleLine = true,
                                trailingIcon = {
                                    OutlinedButton(
                                        onClick = {
                                            val pasted = readClipboard()
                                            if (pasted.isNullOrBlank()) {
                                                onNotifyMessage(clipboardEmptyMsg)
                                            } else {
                                                onUrlTextChange(pasted)
                                                onNotifyMessage(clipboardPastedMsg)
                                            }
                                        },
                                        border = BorderStroke(0.dp, androidx.compose.ui.graphics.Color.Transparent),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldBright),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(end = 4.dp)
                                            .testTag("url_paste_button")
                                    ) {
                                        Text(stringResource(R.string.action_paste), style = MaterialTheme.typography.labelMedium)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = royalTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("import_url_input")
                            )

                            OutlinedTextField(
                                value = uiState.customUserAgent,
                                onValueChange = onUserAgentChange,
                                label = { Text(stringResource(R.string.url_user_agent_label)) },
                                placeholder = { Text(stringResource(R.string.url_user_agent_hint), color = SlateText.copy(alpha = 0.7f)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = royalTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("import_user_agent_input")
                            )
                        }
                    }
                }

                ImportMethod.FILE -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.selectedFileUri != null) SubtleBorderGold else SubtleBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(RoyalGoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Text(
                                text = stringResource(R.string.file_picker_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText
                            )
                            Text(
                                text = stringResource(R.string.file_picker_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText
                            )

                            if (uiState.selectedFileName != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldContainer,
                                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = stringResource(R.string.file_selected_format, uiState.selectedFileName),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldSuccess,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    fileLauncher.launch(
                                        arrayOf(
                                            "audio/x-mpegurl",
                                            "application/x-mpegurl",
                                            "application/vnd.apple.mpegurl",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                },
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldBright),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("pick_m3u_file_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.file_picker_button))
                            }
                        }
                    }
                }
            }

            // Replace vs Add Switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onReplaceExistingChange(!uiState.replaceExisting) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.replaceExisting) {
                                stringResource(R.string.import_mode_replace)
                            } else {
                                stringResource(R.string.import_mode_add)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText
                        )
                    }
                    Switch(
                        checked = uiState.replaceExisting,
                        onCheckedChange = onReplaceExistingChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = RoyalGold,
                            uncheckedThumbColor = SlateText,
                            uncheckedTrackColor = ObsidianElevated
                        ),
                        modifier = Modifier.testTag("import_replace_switch")
                    )
                }
            }

            // Error Feedback Banner
            AnimatedVisibility(visible = uiState.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LiveRubyContainer,
                    border = BorderStroke(1.dp, LiveRuby.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = LiveRuby)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = uiState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText
                        )
                    }
                }
            }

            // Primary Import CTA
            Button(
                onClick = onSubmitImport,
                enabled = !uiState.isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalGold,
                    contentColor = ObsidianBg,
                    disabledContainerColor = RoyalGold.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_import_button")
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        color = ObsidianBg,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.import_in_progress),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.action_import_now),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MethodTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) RoyalGoldContainer else androidx.compose.ui.graphics.Color.Transparent,
        border = if (selected) BorderStroke(1.dp, SubtleBorderGold) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) RoyalGoldBright else SlateText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) RoyalGoldBright else SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun royalTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RoyalGold,
    unfocusedBorderColor = SubtleBorder,
    focusedLabelColor = RoyalGoldBright,
    unfocusedLabelColor = SlateText,
    focusedContainerColor = ObsidianBg,
    unfocusedContainerColor = ObsidianBg,
    focusedTextColor = IvoryText,
    unfocusedTextColor = IvoryText,
    cursorColor = RoyalGold
)
