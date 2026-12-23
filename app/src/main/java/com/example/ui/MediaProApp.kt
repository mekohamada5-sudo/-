package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DownloadStatus
import com.example.ui.components.MediaAnalysisSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MediaProTheme

private data class NavItemSpec(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
fun MediaProApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val queueDownloads by viewModel.queueDownloads.collectAsStateWithLifecycle()
    val completedDownloads by viewModel.completedDownloads.collectAsStateWithLifecycle()
    val activeCount by viewModel.activeCount.collectAsStateWithLifecycle()
    val telemetryMap by viewModel.telemetry.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current

    val totalDownloadedBytes = remember(completedDownloads) {
        completedDownloads.filter { it.totalBytes > 0L }.sumOf { it.totalBytes }
    }
    val primaryActiveItem = remember(queueDownloads) {
        queueDownloads.firstOrNull { it.status == DownloadStatus.DOWNLOADING.id }
            ?: queueDownloads.firstOrNull { it.status == DownloadStatus.QUEUED.id }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Return to Home when pressing back from secondary tabs
    BackHandler(enabled = uiState.currentTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    val navItems = remember {
        listOf(
            NavItemSpec(AppTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
            NavItemSpec(AppTab.QUEUE, R.string.nav_queue, Icons.Rounded.Download, Icons.Outlined.Download),
            NavItemSpec(AppTab.LIBRARY, R.string.nav_library, Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary),
            NavItemSpec(AppTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
        )
    }

    MediaProTheme(themeMode = settings.themeMode) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                actionColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                navItems.forEach { item ->
                                    val selected = uiState.currentTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (settings.hapticFeedback) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            viewModel.selectTab(item.tab)
                                        },
                                        icon = {
                                            if (item.tab == AppTab.QUEUE && activeCount > 0) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                                            Text("$activeCount")
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = stringResource(item.labelRes),
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = stringResource(item.labelRes),
                                                )
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(item.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.testTag("nav_${item.tab.route}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                    ) {
                        if (useRail) {
                            NavigationRail(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.navigationBars),
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                navItems.forEach { item ->
                                    val selected = uiState.currentTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        icon = {
                                            if (item.tab == AppTab.QUEUE && activeCount > 0) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                                            Text("$activeCount")
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = stringResource(item.labelRes),
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = stringResource(item.labelRes),
                                                )
                                            }
                                        },
                                        label = { Text(stringResource(item.labelRes)) },
                                        modifier = Modifier.testTag("rail_${item.tab.route}"),
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (uiState.currentTab) {
                                AppTab.HOME -> HomeScreen(
                                    urlInput = uiState.urlInput,
                                    isAnalyzing = uiState.isAnalyzing,
                                    errorMessage = uiState.errorMessage,
                                    clipboardUrl = uiState.clipboardUrl,
                                    settings = settings,
                                    activeQueueCount = activeCount,
                                    recentDownloads = completedDownloads,
                                    completedCount = completedDownloads.size,
                                    totalDownloadedBytes = totalDownloadedBytes,
                                    activeItem = primaryActiveItem,
                                    activeTelemetry = primaryActiveItem?.let { telemetryMap[it.id] },
                                    onUrlChange = viewModel::updateUrlInput,
                                    onPasteClick = viewModel::pasteFromClipboard,
                                    onAnalyzeClick = { url ->
                                        if (settings.hapticFeedback) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        viewModel.analyzeUrl(url)
                                    },
                                    onDismissClipboard = viewModel::dismissClipboardBanner,
                                    onOpenSettingsTab = { viewModel.selectTab(AppTab.SETTINGS) },
                                    onOpenQueueTab = { viewModel.selectTab(AppTab.QUEUE) },
                                    onOpenLibraryTab = { viewModel.selectTab(AppTab.LIBRARY) },
                                    onOpenLibraryItem = { item ->
                                        viewModel.selectTab(AppTab.LIBRARY)
                                        viewModel.selectLibraryItem(item)
                                    },
                                )
                                AppTab.QUEUE -> QueueScreen(
                                    queueItems = queueDownloads,
                                    telemetryMap = telemetryMap,
                                    onPause = viewModel::pauseDownload,
                                    onResume = viewModel::resumeDownload,
                                    onCancel = viewModel::cancelDownload,
                                    onPauseAll = viewModel::pauseAll,
                                    onResumeAll = viewModel::resumeAll,
                                    onClearFailed = viewModel::clearFailed,
                                    onGoHome = { viewModel.selectTab(AppTab.HOME) },
                                )
                                AppTab.LIBRARY -> LibraryScreen(
                                    items = completedDownloads,
                                    searchQuery = uiState.librarySearch,
                                    kindFilter = uiState.libraryKindFilter,
                                    viewMode = uiState.libraryViewMode,
                                    selectedItem = uiState.selectedLibraryItem,
                                    onSearchChange = viewModel::updateLibrarySearch,
                                    onKindFilterChange = viewModel::updateLibraryKindFilter,
                                    onToggleViewMode = viewModel::toggleLibraryViewMode,
                                    onSelectItem = viewModel::selectLibraryItem,
                                    onOpenFile = viewModel::openDownloadedFile,
                                    onShareFile = viewModel::shareDownloadedFile,
                                    onCopySourceUrl = viewModel::copyToClipboard,
                                    onRedownload = viewModel::redownload,
                                    onDeleteItem = viewModel::deleteLibraryItem,
                                    onGoHome = { viewModel.selectTab(AppTab.HOME) },
                                )
                                AppTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    completedCount = completedDownloads.size,
                                    totalDownloadedBytes = totalDownloadedBytes,
                                    isTestingServer = uiState.isTestingServer,
                                    serverTestResult = uiState.serverTestResult,
                                    onUpdateSettings = viewModel::updateSettings,
                                    onTestServer = viewModel::testServerConnection,
                                    onClearCompletedHistory = viewModel::clearCompletedHistory,
                                    onResetDefaults = viewModel::resetSettings,
                                )
                            }
                        }
                    }
                }

                uiState.analyzedMedia?.let { media ->
                    MediaAnalysisSheet(
                        media = media,
                        onDismiss = viewModel::dismissAnalysisSheet,
                        onDownloadSelected = { selectedOptions ->
                            viewModel.enqueueDownloads(media, selectedOptions)
                        },
                        onOpenEngineSettings = {
                            viewModel.selectTab(AppTab.SETTINGS)
                        },
                        onOpenInBrowser = viewModel::openInBrowser,
                        onCopyUrl = viewModel::copyToClipboard,
                    )
                }
            }
        }
    }
}
