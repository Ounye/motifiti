package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.MotifitiConstants
import com.example.data.MotifitiTab
import com.example.ui.MotifitiUiState
import com.example.ui.MotifitiViewModel
import com.example.ui.components.MotifitiWebScreen
import com.example.ui.screens.ChecklistScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.SavedGarageScreen
import com.example.ui.theme.MotifitiTheme
import com.example.util.LinkActions

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MotifitiViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = uiState.darkThemeOverride ?: systemDark

            MotifitiTheme(darkTheme = useDarkTheme) {
                MotifitiApp(
                    uiState = uiState,
                    isDarkTheme = useDarkTheme,
                    viewModel = viewModel,
                )
            }
        }
    }
}

private data class NavDestination(
    val tab: MotifitiTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navDestinations = listOf(
    NavDestination(
        tab = MotifitiTab.EXPLORE,
        labelRes = R.string.nav_explore,
        selectedIcon = Icons.Rounded.DirectionsCar,
        unselectedIcon = Icons.Outlined.DirectionsCar,
        testTag = "nav_explore_tab",
    ),
    NavDestination(
        tab = MotifitiTab.SAVED,
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Rounded.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_saved_tab",
    ),
    NavDestination(
        tab = MotifitiTab.CHECKLIST,
        labelRes = R.string.nav_checklist,
        selectedIcon = Icons.Rounded.Checklist,
        unselectedIcon = Icons.Outlined.Checklist,
        testTag = "nav_checklist_tab",
    ),
    NavDestination(
        tab = MotifitiTab.MORE,
        labelRes = R.string.nav_more,
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        testTag = "nav_more_tab",
    ),
)

@Composable
private fun MotifitiApp(
    uiState: MotifitiUiState,
    isDarkTheme: Boolean,
    viewModel: MotifitiViewModel,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val linkCopiedMessage = stringResource(R.string.link_copied_toast)
    val noAppForLinkMessage = stringResource(R.string.no_app_for_link)

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeSnackbar()
    }

    // Back button pops WebView history inside Explore, or returns to Explore from other tabs
    BackHandler(enabled = uiState.activeTab != MotifitiTab.EXPLORE || uiState.canGoBack) {
        if (uiState.activeTab != MotifitiTab.EXPLORE) {
            viewModel.selectTab(MotifitiTab.EXPLORE)
        } else if (uiState.canGoBack) {
            viewModel.requestGoBack()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    MotifitiBottomBar(
                        activeTab = uiState.activeTab,
                        savedCount = uiState.savedListings.size,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    MotifitiNavigationRail(
                        activeTab = uiState.activeTab,
                        savedCount = uiState.savedListings.size,
                        onSelectTab = viewModel::selectTab,
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Keep the live WebView mounted so switching tabs preserves page & scroll position
                    Column(modifier = Modifier.fillMaxSize()) {
                        MotifitiBrowserBar(
                            currentUrl = uiState.currentUrl,
                            isSaved = uiState.isCurrentPageSaved,
                            isLoading = uiState.isPageLoading,
                            progress = uiState.pageProgress,
                            canGoBack = uiState.canGoBack,
                            canGoForward = uiState.canGoForward,
                            onBack = viewModel::requestGoBack,
                            onForward = viewModel::requestGoForward,
                            onReload = viewModel::requestReload,
                            onHome = viewModel::requestHome,
                            onToggleSave = viewModel::toggleSaveCurrentPage,
                            onCopyLink = {
                                LinkActions.copyToClipboard(context, "Motifiti", uiState.currentUrl)
                                viewModel.showMessage(linkCopiedMessage)
                            },
                            onShareLink = {
                                LinkActions.shareLink(context, uiState.currentTitle, uiState.currentUrl)
                            },
                            onOpenExternal = {
                                if (!LinkActions.openExternalUrl(context, uiState.currentUrl)) {
                                    viewModel.showMessage(noAppForLinkMessage)
                                }
                            },
                            onClearCache = viewModel::requestClearCache,
                        )

                        MotifitiWebScreen(
                            isVisible = uiState.activeTab == MotifitiTab.EXPLORE,
                            pendingLoadUrl = uiState.pendingLoadUrl,
                            reloadNonce = uiState.reloadNonce,
                            clearCacheNonce = uiState.clearCacheNonce,
                            goBackNonce = uiState.goBackNonce,
                            goForwardNonce = uiState.goForwardNonce,
                            hasError = uiState.hasError,
                            errorDescription = uiState.errorDescription,
                            onPageStarted = viewModel::onPageStarted,
                            onProgressChanged = viewModel::onProgressChanged,
                            onTitleChanged = viewModel::onPageTitleChanged,
                            onPageFinished = viewModel::onPageFinished,
                            onHistoryChanged = viewModel::updateHistoryState,
                            onPageError = viewModel::onPageError,
                            onPendingUrlConsumed = viewModel::consumePendingLoadUrl,
                            onExternalLaunchFailed = {
                                viewModel.showMessage(noAppForLinkMessage)
                            },
                            onRetry = viewModel::requestReload,
                            onOpenSaved = { viewModel.selectTab(MotifitiTab.SAVED) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Overlay native screens seamlessly over the kept-alive WebView
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.activeTab != MotifitiTab.EXPLORE,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = {},
                                ),
                        ) {
                            when (uiState.activeTab) {
                                MotifitiTab.SAVED -> SavedGarageScreen(
                                    listings = uiState.filteredSavedListings,
                                    totalCount = uiState.savedListings.size,
                                    searchQuery = uiState.savedSearchQuery,
                                    onSearchChange = viewModel::onSavedSearchChange,
                                    onOpenListing = { listing -> viewModel.openUrlInExplore(listing.url) },
                                    onShareListing = { listing ->
                                        LinkActions.shareLink(context, listing.title, listing.url)
                                    },
                                    onRemoveListing = viewModel::removeSavedListing,
                                    onClearAll = viewModel::clearAllSaved,
                                    onExploreClick = { viewModel.selectTab(MotifitiTab.EXPLORE) },
                                )

                                MotifitiTab.CHECKLIST -> ChecklistScreen(
                                    items = uiState.checklistItems,
                                    completedCount = uiState.checklistCompletedCount,
                                    onToggleItem = viewModel::toggleChecklistItem,
                                    onAddCustomItem = viewModel::addCustomChecklistItem,
                                    onRemoveItem = viewModel::removeChecklistItem,
                                    onReset = viewModel::resetChecklist,
                                )

                                MotifitiTab.MORE -> MoreHubScreen(
                                    recentPages = uiState.recentPages,
                                    isDarkTheme = isDarkTheme,
                                    onToggleDarkTheme = viewModel::setDarkTheme,
                                    onOpenHome = viewModel::requestHome,
                                    onReloadSite = viewModel::requestReload,
                                    onCopySiteLink = {
                                        LinkActions.copyToClipboard(
                                            context,
                                            "Motifiti",
                                            MotifitiConstants.HOME_URL,
                                        )
                                        viewModel.showMessage(linkCopiedMessage)
                                    },
                                    onShareSite = {
                                        LinkActions.shareLink(
                                            context,
                                            "Motifiti — Kenya Car Marketplace",
                                            MotifitiConstants.HOME_URL,
                                        )
                                    },
                                    onOpenExternalBrowser = {
                                        if (!LinkActions.openExternalUrl(context, MotifitiConstants.HOME_URL)) {
                                            viewModel.showMessage(noAppForLinkMessage)
                                        }
                                    },
                                    onClearCache = viewModel::requestClearCache,
                                    onOpenRecentPage = { page -> viewModel.openUrlInExplore(page.url) },
                                    onClearHistory = viewModel::clearHistory,
                                )

                                MotifitiTab.EXPLORE -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MotifitiBrowserBar(
    currentUrl: String,
    isSaved: Boolean,
    isLoading: Boolean,
    progress: Int,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onToggleSave: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit,
    onOpenExternal: () -> Unit,
    onClearCache: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = canGoBack,
                    modifier = Modifier.testTag("browser_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }

                // Compact live address pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onReload)
                        .testTag("browser_address_pill"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = LinkActions.formatDomainAndPath(currentUrl),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("browser_save_button"),
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(
                            if (isSaved) R.string.action_saved else R.string.action_save
                        ),
                        tint = if (isSaved) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("browser_more_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options),
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        if (canGoForward) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_forward)) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onForward()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_reload)) },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onReload()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_home)) },
                            leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onHome()
                            },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_share)) },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShareLink()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_copy_link)) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onCopyLink()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_open_browser)) },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenExternal()
                            },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_clear_cache)) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onClearCache()
                            },
                        )
                    }
                }
            }

            if (isLoading && progress < 100) {
                LinearProgressIndicator(
                    progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun MotifitiBottomBar(
    activeTab: MotifitiTab,
    savedCount: Int,
    onSelectTab: (MotifitiTab) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        navDestinations.forEach { dest ->
            val selected = activeTab == dest.tab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(dest.tab) },
                icon = {
                    NavTabIcon(
                        dest = dest,
                        selected = selected,
                        savedCount = savedCount,
                    )
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag(dest.testTag),
            )
        }
    }
}

@Composable
private fun MotifitiNavigationRail(
    activeTab: MotifitiTab,
    savedCount: Int,
    onSelectTab: (MotifitiTab) -> Unit,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.statusBarsPadding(),
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        navDestinations.forEach { dest ->
            val selected = activeTab == dest.tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(dest.tab) },
                icon = {
                    NavTabIcon(
                        dest = dest,
                        selected = selected,
                        savedCount = savedCount,
                    )
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag(dest.testTag),
            )
        }
    }
}

@Composable
private fun NavTabIcon(
    dest: NavDestination,
    selected: Boolean,
    savedCount: Int,
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest.tab == MotifitiTab.SAVED && savedCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (savedCount > 99) "99+" else savedCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
    }
}
