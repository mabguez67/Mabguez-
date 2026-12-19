package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.ImportMethod
import com.example.ui.IptvViewModel
import com.example.ui.UiEvent
import com.example.ui.components.BrandMarkIcon
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.ImportScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoiIptvTheme
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalGoldContainer
import com.example.ui.theme.SlateText

const val ROUTE_CHANNELS = "channels"
const val ROUTE_FAVORITES = "favorites"
const val ROUTE_IMPORT = "import"
const val ROUTE_PLAYLISTS = "playlists"
const val ROUTE_PLAYER = "player"

private data class NavTabItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTabItem(
        route = ROUTE_CHANNELS,
        labelRes = R.string.nav_channels,
        selectedIcon = Icons.Rounded.LiveTv,
        unselectedIcon = Icons.Outlined.LiveTv,
        testTag = "nav_channels"
    ),
    NavTabItem(
        route = ROUTE_FAVORITES,
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Rounded.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_favorites"
    ),
    NavTabItem(
        route = ROUTE_IMPORT,
        labelRes = R.string.nav_import,
        selectedIcon = Icons.Rounded.AddBox,
        unselectedIcon = Icons.Outlined.AddBox,
        testTag = "nav_import"
    ),
    NavTabItem(
        route = ROUTE_PLAYLISTS,
        labelRes = R.string.nav_playlists,
        selectedIcon = Icons.Rounded.PlaylistPlay,
        unselectedIcon = Icons.Outlined.PlaylistPlay,
        testTag = "nav_playlists"
    )
)

class MainActivity : ComponentActivity() {

    private val viewModel: IptvViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            RoiIptvTheme {
                RoiIptvApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun RoiIptvApp(viewModel: IptvViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val channelsUiState by viewModel.channelsUiState.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favorites by viewModel.filteredFavorites.collectAsStateWithLifecycle()
    val totalFavorites by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val favSearchQuery by viewModel.favSearchQuery.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val refreshingPlaylistId by viewModel.refreshingPlaylistId.collectAsStateWithLifecycle()
    val currentPlayerChannelId by viewModel.currentPlayerChannelId.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isPlayerVisible = currentDestination?.route == ROUTE_PLAYER

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.CopyToClipboard -> {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(event.label, event.text))
                    snackbarHostState.showSnackbar(event.toastMessage)
                }
                UiEvent.NavigateToChannels -> {
                    navigateToTab(ROUTE_CHANNELS)
                }
            }
        }
    }

    val openChannelInPlayer: (com.example.data.local.ChannelEntity) -> Unit = { ch ->
        viewModel.openChannel(ch)
        if (!isPlayerVisible) {
            navController.navigate(ROUTE_PLAYER)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavigationRail = maxWidth >= 600.dp && !isPlayerVisible

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = if (isPlayerVisible) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianCard,
                        contentColor = IvoryText,
                        actionColor = RoyalGoldBright,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            bottomBar = {
                if (!isPlayerVisible && !useNavigationRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        contentColor = IvoryText,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RoyalGoldBright,
                                    selectedTextColor = RoyalGoldBright,
                                    indicatorColor = RoyalGoldContainer,
                                    unselectedIconColor = SlateText,
                                    unselectedTextColor = SlateText
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        header = {
                            BrandMarkIcon(
                                modifier = Modifier
                                    .padding(top = 8.dp, bottom = 12.dp)
                                    .size(38.dp)
                            )
                        },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RoyalGoldBright,
                                    selectedTextColor = RoyalGoldBright,
                                    indicatorColor = RoyalGoldContainer,
                                    unselectedIconColor = SlateText,
                                    unselectedTextColor = SlateText
                                ),
                                modifier = Modifier.testTag("rail_${tab.testTag}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_CHANNELS,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_CHANNELS) {
                            ChannelsScreen(
                                uiState = channelsUiState,
                                onPlayChannel = openChannelInPlayer,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onCopyUrl = viewModel::copyChannelUrl,
                                onSelectPlaylist = viewModel::selectPlaylistFilter,
                                onSelectGroup = viewModel::selectGroupFilter,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onToggleSearch = viewModel::toggleSearchExpanded,
                                onToggleViewMode = viewModel::toggleViewMode,
                                onNavigateImportPaste = {
                                    viewModel.setImportMethod(ImportMethod.PASTE)
                                    navigateToTab(ROUTE_IMPORT)
                                },
                                onNavigateImportFile = {
                                    viewModel.setImportMethod(ImportMethod.FILE)
                                    navigateToTab(ROUTE_IMPORT)
                                }
                            )
                        }

                        composable(ROUTE_FAVORITES) {
                            FavoritesScreen(
                                favorites = favorites,
                                totalFavoritesCount = totalFavorites.size,
                                searchQuery = favSearchQuery,
                                onSearchQueryChange = viewModel::updateFavoritesSearch,
                                onPlayChannel = openChannelInPlayer,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onCopyUrl = viewModel::copyChannelUrl,
                                onCopyFavoritesM3u = viewModel::copyFavoritesAsM3u
                            )
                        }

                        composable(ROUTE_IMPORT) {
                            ImportScreen(
                                uiState = importState,
                                onSelectMethod = viewModel::setImportMethod,
                                onPlaylistNameChange = viewModel::updateImportPlaylistName,
                                onPasteTextChange = viewModel::updateImportPasteText,
                                onUrlTextChange = viewModel::updateImportUrlText,
                                onUserAgentChange = viewModel::updateImportUserAgent,
                                onReplaceExistingChange = viewModel::setImportReplaceExisting,
                                onFilePicked = viewModel::onFileSelected,
                                onClearFields = viewModel::clearImportFields,
                                onSubmitImport = viewModel::performImport,
                                onNotifyMessage = viewModel::notifyMessage
                            )
                        }

                        composable(ROUTE_PLAYLISTS) {
                            PlaylistsScreen(
                                playlists = playlists,
                                refreshingPlaylistId = refreshingPlaylistId,
                                onOpenPlaylist = { pl ->
                                    viewModel.selectPlaylistFilter(pl.id)
                                    navigateToTab(ROUTE_CHANNELS)
                                },
                                onRefreshPlaylist = viewModel::refreshPlaylist,
                                onCopyPlaylistM3u = viewModel::copyPlaylistAsM3u,
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onNavigateImport = { navigateToTab(ROUTE_IMPORT) }
                            )
                        }

                        composable(ROUTE_PLAYER) {
                            val activeChannel = allChannels.find { it.id == currentPlayerChannelId }
                                ?: channelsUiState.filteredChannels.firstOrNull()
                                ?: allChannels.firstOrNull()
                            val zapList = if (channelsUiState.filteredChannels.any { it.id == activeChannel?.id }) {
                                channelsUiState.filteredChannels
                            } else {
                                allChannels
                            }

                            if (activeChannel != null) {
                                PlayerScreen(
                                    channel = activeChannel,
                                    channelList = zapList,
                                    onSelectChannel = { nextCh -> viewModel.openChannel(nextCh) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onCopyUrl = viewModel::copyChannelUrl,
                                    onBack = {
                                        viewModel.closePlayer()
                                        navController.popBackStack()
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) {
                                    navController.popBackStack()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
