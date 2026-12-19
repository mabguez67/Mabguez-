package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.ui.ChannelsUiState
import com.example.ui.ViewMode
import com.example.ui.components.BrandMarkIcon
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelListRow
import com.example.ui.components.ContinueWatchingBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatPill
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.IvoryText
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
fun ChannelsScreen(
    uiState: ChannelsUiState,
    onPlayChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onCopyUrl: (ChannelEntity) -> Unit,
    onSelectPlaylist: (Long?) -> Unit,
    onSelectGroup: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onToggleViewMode: () -> Unit,
    onNavigateImportPaste: () -> Unit,
    onNavigateImportFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Royal Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandMarkIcon(modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = RoyalGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (uiState.playlists.isNotEmpty()) {
                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier.testTag("channels_search_toggle")
                ) {
                    Icon(
                        imageVector = if (uiState.filter.isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = if (uiState.filter.isSearchExpanded) RoyalGold else IvoryText
                    )
                }
                IconButton(
                    onClick = onToggleViewMode,
                    modifier = Modifier.testTag("channels_view_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (uiState.filter.viewMode == ViewMode.GRID) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = if (uiState.filter.viewMode == ViewMode.GRID) {
                            stringResource(R.string.view_mode_list)
                        } else {
                            stringResource(R.string.view_mode_grid)
                        },
                        tint = IvoryText
                    )
                }
            }
        }

        if (uiState.playlists.isEmpty()) {
            // Atmospheric Empty State Hero
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, SubtleBorderGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_royal_hero),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x660D0F14),
                                            Color(0xDD0D0F14),
                                            ObsidianCard
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(20.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = RoyalGoldContainer,
                                border = BorderStroke(1.dp, SubtleBorderGold)
                            ) {
                                Text(
                                    text = "M3U • M3U8 • HLS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.empty_channels_title),
                                style = MaterialTheme.typography.displaySmall,
                                color = IvoryText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.empty_channels_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateText
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onNavigateImportPaste,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalGold,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("empty_cta_paste")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.empty_channels_cta_paste),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onNavigateImportFile,
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldBright),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("empty_cta_file")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.UploadFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.empty_channels_cta_file),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick feature overview row (honest utility description)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FeatureTile(
                        title = stringResource(R.string.import_tab_paste),
                        subtitle = "Collez #EXTM3U ou URL",
                        icon = Icons.Rounded.ContentPaste,
                        modifier = Modifier.weight(1f)
                    )
                    FeatureTile(
                        title = stringResource(R.string.nav_playlists),
                        subtitle = "Gérez & copiez en M3U",
                        icon = Icons.Rounded.LiveTv,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            return@Column
        }

        // Expandable Search Bar
        AnimatedVisibility(visible = uiState.filter.isSearchExpanded) {
            OutlinedTextField(
                value = uiState.filter.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.search_channels_hint), color = SlateText) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalGold)
                },
                trailingIcon = {
                    if (uiState.filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear), tint = SlateText)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RoyalGold,
                    unfocusedBorderColor = SubtleBorder,
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    cursorColor = RoyalGold
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("channels_search_input")
            )
        }

        // Stats Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatPill(
                label = stringResource(R.string.stat_channels),
                value = uiState.allChannelsCount.toString(),
                icon = Icons.Rounded.LiveTv,
                modifier = Modifier.weight(1f)
            )
            StatPill(
                label = stringResource(R.string.stat_groups),
                value = uiState.groupsCount.toString(),
                icon = Icons.Rounded.Category,
                modifier = Modifier.weight(1f)
            )
            StatPill(
                label = stringResource(R.string.stat_favorites),
                value = uiState.favoritesCount.toString(),
                icon = Icons.Rounded.Favorite,
                modifier = Modifier.weight(1f)
            )
        }

        // Optional Playlist Selector Chips when > 1 playlist
        if (uiState.playlists.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.filter.selectedPlaylistId == null,
                        onClick = { onSelectPlaylist(null) },
                        label = { Text(stringResource(R.string.all_playlists)) },
                        colors = royalChipColors()
                    )
                }
                items(uiState.playlists, key = { "pl_${it.id}" }) { pl ->
                    FilterChip(
                        selected = uiState.filter.selectedPlaylistId == pl.id,
                        onClick = { onSelectPlaylist(pl.id) },
                        label = { Text(pl.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = royalChipColors()
                    )
                }
            }
        }

        // Group Filter Chips
        if (uiState.groups.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.filter.selectedGroup == null,
                        onClick = { onSelectGroup(null) },
                        label = { Text("${stringResource(R.string.all_groups)} (${uiState.allChannelsCount})") },
                        colors = royalChipColors()
                    )
                }
                items(uiState.groups, key = { "grp_${it.name}" }) { group ->
                    FilterChip(
                        selected = uiState.filter.selectedGroup == group.name,
                        onClick = { onSelectGroup(group.name) },
                        label = { Text("${group.name} (${group.count})", maxLines = 1) },
                        colors = royalChipColors()
                    )
                }
            }
        }

        // Channels Content
        if (uiState.filteredChannels.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.SearchOff,
                title = stringResource(R.string.no_search_results_title),
                subtitle = stringResource(R.string.no_search_results_subtitle),
                modifier = Modifier.weight(1f)
            )
        } else if (uiState.filter.viewMode == ViewMode.GRID) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (uiState.lastPlayedChannel != null && uiState.filter.searchQuery.isBlank() && uiState.filter.selectedGroup == null) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "continue_banner") {
                        ContinueWatchingBanner(
                            channel = uiState.lastPlayedChannel,
                            onPlay = { onPlayChannel(uiState.lastPlayedChannel) },
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                items(uiState.filteredChannels, key = { it.id }) { channel ->
                    ChannelGridCard(
                        channel = channel,
                        onPlay = { onPlayChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        onCopyUrl = { onCopyUrl(channel) }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (uiState.lastPlayedChannel != null && uiState.filter.searchQuery.isBlank() && uiState.filter.selectedGroup == null) {
                    item(key = "continue_banner") {
                        ContinueWatchingBanner(
                            channel = uiState.lastPlayedChannel,
                            onPlay = { onPlayChannel(uiState.lastPlayedChannel) },
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                items(uiState.filteredChannels, key = { it.id }) { channel ->
                    ChannelListRow(
                        channel = channel,
                        onPlay = { onPlayChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        onCopyUrl = { onCopyUrl(channel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, SubtleBorder.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RoyalGoldContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = IvoryText)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SlateText)
        }
    }
}

@Composable
private fun royalChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ObsidianCard,
    labelColor = SlateText,
    selectedContainerColor = RoyalGoldContainer,
    selectedLabelColor = RoyalGoldBright
)
