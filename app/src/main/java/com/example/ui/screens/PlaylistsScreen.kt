package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlaylistEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LiveRuby
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalGoldContainer
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistEntity>,
    refreshingPlaylistId: Long?,
    onOpenPlaylist: (PlaylistEntity) -> Unit,
    onRefreshPlaylist: (PlaylistEntity) -> Unit,
    onCopyPlaylistM3u: (PlaylistEntity) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onNavigateImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var pendingRename by remember { mutableStateOf<PlaylistEntity?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.playlists_title),
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryText
            )
            Text(
                text = stringResource(R.string.playlists_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = SlateText
            )
        }

        if (playlists.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.PlaylistPlay,
                title = stringResource(R.string.empty_playlists_title),
                subtitle = stringResource(R.string.empty_playlists_subtitle),
                modifier = Modifier.weight(1f),
                action = {
                    Button(
                        onClick = onNavigateImport,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.nav_import))
                    }
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistCard(
                        playlist = playlist,
                        isRefreshing = refreshingPlaylistId == playlist.id,
                        onOpen = { onOpenPlaylist(playlist) },
                        onRefresh = { onRefreshPlaylist(playlist) },
                        onCopyM3u = { onCopyPlaylistM3u(playlist) },
                        onRename = {
                            renameDraft = playlist.name
                            pendingRename = playlist
                        },
                        onDelete = { pendingDelete = playlist }
                    )
                }
            }
        }
    }

    pendingDelete?.let { pl ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = ObsidianCard,
            title = { Text(stringResource(R.string.delete_playlist_title), color = IvoryText) },
            text = {
                Text(
                    text = stringResource(R.string.delete_playlist_message, pl.name, pl.channelCount),
                    color = SlateText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePlaylist(pl.id)
                        pendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = LiveRuby)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = SlateText)
                }
            }
        )
    }

    pendingRename?.let { pl ->
        AlertDialog(
            onDismissRequest = { pendingRename = null },
            containerColor = ObsidianCard,
            title = { Text(stringResource(R.string.rename_playlist_title), color = IvoryText) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        cursorColor = RoyalGold
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenamePlaylist(pl.id, renameDraft)
                        pendingRename = null
                    },
                    enabled = renameDraft.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_save), color = RoyalGoldBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRename = null }) {
                    Text(stringResource(R.string.action_cancel), color = SlateText)
                }
            }
        )
    }
}

@Composable
private fun PlaylistCard(
    playlist: PlaylistEntity,
    isRefreshing: Boolean,
    onOpen: () -> Unit,
    onRefresh: () -> Unit,
    onCopyM3u: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val (sourceIcon, sourceLabel) = when (playlist.sourceType) {
        "URL" -> Icons.Rounded.Link to stringResource(R.string.source_url)
        "FILE" -> Icons.Rounded.UploadFile to stringResource(R.string.source_file)
        else -> Icons.Rounded.ContentPaste to stringResource(R.string.source_paste)
    }
    val dateFormatted = remember(playlist.updatedAt) {
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.FRANCE).format(Date(playlist.updatedAt))
    }
    val countLabel = if (playlist.channelCount == 1) {
        stringResource(R.string.single_channel_count)
    } else {
        stringResource(R.string.channel_count_format, playlist.channelCount)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, SubtleBorder.copy(alpha = 0.8f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("playlist_card_${playlist.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RoyalGoldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(sourceIcon, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$sourceLabel • $countLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalGoldBright
                    )
                }
                IconButton(onClick = onRename, modifier = Modifier.testTag("rename_playlist_${playlist.id}")) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_rename), tint = SlateText, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_playlist_${playlist.id}")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = LiveRuby.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
                }
            }

            if (!playlist.sourceUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = playlist.sourceUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateFormatted,
                style = MaterialTheme.typography.labelSmall,
                color = SlateText.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_playlist_${playlist.id}")
                ) {
                    Text(stringResource(R.string.playlist_set_active), style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onCopyM3u,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldBright),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("copy_m3u_playlist_${playlist.id}")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_export_copy), style = MaterialTheme.typography.labelLarge)
                }

                if (playlist.sourceType == "URL") {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !isRefreshing,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianElevated)
                            .testTag("refresh_playlist_${playlist.id}")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = RoyalGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                                tint = IvoryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
