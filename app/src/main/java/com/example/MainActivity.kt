package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ClipboardMode
import com.example.data.FileOperationController
import com.example.data.FileOperationKind
import com.example.data.FileOperationService
import com.example.data.FileRepository
import com.example.data.FileTransferProgress
import com.example.data.MainTab
import com.example.ui.ActiveViewer
import com.example.ui.FilesDestination
import com.example.ui.MainViewModel
import com.example.ui.components.OpenWithDialog
import com.example.ui.screens.CompressZipDialog
import com.example.ui.screens.DeleteConfirmDialog
import com.example.ui.screens.ExtractZipDialog
import com.example.ui.screens.FilePropertiesDialog
import com.example.ui.screens.FilesTabContent
import com.example.ui.screens.FullAudioPlayerOverlay
import com.example.ui.screens.HomeTabContent
import com.example.ui.screens.MiniAudioPlayerBar
import com.example.ui.screens.PictureViewerScreen
import com.example.ui.screens.RenameFileDialog
import com.example.ui.screens.SelectionActionPopupBar
import com.example.ui.screens.SettingsTabContent
import com.example.ui.screens.StorageCleanerSheet
import com.example.ui.screens.TextEditorScreen
import com.example.ui.screens.ToolsTabContent
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.NovaFilesTheme

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    handleExpandOperationIntent(intent)
    enableEdgeToEdge()
    setContent {
      NovaFilesRootApp()
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleExpandOperationIntent(intent)
  }

  private fun handleExpandOperationIntent(intent: Intent?) {
    val op = intent?.getStringExtra(FileOperationService.EXTRA_EXPAND_OP)
    if (op != null) {
      FileOperationController.expandFromNotification(op)
      intent.removeExtra(FileOperationService.EXTRA_EXPAND_OP)
    }
  }
}

@Composable
fun NovaFilesRootApp(viewModel: MainViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
  val wifiState by viewModel.wifiServerState.collectAsStateWithLifecycle()
  val liveTransferProgress by viewModel.transferProgressState.collectAsStateWithLifecycle()
  val isTransferMinimized by viewModel.isTransferMinimizedState.collectAsStateWithLifecycle()
  val liveZipProgress by viewModel.zipProgressState.collectAsStateWithLifecycle()
  val isZipMinimized by viewModel.isZipMinimizedState.collectAsStateWithLifecycle()
  val hasActiveAudioTrack by remember(viewModel) {
    viewModel.audioState.map { it.currentTrack != null }.distinctUntilChanged()
  }.collectAsStateWithLifecycle(initialValue = false)
  val isAudioExpanded by remember(viewModel) {
    viewModel.audioState.map { it.isExpanded }.distinctUntilChanged()
  }.collectAsStateWithLifecycle(initialValue = false)

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val snackbarHostState = remember { SnackbarHostState() }
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val showTopNav = uiState.currentTab == MainTab.HOME || uiState.currentTab == MainTab.TOOLS

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.resumePendingApkInstallIfAllowed(context)
        viewModel.onStoragePermissionReturned()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  var createDialogMode by remember { mutableStateOf<CreateMode?>(null) }
  var askedNotificationPermission by remember { mutableStateOf(false) }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { _ -> }

  val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { _ ->
    viewModel.onStoragePermissionReturned()
  }

  val safTreeLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    val uri = result.data?.data
    if (uri != null) {
      viewModel.addMountedSafFolder(uri)
    }
  }

  LaunchedEffect(uiState.showLaunchStoragePermissionPrompt) {
    if (uiState.showLaunchStoragePermissionPrompt && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
      viewModel.dismissLaunchStoragePermissionPrompt()
      legacyStoragePermissionLauncher.launch(
        arrayOf(
          Manifest.permission.READ_EXTERNAL_STORAGE,
          Manifest.permission.WRITE_EXTERNAL_STORAGE,
        )
      )
    }
  }

  LaunchedEffect(hasActiveAudioTrack) {
    if (hasActiveAudioTrack &&
      !askedNotificationPermission &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        askedNotificationPermission = true
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  val ensureNotificationPermissionThenMinimize: (() -> Unit) -> Unit = { minimizeAction ->
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
    minimizeAction()
  }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.consumeMessage()
    }
  }

  BackHandler(enabled = drawerState.isOpen) {
    scope.launch { drawerState.close() }
  }

  BackHandler(
    enabled = !drawerState.isOpen &&
      uiState.activeViewer == null &&
      !isAudioExpanded &&
      uiState.currentTab != MainTab.HOME &&
      !(uiState.currentTab == MainTab.FILES && uiState.filesDestination !is FilesDestination.LocationsRoot)
  ) {
    viewModel.selectTab(MainTab.HOME)
  }

  NovaFilesTheme(
    themeMode = prefs.themeMode,
    customThemeColorArgb = prefs.customThemeColorArgb,
    customFolderColorArgb = prefs.customFolderColorArgb,
    customBackgroundColorArgb = prefs.customBackgroundColorArgb,
  ) {
    val palette = LocalAppPalette.current

    ModalNavigationDrawer(
      drawerState = drawerState,
      gesturesEnabled = showTopNav && uiState.activeViewer == null && !isAudioExpanded,
      drawerContent = {
        AppNavigationDrawerSheet(
          currentTab = uiState.currentTab,
          hasSdCard = uiState.hasSdCard,
          recycleBinEnabled = prefs.recycleBinEnabled,
          onSelectTab = { tab ->
            scope.launch { drawerState.close() }
            viewModel.selectTab(tab)
          },
          onOpenInternalStorage = {
            scope.launch { drawerState.close() }
            viewModel.openMainStorage()
          },
          onOpenSdCard = {
            scope.launch { drawerState.close() }
            viewModel.openSdCard()
          },
          onOpenDownloads = {
            scope.launch { drawerState.close() }
            viewModel.openDownloads()
          },
          onOpenLocker = {
            scope.launch { drawerState.close() }
            viewModel.openLocker()
          },
          onOpenRecycleBin = {
            scope.launch { drawerState.close() }
            viewModel.openRecycleBin()
          },
        )
      },
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  palette.bgTopGlow,
                  palette.bgMid,
                  palette.bgBottom,
                )
              )
            )
      ) {
        Scaffold(
          containerColor = Color.Transparent,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
              val selectedItems = remember(uiState.directoryFiles, uiState.selectedPaths) {
                uiState.directoryFiles.filter { uiState.selectedPaths.contains(it.path) }
              }
              if (uiState.currentTab == MainTab.FILES &&
                uiState.filesDestination is FilesDestination.DirectoryBrowser &&
                selectedItems.isNotEmpty()
              ) {
                SelectionActionPopupBar(
                  selectedItems = selectedItems,
                  onClearSelection = viewModel::clearSelection,
                  onSelectAll = viewModel::selectAllInCurrentDir,
                  onOpenWith = { file -> viewModel.openWithExternalApp(file, context) },
                  onRename = viewModel::requestRename,
                  onShare = { items -> viewModel.shareFiles(items, context) },
                  onProperties = { items -> viewModel.requestProperties(items) },
                  onCopy = { viewModel.setClipboard(selectedItems, ClipboardMode.COPY) },
                  onMove = { viewModel.setClipboard(selectedItems, ClipboardMode.MOVE) },
                  onCompressZip = { viewModel.requestCompressZip(selectedItems) },
                  onMoveToLocker = { viewModel.moveToLocker(selectedItems) },
                  onDelete = { viewModel.requestDelete(selectedItems) },
                )
              }
              liveTransferProgress?.takeIf { isTransferMinimized }?.let { transfer ->
                MinimizedOperationBar(
                  progress = transfer,
                  onExpand = viewModel::expandFileTransfer,
                )
              }
              liveZipProgress?.takeIf { isZipMinimized }?.let { zip ->
                MinimizedOperationBar(
                  progress = zip,
                  onExpand = viewModel::expandZipCompress,
                )
              }
              MiniAudioPlayerSlot(viewModel = viewModel)
            }
          },
        ) { innerPadding ->
          Column(
            modifier =
              Modifier.fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
          ) {
            if (showTopNav) {
              TopSectionNavBar(
                currentTab = uiState.currentTab,
                onOpenDrawer = { scope.launch { drawerState.open() } },
                onSelectTab = viewModel::selectTab,
              )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              when (uiState.currentTab) {
                MainTab.HOME -> {
                  HomeTabContent(
                    uiState = uiState,
                    recycleBinEnabled = prefs.recycleBinEnabled,
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = viewModel::pullRefreshCurrentView,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onSubmitSearch = viewModel::submitSearchToFilesTab,
                    onOpenSettingsTab = { viewModel.selectTab(MainTab.SETTINGS) },
                    onOpenInternalStorage = viewModel::openMainStorage,
                    onOpenSdCard = viewModel::openSdCard,
                    onOpenRecycleBin = viewModel::openRecycleBin,
                    onOpenCategory = viewModel::openLibraryCategory,
                    onOpenDownloads = viewModel::openDownloads,
                    onOpenApps = viewModel::openAppsManager,
                    onOpenSearchResult = { item, pool -> viewModel.openFileItem(item, pool, context) },
                  )
                }

                MainTab.FILES -> {
                  FilesTabContent(
                    uiState = uiState,
                    prefs = prefs,
                    onOpenMainStorage = viewModel::openMainStorage,
                    onOpenAppWorkspace = viewModel::openAppWorkspace,
                    onOpenSdCard = viewModel::openSdCard,
                    onOpenDownloads = viewModel::openDownloads,
                    onOpenApps = viewModel::openAppsManager,
                    onOpenLocker = viewModel::openLocker,
                    onOpenRecycleBin = viewModel::openRecycleBin,
                    onNavigateUp = viewModel::navigateUpInFiles,
                    onJumpToDirectory = { targetDir -> viewModel.openDirectory(targetDir) },
                    onOpenFileOrFolder = { item, pool -> viewModel.openFileItem(item, pool, context) },
                    onToggleSelect = viewModel::toggleFileSelection,
                    onSetGridView = viewModel::setGridView,
                    onToggleHiddenFiles = viewModel::toggleShowHiddenFiles,
                    onSelectSort = viewModel::setSortOption,
                    onCreateNewFolder = { createDialogMode = CreateMode.FOLDER },
                    onCreateNewTextFile = { createDialogMode = CreateMode.TEXT_FILE },
                    onRefresh = viewModel::pullRefreshCurrentView,
                    onRequestRename = viewModel::requestRename,
                    onRequestProperties = viewModel::requestProperties,
                    onCopyOrMove = viewModel::setClipboard,
                    onMoveToLocker = viewModel::moveToLocker,
                    onPasteHere = viewModel::pasteClipboardHere,
                    onClearClipboard = viewModel::clearClipboard,
                    onDeleteToRecycleBin = viewModel::moveSelectedToRecycleBin,
                    onOpenInTextEditor = viewModel::openTextFile,
                    onOpenWithExternal = { file -> viewModel.openWithExternalApp(file, context) },
                    onShareFile = { file -> viewModel.shareFile(file, context) },
                    onExtractZip = viewModel::extractArchive,
                    onCompressZip = viewModel::requestCompressZip,
                    onRestoreRecycleItem = viewModel::restoreRecycleItem,
                    onDeleteForeverRecycleItem = viewModel::deleteRecycleItemPermanently,
                    onEmptyRecycleBin = viewModel::emptyRecycleBin,
                    onToggleSystemApps = viewModel::toggleIncludeSystemApps,
                    onLaunchApp = viewModel::launchApp,
                    onOpenAppInfo = viewModel::openAppInfo,
                    onRequestAllFilesAccess = viewModel::openAllFilesAccessSettings,
                    onRequestSafFolderAccess = { targetDir ->
                      try {
                        safTreeLauncher.launch(viewModel.createSafTreeIntentFor(targetDir))
                      } catch (_: Exception) {
                        viewModel.postMessage("No system Files picker available on this device")
                      }
                    },
                    onGoHome = viewModel::goHome,
                  )
                }

                MainTab.TOOLS -> {
                  ToolsTabContent(
                    uiState = uiState,
                    wifiState = wifiState,
                    recycleBinEnabled = prefs.recycleBinEnabled,
                    onOpenApps = viewModel::openAppsManager,
                    onOpenRecycleBin = viewModel::openRecycleBin,
                    onOpenLocker = viewModel::openLocker,
                    onOpenCleaner = viewModel::openCleanerSheet,
                    onOpenCategory = viewModel::openLibraryCategory,
                    onCreateNewTextFile = { createDialogMode = CreateMode.TEXT_FILE },
                    onToggleWifiServer = viewModel::toggleWifiFileServer,
                    onCopyUrl = viewModel::postMessage,
                    onMountSafFolder = viewModel::addMountedSafFolder,
                    onOpenSafFolder = viewModel::openMountedSafFolder,
                  )
                }

                MainTab.SETTINGS -> {
                  SettingsTabContent(
                    prefs = prefs,
                    hasAllFilesAccess = uiState.hasAllFilesAccess,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onSelectCustomThemeColor = viewModel::setCustomThemeColor,
                    onSelectCustomFolderColor = viewModel::setCustomFolderColor,
                    onSelectCustomBackgroundColor = viewModel::setCustomBackgroundColor,
                    onSelectStartupDirectory = viewModel::setStartupDirectory,
                    onToggleBuiltInImageViewer = viewModel::toggleBuiltInImageViewer,
                    onToggleBuiltInAudioPlayer = viewModel::toggleBuiltInAudioPlayer,
                    onToggleRecycleBin = viewModel::toggleRecycleBinEnabled,
                    onToggleHiddenFiles = viewModel::toggleShowHiddenFiles,
                    onSetGridView = viewModel::setGridView,
                    onSelectGridColumns = viewModel::setGridColumns,
                    onSelectSort = viewModel::setSortOption,
                    onRequestAllFilesAccess = viewModel::openAllFilesAccessSettings,
                    onBack = viewModel::goHome,
                    onGoHome = viewModel::goHome,
                  )
                }
              }
            }
          }
        }

      when (val viewer = uiState.activeViewer) {
        is ActiveViewer.PictureViewer -> {
          PictureViewerScreen(
            images = viewer.images,
            initialIndex = viewer.initialIndex,
            onClose = viewModel::closeActiveViewer,
            onShare = { file -> viewModel.shareFile(file, context) },
            onDelete = viewModel::deleteImageFromViewer,
          )
        }
        is ActiveViewer.TextEditor -> {
          TextEditorScreen(
            file = viewer.file,
            initialContent = viewer.initialContent,
            onSave = viewModel::saveEditedText,
            onClose = viewModel::closeActiveViewer,
          )
        }
        null -> Unit
      }

      FullAudioPlayerSlot(viewModel = viewModel)

      if (uiState.showCleanSheet) {
        StorageCleanerSheet(
          report = uiState.cleanReport,
          isAnalyzing = uiState.isAnalyzingClean,
          recycleBinEnabled = prefs.recycleBinEnabled,
          onClean = viewModel::runCleaner,
          onDismiss = viewModel::closeCleanerSheet,
        )
      }

      createDialogMode?.let { mode ->
        CreateItemDialog(
          mode = mode,
          onConfirm = { name ->
            createDialogMode = null
            when (mode) {
              CreateMode.FOLDER -> viewModel.createFolder(name)
              CreateMode.TEXT_FILE -> viewModel.createAndOpenTextFile(name)
            }
          },
          onDismiss = { createDialogMode = null },
        )
      }

      uiState.pendingExtractZip?.let { preview ->
        ExtractZipDialog(
          preview = preview,
          isExtracting = uiState.isExtractingZip,
          hasAllFilesAccess = uiState.hasAllFilesAccess,
          onConfirm = { extractToWorkspace, createSubfolder ->
            viewModel.confirmExtractZip(
              zipFile = preview.zipFile,
              extractToWorkspace = extractToWorkspace,
              createSubfolder = createSubfolder,
            )
          },
          onRequestAllFilesAccess = viewModel::openAllFilesAccessSettings,
          onDismiss = viewModel::dismissZipExtractDialog,
        )
      }

      uiState.pendingCompressZip?.let { request ->
        CompressZipDialog(
          request = request,
          isCompressing = uiState.isCompressingZip,
          hasAllFilesAccess = uiState.hasAllFilesAccess,
          onConfirm = { archiveName, saveToWorkspace ->
            viewModel.confirmCompressZip(
              items = request.items,
              archiveName = archiveName,
              saveToWorkspace = saveToWorkspace,
            )
          },
          onRequestAllFilesAccess = viewModel::openAllFilesAccessSettings,
          onDismiss = viewModel::dismissCompressZipDialog,
        )
      }

      uiState.pendingRenameItem?.let { target ->
        RenameFileDialog(
          currentName = target.name,
          onConfirm = { newName -> viewModel.renameFile(target, newName) },
          onDismiss = viewModel::dismissRename,
        )
      }

      if (uiState.pendingPropertiesItems.isNotEmpty()) {
        FilePropertiesDialog(
          items = uiState.pendingPropertiesItems,
          onDismiss = viewModel::dismissProperties,
        )
      }

      if (uiState.pendingDeleteItems.isNotEmpty()) {
        DeleteConfirmDialog(
          items = uiState.pendingDeleteItems,
          recycleBinEnabled = prefs.recycleBinEnabled,
          onConfirm = { permanent ->
            viewModel.confirmDelete(uiState.pendingDeleteItems, permanent)
          },
          onDismiss = viewModel::dismissDeleteDialog,
        )
      }

      uiState.pendingApkPermissionFile?.let { apkFile ->
        AlertDialog(
          onDismissRequest = viewModel::dismissApkPermissionDialog,
          title = { Text("Allow App Installation") },
          text = {
            Text(
              "To install \"${apkFile.name}\", allow Nest File Explorer to install apps from this source in Settings."
            )
          },
          confirmButton = {
            Button(onClick = { viewModel.openInstallUnknownAppsSettings(context) }) {
              Text("Open Settings")
            }
          },
          dismissButton = {
            TextButton(onClick = viewModel::dismissApkPermissionDialog) {
              Text("Cancel")
            }
          },
        )
      }

      uiState.pendingOpenWithRequest?.let { openWithReq ->
        OpenWithDialog(
          request = openWithReq,
          typeLabel = viewModel.openWithTypeLabel(openWithReq.defaultKey),
          onOpen = { candidate, always ->
            viewModel.confirmOpenWith(candidate, always, context)
          },
          onClearDefault = viewModel::clearOpenWithDefault,
          onDismiss = viewModel::dismissOpenWithDialog,
        )
      }

      liveTransferProgress?.takeIf { !isTransferMinimized }?.let { progress ->
        FileTransferProgressDialog(
          progress = progress,
          onMinimize = {
            ensureNotificationPermissionThenMinimize { viewModel.minimizeFileTransfer() }
          },
          onCancel = viewModel::cancelFileTransfer,
          dialogTag = "transfer_progress_dialog",
          speedTag = "transfer_speed_text",
          minimizeTag = "minimize_transfer_button",
          cancelTag = "cancel_transfer_button",
        )
      }

      liveZipProgress?.takeIf { !isZipMinimized }?.let { progress ->
        FileTransferProgressDialog(
          progress = progress,
          onMinimize = {
            ensureNotificationPermissionThenMinimize { viewModel.minimizeZipCompress() }
          },
          onCancel = viewModel::cancelZipCompress,
          dialogTag = "zip_progress_dialog",
          speedTag = "zip_speed_text",
          minimizeTag = "minimize_zip_button",
          cancelTag = "cancel_zip_button",
        )
      }

      if (uiState.showLaunchStoragePermissionPrompt && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        AlertDialog(
          onDismissRequest = viewModel::dismissLaunchStoragePermissionPrompt,
          title = { Text("Allow File Access") },
          text = {
            Text(
              "Nest File Explorer needs permission to access and manage folders and files on your device."
            )
          },
          confirmButton = {
            Button(
              onClick = {
                viewModel.dismissLaunchStoragePermissionPrompt()
                viewModel.openAllFilesAccessSettings()
              }
            ) {
              Text("Allow")
            }
          },
          dismissButton = {
            TextButton(onClick = viewModel::dismissLaunchStoragePermissionPrompt) {
              Text("Not Now")
            }
          },
        )
      }
    }
    }
  }
}

@Composable
private fun FileTransferProgressDialog(
  progress: FileTransferProgress,
  onMinimize: () -> Unit,
  onCancel: () -> Unit,
  dialogTag: String = "transfer_progress_dialog",
  speedTag: String = "transfer_speed_text",
  minimizeTag: String = "minimize_transfer_button",
  cancelTag: String = "cancel_transfer_button",
) {
  val palette = LocalAppPalette.current
  val percent = (progress.fraction * 100f).toInt().coerceIn(0, 100)
  val titleText = when (progress.kind) {
    FileOperationKind.ZIP -> "Creating ZIP..."
    FileOperationKind.MOVE -> "Moving files..."
    FileOperationKind.COPY -> "Copying files..."
  }
  val speedLabel = when (progress.kind) {
    FileOperationKind.ZIP -> "Zip speed"
    else -> "Transfer speed"
  }
  AlertDialog(
    onDismissRequest = onMinimize,
    title = {
      Column {
        Text(
          text = titleText,
          color = palette.textPrimary,
          fontWeight = FontWeight.SemiBold,
        )
        if (progress.kind == FileOperationKind.ZIP && progress.label.isNotBlank()) {
          Text(
            text = progress.label,
            color = palette.textSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().testTag(dialogTag),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (progress.currentFileName.isNotBlank()) {
          Text(
            text = progress.currentFileName,
            color = palette.textPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        LinearProgressIndicator(
          progress = { progress.fraction },
          color = palette.accentCyan,
          trackColor = palette.progressTrack,
          modifier = Modifier.fillMaxWidth().height(7.dp),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (progress.totalBytes > 0L) {
              "${FileRepository.formatBytes(progress.copiedBytes)} / ${FileRepository.formatBytes(progress.totalBytes)}"
            } else {
              "${progress.completedFiles} / ${progress.totalFiles} file(s)"
            },
            color = palette.textSecondary,
            fontSize = 12.sp,
          )
          Text(
            text = "$percent% (${progress.completedFiles}/${progress.totalFiles})",
            color = palette.accentCyan,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = speedLabel,
            color = palette.textSecondary,
            fontSize = 12.sp,
          )
          Text(
            text = FileRepository.formatSpeed(progress.speedBytesPerSec),
            color = palette.accentCyan,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag(speedTag),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onMinimize,
        modifier = Modifier.testTag(minimizeTag),
      ) {
        Text("Minimize")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onCancel,
        modifier = Modifier.testTag(cancelTag),
      ) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun MinimizedOperationBar(
  progress: FileTransferProgress,
  onExpand: () -> Unit,
) {
  val palette = LocalAppPalette.current
  val percent = (progress.fraction * 100f).toInt().coerceIn(0, 100)
  val label = when (progress.kind) {
    FileOperationKind.ZIP -> if (progress.label.isNotBlank()) "Zipping ${progress.label}" else "Creating ZIP"
    FileOperationKind.MOVE -> "Moving files"
    FileOperationKind.COPY -> "Copying files"
  }
  val subtitle = if (progress.totalBytes > 0L) {
    "${FileRepository.formatBytes(progress.copiedBytes)} / ${FileRepository.formatBytes(progress.totalBytes)} • ${FileRepository.formatSpeed(progress.speedBytesPerSec)}"
  } else {
    "${progress.completedFiles}/${progress.totalFiles} • ${FileRepository.formatSpeed(progress.speedBytesPerSec)}"
  }
  Surface(
    color = palette.cardSurface,
    border = BorderStroke(1.dp, palette.cardBorder),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 4.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onExpand)
      .testTag(if (progress.kind == FileOperationKind.ZIP) "minimized_zip_bar" else "minimized_transfer_bar"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = label,
          color = palette.textPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "$percent%",
          color = palette.accentCyan,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold,
        )
      }
      LinearProgressIndicator(
        progress = { progress.fraction },
        color = palette.accentCyan,
        trackColor = palette.progressTrack,
        modifier = Modifier.fillMaxWidth().height(4.dp),
      )
      Text(
        text = "$subtitle • Tap to expand",
        color = palette.textSecondary,
        fontSize = 11.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun MiniAudioPlayerSlot(viewModel: MainViewModel) {
  val audioState by viewModel.audioState.collectAsStateWithLifecycle()
  if (audioState.currentTrack != null && !audioState.isExpanded) {
    MiniAudioPlayerBar(
      state = audioState,
      onExpand = { viewModel.audioPlayer.setExpanded(true) },
      onTogglePlayPause = { viewModel.audioPlayer.togglePlayPause() },
      onNext = { viewModel.audioPlayer.playNext() },
      onClose = { viewModel.audioPlayer.stopAndDismiss() },
    )
  }
}

@Composable
private fun FullAudioPlayerSlot(viewModel: MainViewModel) {
  val audioState by viewModel.audioState.collectAsStateWithLifecycle()
  if (audioState.currentTrack != null && audioState.isExpanded) {
    FullAudioPlayerOverlay(
      state = audioState,
      onCollapse = { viewModel.audioPlayer.setExpanded(false) },
      onTogglePlayPause = { viewModel.audioPlayer.togglePlayPause() },
      onSeekTo = { pos -> viewModel.audioPlayer.seekTo(pos) },
      onNext = { viewModel.audioPlayer.playNext() },
      onPrevious = { viewModel.audioPlayer.playPrevious() },
      onToggleShuffle = { viewModel.audioPlayer.toggleShuffle() },
      onCycleRepeat = { viewModel.audioPlayer.cycleRepeatMode() },
      onCycleSpeed = { viewModel.audioPlayer.cyclePlaybackSpeed() },
      onSelectTrack = { track ->
        viewModel.audioPlayer.playTrack(track, audioState.playlist, expandPlayer = true)
      },
    )
  }
}

@Composable
private fun TopSectionNavBar(
  currentTab: MainTab,
  onOpenDrawer: () -> Unit,
  onSelectTab: (MainTab) -> Unit,
) {
  val palette = LocalAppPalette.current
  val topTabs = listOf(MainTab.TOOLS, MainTab.HOME)
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .statusBarsPadding()
        .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onOpenDrawer,
      modifier = Modifier.testTag("open_drawer_button"),
    ) {
      Icon(
        imageVector = Icons.Default.Menu,
        contentDescription = "Navigation menu",
        tint = palette.textPrimary,
      )
    }

    Spacer(Modifier.weight(1f))

    Surface(
      shape = RoundedCornerShape(14.dp),
      color = palette.cardSurface,
      border = BorderStroke(1.dp, palette.cardBorder),
    ) {
      Row(
        modifier = Modifier.padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        topTabs.forEach { tab ->
          val selected = currentTab == tab
          val icon = when (tab) {
            MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
            MainTab.TOOLS -> if (selected) Icons.Filled.Build else Icons.Outlined.Build
            else -> Icons.Outlined.Home
          }
          Row(
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) palette.accentCyan.copy(alpha = 0.16f) else Color.Transparent)
                .clickable { onSelectTab(tab) }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("top_tab_${tab.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = tab.title,
              tint = if (selected) palette.accentCyan else palette.textSecondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = tab.title,
              color = if (selected) palette.accentCyan else palette.textSecondary,
              fontSize = 12.5.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AppNavigationDrawerSheet(
  currentTab: MainTab,
  hasSdCard: Boolean,
  recycleBinEnabled: Boolean,
  onSelectTab: (MainTab) -> Unit,
  onOpenInternalStorage: () -> Unit,
  onOpenSdCard: () -> Unit,
  onOpenDownloads: () -> Unit,
  onOpenLocker: () -> Unit,
  onOpenRecycleBin: () -> Unit,
) {
  val palette = LocalAppPalette.current
  ModalDrawerSheet(
    drawerContainerColor = palette.cardSurface,
    drawerContentColor = palette.textPrimary,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp)) {
      Text(
        text = "Nest File Explorer",
        color = palette.textPrimary,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Quick Navigation",
        color = palette.textSecondary,
        fontSize = 12.sp,
      )
    }
    HorizontalDivider(color = palette.divider)
    Spacer(Modifier.height(8.dp))

    val itemColors = NavigationDrawerItemDefaults.colors(
      selectedContainerColor = palette.accentCyan.copy(alpha = 0.16f),
      selectedIconColor = palette.accentCyan,
      selectedTextColor = palette.accentCyan,
      unselectedContainerColor = Color.Transparent,
      unselectedIconColor = palette.textSecondary,
      unselectedTextColor = palette.textPrimary,
    )

    listOf(MainTab.HOME, MainTab.TOOLS).forEach { tab ->
      val selected = currentTab == tab
      val icon = when (tab) {
        MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        MainTab.TOOLS -> if (selected) Icons.Filled.Build else Icons.Outlined.Build
        else -> Icons.Outlined.Home
      }
      NavigationDrawerItem(
        label = { Text(tab.title, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium) },
        icon = { Icon(icon, contentDescription = tab.title) },
        selected = selected,
        onClick = { onSelectTab(tab) },
        colors = itemColors,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
      )
    }

    Spacer(Modifier.height(10.dp))
    HorizontalDivider(color = palette.divider)
    Spacer(Modifier.height(10.dp))

    Text(
      text = "Storage & Shortcuts",
      color = palette.textSecondary,
      fontSize = 12.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
    )

    NavigationDrawerItem(
      label = { Text("Internal Storage") },
      icon = { Icon(Icons.Default.Smartphone, contentDescription = null) },
      selected = false,
      onClick = onOpenInternalStorage,
      colors = itemColors,
      modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    )
    if (hasSdCard) {
      NavigationDrawerItem(
        label = { Text("SD Card") },
        icon = { Icon(Icons.Default.SdCard, contentDescription = null) },
        selected = false,
        onClick = onOpenSdCard,
        colors = itemColors,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
      )
    }
    NavigationDrawerItem(
      label = { Text("Downloads") },
      icon = { Icon(Icons.Default.Download, contentDescription = null) },
      selected = false,
      onClick = onOpenDownloads,
      colors = itemColors,
      modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    )
    NavigationDrawerItem(
      label = { Text("Private Locker") },
      icon = { Icon(Icons.Default.Lock, contentDescription = null) },
      selected = false,
      onClick = onOpenLocker,
      colors = itemColors,
      modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    )
    if (recycleBinEnabled) {
      NavigationDrawerItem(
        label = { Text("Recycle Bin") },
        icon = { Icon(Icons.Default.Delete, contentDescription = null) },
        selected = false,
        onClick = onOpenRecycleBin,
        colors = itemColors,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
      )
    }
  }
}

private enum class CreateMode {
  FOLDER,
  TEXT_FILE,
}

@Composable
private fun CreateItemDialog(
  mode: CreateMode,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(if (mode == CreateMode.TEXT_FILE) "note.txt" else "") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
          imageVector = if (mode == CreateMode.FOLDER) Icons.Outlined.CreateNewFolder else Icons.Outlined.Description,
          contentDescription = null,
        )
        Spacer(Modifier.width(4.dp))
        Text(if (mode == CreateMode.FOLDER) "Create Folder" else "New Text File")
      }
    },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        singleLine = true,
        label = { Text(if (mode == CreateMode.FOLDER) "Folder name" else "File name (e.g. note.txt)") },
      )
    },
    confirmButton = {
      Button(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
