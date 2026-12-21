package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.ClipboardMode
import com.example.data.FileCategory
import com.example.data.FileClipboard
import com.example.data.FileItem
import com.example.data.FileRepository
import com.example.data.InstalledAppInfo
import com.example.data.LibraryCategory
import com.example.data.RecycleBinItem
import com.example.data.SortOption
import com.example.data.UserPreferences
import com.example.data.ZipCompressRequest
import com.example.data.ZipPreviewInfo
import com.example.ui.FilesDestination
import com.example.ui.MainUiState
import com.example.ui.StorageRootKind
import com.example.ui.theme.LocalAppPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FilesTabContent(
  uiState: MainUiState,
  prefs: UserPreferences,
  onOpenMainStorage: () -> Unit,
  onOpenAppWorkspace: () -> Unit,
  onOpenSdCard: () -> Unit,
  onOpenDownloads: () -> Unit,
  onOpenApps: () -> Unit,
  onOpenLocker: () -> Unit,
  onOpenRecycleBin: () -> Unit,
  onNavigateUp: () -> Boolean,
  onJumpToDirectory: (File) -> Unit,
  onOpenFileOrFolder: (FileItem, List<FileItem>) -> Unit,
  onToggleSelect: (String) -> Unit,
  onSetGridView: (Boolean) -> Unit,
  onToggleHiddenFiles: () -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onCreateNewFolder: () -> Unit,
  onCreateNewTextFile: () -> Unit,
  onRefresh: () -> Unit,
  onRequestRename: (FileItem) -> Unit,
  onRequestProperties: (FileItem) -> Unit,
  onCopyOrMove: (List<FileItem>, ClipboardMode) -> Unit,
  onMoveToLocker: (List<FileItem>) -> Unit,
  onPasteHere: () -> Unit,
  onClearClipboard: () -> Unit,
  onDeleteToRecycleBin: (List<FileItem>) -> Unit,
  onOpenInTextEditor: (File) -> Unit,
  onOpenWithExternal: (File) -> Unit,
  onShareFile: (File) -> Unit,
  onExtractZip: (FileItem) -> Unit,
  onCompressZip: (List<FileItem>) -> Unit,
  onRestoreRecycleItem: (RecycleBinItem) -> Unit,
  onDeleteForeverRecycleItem: (RecycleBinItem) -> Unit,
  onEmptyRecycleBin: () -> Unit,
  onToggleSystemApps: () -> Unit,
  onLaunchApp: (String) -> Unit,
  onOpenAppInfo: (String) -> Unit,
  onRequestAllFilesAccess: () -> Unit,
  onRequestSafFolderAccess: (File) -> Unit = {},
  onGoHome: () -> Unit,
) {
  BackHandler(enabled = uiState.filesDestination !is FilesDestination.LocationsRoot) {
    onNavigateUp()
  }

  Column(modifier = Modifier.fillMaxSize()) {
    when (val dest = uiState.filesDestination) {
      is FilesDestination.LocationsRoot -> {
        FilesLocationsRoot(
          hasSdCard = uiState.hasSdCard,
          recycleBinEnabled = prefs.recycleBinEnabled,
          recycleBinCount = uiState.storageStats.recycleBinCount,
          onOpenMainStorage = onOpenMainStorage,
          onOpenSdCard = onOpenSdCard,
          onOpenDownloads = onOpenDownloads,
          onOpenApps = onOpenApps,
          onOpenLocker = onOpenLocker,
          onOpenRecycleBin = onOpenRecycleBin,
          onOpenWorkspace = onOpenAppWorkspace,
        )
      }

      is FilesDestination.DirectoryBrowser -> {
        DirectoryBrowserView(
          title = dest.rootTitle,
          directory = dest.directory,
          rootDirectory = dest.rootDirectory,
          rootKind = dest.rootKind,
          files = uiState.directoryFiles,
          isLoading = uiState.isLoadingDirectory,
          isRefreshing = uiState.isRefreshing,
          hasAllFilesAccess = uiState.hasAllFilesAccess,
          isRestrictedDirectory = uiState.isRestrictedDirectory,
          isAndroidDataOrObbRoot = uiState.isAndroidDataOrObbRoot,
          hasSafGrantForCurrentDir = uiState.hasSafGrantForCurrentDir,
          installedApps = uiState.installedApps,
          selectedPaths = uiState.selectedPaths,
          clipboard = uiState.clipboard,
          prefs = prefs,
          onNavigateUp = { onNavigateUp() },
          onGoHome = onGoHome,
          onJumpToDirectory = onJumpToDirectory,
          onOpenAppWorkspace = onOpenAppWorkspace,
          onRequestAllFilesAccess = onRequestAllFilesAccess,
          onRequestSafFolderAccess = onRequestSafFolderAccess,
          onOpenItem = { item -> onOpenFileOrFolder(item, uiState.directoryFiles) },
          onToggleSelect = onToggleSelect,
          onSetGridView = onSetGridView,
          onToggleHiddenFiles = onToggleHiddenFiles,
          onSelectSort = onSelectSort,
          onCreateNewFolder = onCreateNewFolder,
          onCreateNewTextFile = onCreateNewTextFile,
          onRefresh = onRefresh,
          onRequestRename = onRequestRename,
          onRequestProperties = onRequestProperties,
          onCopyOrMove = onCopyOrMove,
          onMoveToLocker = onMoveToLocker,
          onPasteHere = onPasteHere,
          onClearClipboard = onClearClipboard,
          onDeleteToRecycleBin = onDeleteToRecycleBin,
          onOpenInTextEditor = onOpenInTextEditor,
          onOpenWithExternal = onOpenWithExternal,
          onShareFile = onShareFile,
          onExtractZip = onExtractZip,
          onCompressZip = onCompressZip,
        )
      }

      is FilesDestination.CategoryBrowser -> {
        CategoryBrowserView(
          category = dest.category,
          files = uiState.categoryFiles,
          isLoading = uiState.isLoadingCategory,
          isRefreshing = uiState.isRefreshing,
          prefs = prefs,
          onBack = { onNavigateUp() },
          onGoHome = onGoHome,
          onSetGridView = onSetGridView,
          onToggleHiddenFiles = onToggleHiddenFiles,
          onSelectSort = onSelectSort,
          onRefresh = onRefresh,
          onOpenFile = { item -> onOpenFileOrFolder(item, uiState.categoryFiles) },
          onOpenInTextEditor = onOpenInTextEditor,
          onOpenWithExternal = onOpenWithExternal,
          onShareFile = onShareFile,
          onMoveToLocker = onMoveToLocker,
          onDeleteToRecycleBin = onDeleteToRecycleBin,
          onExtractZip = onExtractZip,
          onCompressZip = onCompressZip,
          onRequestRename = onRequestRename,
          onRequestProperties = onRequestProperties,
        )
      }

      is FilesDestination.AppsManager -> {
        AppsManagerView(
          apps = uiState.installedApps,
          isLoading = uiState.isLoadingApps,
          isRefreshing = uiState.isRefreshing,
          includeSystemApps = uiState.includeSystemApps,
          onToggleSystemApps = onToggleSystemApps,
          onRefresh = onRefresh,
          onBack = { onNavigateUp() },
          onGoHome = onGoHome,
          onLaunchApp = onLaunchApp,
          onAppInfo = onOpenAppInfo,
        )
      }

      is FilesDestination.RecycleBin -> {
        RecycleBinView(
          items = uiState.recycleBinItems,
          isRefreshing = uiState.isRefreshing,
          onRefresh = onRefresh,
          onBack = { onNavigateUp() },
          onGoHome = onGoHome,
          onRestore = onRestoreRecycleItem,
          onDeleteForever = onDeleteForeverRecycleItem,
          onEmptyAll = onEmptyRecycleBin,
        )
      }

      is FilesDestination.SearchResults -> {
        SearchResultsView(
          query = dest.query,
          results = uiState.searchResults,
          isRefreshing = uiState.isRefreshing,
          prefs = prefs,
          onBack = { onNavigateUp() },
          onGoHome = onGoHome,
          onSetGridView = onSetGridView,
          onToggleHiddenFiles = onToggleHiddenFiles,
          onSelectSort = onSelectSort,
          onRefresh = onRefresh,
          onOpenItem = { item -> onOpenFileOrFolder(item, uiState.searchResults) },
          onOpenInTextEditor = onOpenInTextEditor,
          onOpenWithExternal = onOpenWithExternal,
          onShareFile = onShareFile,
          onExtractZip = onExtractZip,
          onCompressZip = onCompressZip,
          onRequestProperties = onRequestProperties,
        )
      }
    }
  }
}

private data class LocationEntry(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val onClick: () -> Unit,
  val tag: String,
)

@Composable
private fun FilesLocationsRoot(
  hasSdCard: Boolean,
  recycleBinEnabled: Boolean,
  recycleBinCount: Int,
  onOpenMainStorage: () -> Unit,
  onOpenSdCard: () -> Unit,
  onOpenDownloads: () -> Unit,
  onOpenApps: () -> Unit,
  onOpenLocker: () -> Unit,
  onOpenRecycleBin: () -> Unit,
  onOpenWorkspace: () -> Unit,
) {
  val palette = LocalAppPalette.current
  val entries = buildList {
    add(LocationEntry("Internal Storage", "Browse device folders and files", Icons.Default.Smartphone, onOpenMainStorage, "loc_internal"))
    add(
      LocationEntry(
        "SD Card",
        if (hasSdCard) "Removable SD card storage" else "Tap to check removable storage",
        Icons.Default.SdCard,
        onOpenSdCard,
        "loc_sd",
      )
    )
    add(LocationEntry("Downloads", "Downloaded files and installers", Icons.Default.Download, onOpenDownloads, "loc_downloads"))
    add(LocationEntry("Workspace", "Starter music, images, and text notes", Icons.Outlined.FolderOpen, onOpenWorkspace, "loc_workspace"))
    add(LocationEntry("App Manager", "Inspect and launch installed apps", Icons.Default.Android, onOpenApps, "loc_apps"))
    add(LocationEntry("Private Locker", "Hidden & protected files", Icons.Default.Lock, onOpenLocker, "loc_locker"))
    if (recycleBinEnabled) {
      add(LocationEntry("Recycle Bin", "$recycleBinCount deleted item(s)", Icons.Default.Delete, onOpenRecycleBin, "loc_trash"))
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Text(
        text = "Files",
        color = palette.textPrimary,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 6.dp),
      )
    }
    items(entries) { entry ->
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = entry.onClick)
            .testTag(entry.tag),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.iconBoxBg,
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(entry.icon, contentDescription = entry.title, tint = palette.accentCyan)
            }
          }
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(entry.title, color = palette.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
            Text(entry.subtitle, color = palette.textSecondary, fontSize = 12.5.sp)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectoryBrowserView(
  title: String,
  directory: File,
  rootDirectory: File,
  rootKind: StorageRootKind,
  files: List<FileItem>,
  isLoading: Boolean,
  isRefreshing: Boolean,
  hasAllFilesAccess: Boolean,
  isRestrictedDirectory: Boolean,
  isAndroidDataOrObbRoot: Boolean,
  hasSafGrantForCurrentDir: Boolean,
  installedApps: List<InstalledAppInfo>,
  selectedPaths: Set<String>,
  clipboard: FileClipboard?,
  prefs: UserPreferences,
  onNavigateUp: () -> Unit,
  onGoHome: () -> Unit,
  onJumpToDirectory: (File) -> Unit,
  onOpenAppWorkspace: () -> Unit,
  onRequestAllFilesAccess: () -> Unit,
  onRequestSafFolderAccess: (File) -> Unit,
  onOpenItem: (FileItem) -> Unit,
  onToggleSelect: (String) -> Unit,
  onSetGridView: (Boolean) -> Unit,
  onToggleHiddenFiles: () -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onCreateNewFolder: () -> Unit,
  onCreateNewTextFile: () -> Unit,
  onRefresh: () -> Unit,
  onRequestRename: (FileItem) -> Unit,
  onRequestProperties: (FileItem) -> Unit,
  onCopyOrMove: (List<FileItem>, ClipboardMode) -> Unit,
  onMoveToLocker: (List<FileItem>) -> Unit,
  onPasteHere: () -> Unit,
  onClearClipboard: () -> Unit,
  onDeleteToRecycleBin: (List<FileItem>) -> Unit,
  onOpenInTextEditor: (File) -> Unit,
  onOpenWithExternal: (File) -> Unit,
  onShareFile: (File) -> Unit,
  onExtractZip: (FileItem) -> Unit,
  onCompressZip: (List<FileItem>) -> Unit,
) {
  val palette = LocalAppPalette.current
  var addMenuExpanded by remember { mutableStateOf(false) }
  var showInlineSearch by remember(directory.absolutePath) { mutableStateOf(false) }
  var inlineSearchQuery by remember(directory.absolutePath) { mutableStateOf("") }
  var showSafAppPicker by remember(directory.absolutePath) { mutableStateOf(false) }

  val displayedFiles = remember(files, showInlineSearch, inlineSearchQuery) {
    if (!showInlineSearch || inlineSearchQuery.isBlank()) files
    else files.filter { it.name.contains(inlineSearchQuery.trim(), ignoreCase = true) }
  }

  val isSelectionMode = selectedPaths.isNotEmpty()
  val needsSafPrompt = isRestrictedDirectory && !hasSafGrantForCurrentDir

  Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
    // Unified Top Bar: Back, Title, Search, +, View, Sort, Home (far right)
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onNavigateUp, modifier = Modifier.testTag("browser_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.accentCyan)
      }
      Text(
        text = if (directory.absolutePath == rootDirectory.absolutePath) title else directory.name.ifBlank { title },
        color = palette.textPrimary,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      IconButton(
        onClick = {
          showInlineSearch = !showInlineSearch
          if (!showInlineSearch) inlineSearchQuery = ""
        },
        modifier = Modifier.testTag("browser_search_button"),
      ) {
        Icon(
          imageVector = if (showInlineSearch) Icons.Default.Close else Icons.Default.Search,
          contentDescription = "Search in folder",
          tint = if (showInlineSearch) palette.accentCyan else palette.textSecondary,
          modifier = Modifier.size(22.dp),
        )
      }
      Box {
        IconButton(
          onClick = { addMenuExpanded = true },
          modifier = Modifier.testTag("action_add_menu"),
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Create new",
            tint = palette.accentCyan,
            modifier = Modifier.size(24.dp),
          )
        }
        DropdownMenu(expanded = addMenuExpanded, onDismissRequest = { addMenuExpanded = false }) {
          DropdownMenuItem(
            text = { Text("New Folder") },
            leadingIcon = {
              Icon(
                Icons.Outlined.CreateNewFolder,
                contentDescription = null,
                tint = palette.accentCyan,
              )
            },
            onClick = {
              addMenuExpanded = false
              onCreateNewFolder()
            },
            modifier = Modifier.testTag("action_new_folder"),
          )
          DropdownMenuItem(
            text = { Text("New File") },
            leadingIcon = {
              Icon(
                Icons.Outlined.NoteAdd,
                contentDescription = null,
                tint = palette.accentCyan,
              )
            },
            onClick = {
              addMenuExpanded = false
              onCreateNewTextFile()
            },
            modifier = Modifier.testTag("action_new_text"),
          )
        }
      }
      ViewAndSortMenuButtons(
        prefs = prefs,
        showHiddenOption = true,
        onSetGridView = onSetGridView,
        onToggleHiddenFiles = onToggleHiddenFiles,
        onSelectSort = onSelectSort,
        onRefresh = onRefresh,
      )
      IconButton(
        onClick = onGoHome,
        modifier = Modifier.testTag("quick_home_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Home,
          contentDescription = "Quick Home",
          tint = palette.accentCyan,
          modifier = Modifier.size(22.dp),
        )
      }
    }

    // Pinned Storage Root Pill + Circular Clickable Directory Breadcrumbs
    DirectoryBreadcrumbBar(
      rootDirectory = rootDirectory,
      rootTitle = title,
      rootKind = rootKind,
      currentDirectory = directory,
      onJumpToDirectory = onJumpToDirectory,
    )

      if (showInlineSearch) {
        OutlinedTextField(
          value = inlineSearchQuery,
          onValueChange = { inlineSearchQuery = it },
          singleLine = true,
          placeholder = { Text("Search files & folders here...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.accentCyan) },
          trailingIcon = {
            if (inlineSearchQuery.isNotEmpty()) {
              IconButton(onClick = { inlineSearchQuery = "" }) {
                Icon(Icons.Default.Close, contentDescription = "Clear")
              }
            }
          },
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp)
              .testTag("browser_inline_search_input"),
        )
      }

    if (clipboard != null) {
      Surface(color = palette.cardSurfaceAlt) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${clipboard.files.size} item(s) ready to paste",
            color = palette.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onClearClipboard) { Text("Cancel") }
          Button(onClick = onPasteHere) {
            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Paste Here")
          }
        }
      }
    }

    if (needsSafPrompt && displayedFiles.isNotEmpty()) {
      Surface(color = palette.cardSurfaceAlt) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = palette.accentCyan,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Grant access to view more folders in ${directory.name}",
            color = palette.textPrimary,
            fontSize = 12.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (isAndroidDataOrObbRoot) {
            TextButton(
              onClick = { showSafAppPicker = true },
              modifier = Modifier.testTag("saf_pick_app_folder_button"),
            ) {
              Text("App Folder")
            }
          }
          Button(
            onClick = { onRequestSafFolderAccess(directory) },
            modifier = Modifier.testTag("saf_grant_folder_banner_button"),
          ) {
            Text("Grant")
          }
        }
      }
    }

    val pullRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      state = pullRefreshState,
      indicator = {
        PullToRefreshDefaults.Indicator(
          state = pullRefreshState,
          isRefreshing = isRefreshing,
          color = palette.accentCyan,
          containerColor = palette.cardSurface,
          modifier = Modifier.align(Alignment.TopCenter),
        )
      },
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) {
      if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = palette.accentCyan)
        }
      } else if (displayedFiles.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              Icons.Outlined.FolderOpen,
              contentDescription = null,
              tint = palette.textSecondary,
              modifier = Modifier.size(64.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
              text = if (showInlineSearch && inlineSearchQuery.isNotBlank()) {
                "No matching files found"
              } else if (needsSafPrompt) {
                "Folder access required"
              } else if (!hasAllFilesAccess && !directory.absolutePath.contains("NovaWorkspace") && !directory.absolutePath.contains("PrivateLocker")) {
                "Storage access needed"
              } else {
                "This folder is empty"
              },
              color = palette.textPrimary,
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(6.dp))
            if (!(showInlineSearch && inlineSearchQuery.isNotBlank()) && needsSafPrompt) {
              Text(
                text = "Android restricts direct access to ${directory.name} even with All Files Access. Tap below to select this folder in the system Files picker (or choose a specific app folder on Android 13/14+).",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(14.dp))
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = { onRequestSafFolderAccess(directory) },
                  modifier = Modifier.testTag("saf_grant_folder_button"),
                ) {
                  Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Grant Folder Access")
                }
                if (isAndroidDataOrObbRoot) {
                  TextButton(
                    onClick = { showSafAppPicker = true },
                    modifier = Modifier.testTag("saf_pick_app_folder_empty_button"),
                  ) {
                    Text("Choose App Folder (Android 13+)")
                  }
                }
              }
            } else if (!(showInlineSearch && inlineSearchQuery.isNotBlank()) &&
              !hasAllFilesAccess &&
              !directory.absolutePath.contains("NovaWorkspace") &&
              !directory.absolutePath.contains("PrivateLocker")
            ) {
              Text(
                "Grant All Files Access to view folders in this storage.",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(14.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onRequestAllFilesAccess) { Text("Grant Access") }
                TextButton(onClick = onOpenAppWorkspace) { Text("Open Workspace") }
              }
            } else {
              Text(
                "Use Folder or Text above to create a new item.",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else if (prefs.isGridView) {
        val gridCols = prefs.gridColumns.coerceIn(2, 6)
        LazyVerticalGrid(
          columns = GridCells.Fixed(gridCols),
          contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(
            items = displayedFiles,
            key = { it.path },
            contentType = { if (it.isDirectory) "dir" else it.category },
          ) { item ->
            FileGridCard(
              item = item,
              columnCount = gridCols,
              isSelected = selectedPaths.contains(item.path),
              onClick = { if (isSelectionMode) onToggleSelect(item.path) else onOpenItem(item) },
              onLongClick = { onToggleSelect(item.path) },
            )
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(bottom = 24.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(
            items = displayedFiles,
            key = { it.path },
            contentType = { if (it.isDirectory) "dir" else it.category },
          ) { item ->
            FileListRow(
              item = item,
              isSelected = selectedPaths.contains(item.path),
              isSelectionMode = isSelectionMode,
              recycleBinEnabled = prefs.recycleBinEnabled,
              onClick = { if (isSelectionMode) onToggleSelect(item.path) else onOpenItem(item) },
              onLongClick = { onToggleSelect(item.path) },
              onRename = { onRequestRename(item) },
              onCopy = { onCopyOrMove(listOf(item), ClipboardMode.COPY) },
              onMove = { onCopyOrMove(listOf(item), ClipboardMode.MOVE) },
              onMoveToLocker = { onMoveToLocker(listOf(item)) },
              onDelete = { onDeleteToRecycleBin(listOf(item)) },
              onOpenText = { onOpenInTextEditor(item.file) },
              onOpenWith = { onOpenWithExternal(item.file) },
              onShare = { onShareFile(item.file) },
              onExtract = { onExtractZip(item) },
              onCompressZip = { onCompressZip(listOf(item)) },
              onProperties = { onRequestProperties(item) },
            )
          }
        }
      }
    }
  }

  if (showSafAppPicker) {
    AndroidDataAppPickerDialog(
      parentDirectory = directory,
      cachedApps = installedApps,
      onSelectPackage = { pkg ->
        showSafAppPicker = false
        onRequestSafFolderAccess(File(directory, pkg))
      },
      onDismiss = { showSafAppPicker = false },
    )
  }
}

@Composable
private fun AndroidDataAppPickerDialog(
  parentDirectory: File,
  cachedApps: List<InstalledAppInfo>,
  onSelectPackage: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val palette = LocalAppPalette.current
  var query by remember { mutableStateOf("") }
  var appEntries by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

  LaunchedEffect(cachedApps) {
    if (cachedApps.isNotEmpty()) {
      appEntries = cachedApps.map { it.appName to it.packageName }
    } else {
      appEntries = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        runCatching {
          @Suppress("DEPRECATION")
          pm.getInstalledApplications(0)
            .map { info ->
              val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)
              label to info.packageName
            }
            .sortedBy { it.first.lowercase() }
        }.getOrDefault(emptyList())
      }
    }
  }

  val filtered = remember(appEntries, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) appEntries
    else appEntries.filter { it.first.lowercase().contains(q) || it.second.lowercase().contains(q) }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Choose app folder in ${parentDirectory.name}") },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "Select an app to grant access to its ${parentDirectory.name} subfolder.",
          color = palette.textSecondary,
          fontSize = 12.5.sp,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          placeholder = { Text("Search app or package name...") },
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
          Text(
            text = if (appEntries.isEmpty()) "Loading installed apps..." else "No matching apps",
            color = palette.textSecondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        } else {
          LazyColumn(modifier = Modifier.height(280.dp)) {
            items(filtered, key = { it.second }) { (label, pkg) ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onSelectPackage(pkg) }
                  .padding(vertical = 10.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  Icons.Default.Folder,
                  contentDescription = null,
                  tint = palette.folderColor,
                  modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(label, color = palette.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(pkg, color = palette.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun ViewAndSortMenuButtons(
  prefs: UserPreferences,
  showHiddenOption: Boolean,
  onSetGridView: (Boolean) -> Unit,
  onToggleHiddenFiles: () -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onRefresh: () -> Unit,
) {
  val palette = LocalAppPalette.current
  var viewMenuExpanded by remember { mutableStateOf(false) }
  var sortMenuExpanded by remember { mutableStateOf(false) }

  Box {
    IconButton(
      onClick = { viewMenuExpanded = true },
      modifier = Modifier.testTag("action_view_menu"),
    ) {
      Icon(
        imageVector = if (prefs.isGridView) Icons.Default.GridView else Icons.Default.ViewList,
        contentDescription = "View options",
        tint = palette.textSecondary,
        modifier = Modifier.size(22.dp),
      )
    }
    DropdownMenu(expanded = viewMenuExpanded, onDismissRequest = { viewMenuExpanded = false }) {
      DropdownMenuItem(
        text = {
          Text(
            "List View",
            fontWeight = if (!prefs.isGridView) FontWeight.Bold else FontWeight.Normal,
          )
        },
        leadingIcon = {
          Checkbox(
            checked = !prefs.isGridView,
            onCheckedChange = null,
          )
        },
        trailingIcon = {
          Icon(
            Icons.Default.ViewList,
            contentDescription = null,
            tint = if (!prefs.isGridView) palette.accentCyan else palette.textSecondary,
          )
        },
        onClick = {
          viewMenuExpanded = false
          onSetGridView(false)
        },
        modifier = Modifier.testTag("view_option_list"),
      )
      DropdownMenuItem(
        text = {
          Text(
            "Grid View",
            fontWeight = if (prefs.isGridView) FontWeight.Bold else FontWeight.Normal,
          )
        },
        leadingIcon = {
          Checkbox(
            checked = prefs.isGridView,
            onCheckedChange = null,
          )
        },
        trailingIcon = {
          Icon(
            Icons.Default.GridView,
            contentDescription = null,
            tint = if (prefs.isGridView) palette.accentCyan else palette.textSecondary,
          )
        },
        onClick = {
          viewMenuExpanded = false
          onSetGridView(true)
        },
        modifier = Modifier.testTag("view_option_grid"),
      )
      if (showHiddenOption) {
        HorizontalDivider(color = palette.divider)
        DropdownMenuItem(
          text = {
            Text(
              text = "Show Hidden Files",
              fontWeight = if (prefs.showHiddenFiles) FontWeight.Bold else FontWeight.Normal,
            )
          },
          leadingIcon = {
            Checkbox(
              checked = prefs.showHiddenFiles,
              onCheckedChange = null,
            )
          },
          trailingIcon = {
            Icon(
              imageVector = if (prefs.showHiddenFiles) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
              contentDescription = null,
              tint = if (prefs.showHiddenFiles) palette.accentCyan else palette.textSecondary,
            )
          },
          onClick = {
            viewMenuExpanded = false
            onToggleHiddenFiles()
          },
          modifier = Modifier.testTag("view_option_hidden"),
        )
      }
      HorizontalDivider(color = palette.divider)
      DropdownMenuItem(
        text = { Text("Refresh") },
        leadingIcon = {
          Icon(
            Icons.Default.Refresh,
            contentDescription = null,
            tint = palette.textSecondary,
          )
        },
        onClick = {
          viewMenuExpanded = false
          onRefresh()
        },
        modifier = Modifier.testTag("browser_refresh_button"),
      )
    }
  }

  Box {
    IconButton(
      onClick = { sortMenuExpanded = true },
      modifier = Modifier.testTag("action_sort"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.Sort,
        contentDescription = "Sort files",
        tint = palette.textSecondary,
        modifier = Modifier.size(22.dp),
      )
    }
    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
      SortOption.entries.forEach { opt ->
        val active = opt == prefs.sortOption
        DropdownMenuItem(
          text = {
            Text(
              opt.label,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            )
          },
          leadingIcon = {
            Checkbox(
              checked = active,
              onCheckedChange = null,
            )
          },
          onClick = {
            sortMenuExpanded = false
            onSelectSort(opt)
          },
        )
      }
    }
  }
}

@Composable
private fun DirectoryBreadcrumbBar(
  rootDirectory: File,
  rootTitle: String,
  rootKind: StorageRootKind,
  currentDirectory: File,
  onJumpToDirectory: (File) -> Unit,
) {
  val palette = LocalAppPalette.current
  val subSegments = remember(rootDirectory.absolutePath, currentDirectory.absolutePath) {
    buildBreadcrumbSubSegments(rootDirectory, currentDirectory)
  }
  val listState = rememberLazyListState()

  LaunchedEffect(currentDirectory.absolutePath, subSegments.size) {
    if (subSegments.isNotEmpty()) {
      listState.animateScrollToItem(subSegments.lastIndex)
    }
  }

  val rootIcon = when (rootKind) {
    StorageRootKind.INTERNAL -> Icons.Default.Smartphone
    StorageRootKind.SD_CARD -> Icons.Default.SdCard
    StorageRootKind.DOWNLOADS -> Icons.Default.Download
    StorageRootKind.WORKSPACE -> Icons.Outlined.FolderOpen
    StorageRootKind.LOCKER -> Icons.Default.Lock
    StorageRootKind.FOLDER -> Icons.Default.Folder
  }
  val rootLabel = when (rootKind) {
    StorageRootKind.INTERNAL -> "Internal"
    StorageRootKind.SD_CARD -> "SD Card"
    StorageRootKind.DOWNLOADS -> "Downloads"
    StorageRootKind.WORKSPACE -> "Workspace"
    StorageRootKind.LOCKER -> "Locker"
    StorageRootKind.FOLDER -> rootTitle.take(12)
  }
  val isAtRoot = subSegments.isEmpty()

  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Pinned Storage Root Circular Pill — always stays at start for 1-tap return to root
    Surface(
      shape = CircleShape,
      color = if (isAtRoot) palette.accentCyan.copy(alpha = 0.18f) else palette.cardSurfaceAlt,
      border = BorderStroke(
        width = 1.dp,
        color = if (isAtRoot) palette.accentCyan else palette.cardBorder,
      ),
      modifier =
        Modifier.clip(CircleShape)
          .clickable { onJumpToDirectory(rootDirectory) }
          .testTag("breadcrumb_root_pill"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = rootIcon,
          contentDescription = rootTitle,
          tint = palette.accentCyan,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = rootLabel,
          color = if (isAtRoot) palette.accentCyan else palette.textPrimary,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          softWrap = false,
        )
      }
    }

    if (subSegments.isNotEmpty()) {
      LazyRow(
        state = listState,
        modifier = Modifier.weight(1f).padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        itemsIndexed(subSegments, key = { _, seg -> seg.absolutePath }) { idx, seg ->
          val isLast = idx == subSegments.lastIndex
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = palette.textSecondary,
              modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(2.dp))
            Surface(
              shape = CircleShape,
              color = if (isLast) palette.accentCyan.copy(alpha = 0.18f) else palette.cardSurface,
              border = BorderStroke(
                width = 1.dp,
                color = if (isLast) palette.accentCyan else palette.cardBorder,
              ),
              modifier =
                Modifier.clip(CircleShape)
                  .clickable { onJumpToDirectory(seg) }
                  .testTag("breadcrumb_segment_$idx"),
            ) {
              Text(
                text = seg.name.ifBlank { "/" },
                color = if (isLast) palette.accentCyan else palette.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
      }
    }
  }
}

private fun buildBreadcrumbSubSegments(rootDir: File, currentDir: File): List<File> {
  val rootPath = rootDir.absolutePath.trimEnd('/')
  val curPath = currentDir.absolutePath.trimEnd('/')
  if (curPath == rootPath) return emptyList()
  if (curPath.startsWith("$rootPath/")) {
    val rel = curPath.removePrefix("$rootPath/")
    val parts = rel.split('/').filter { it.isNotEmpty() }
    val result = ArrayList<File>(parts.size)
    var cursor = rootDir
    for (part in parts) {
      cursor = File(cursor, part)
      result.add(cursor)
    }
    return result
  }
  val chain = mutableListOf<File>()
  var cursor: File? = currentDir
  while (cursor != null && cursor.absolutePath != "/" && chain.size < 8) {
    chain.add(cursor)
    if (cursor.parentFile?.absolutePath == rootDir.absolutePath) break
    cursor = cursor.parentFile
  }
  return chain.reversed()
}

private data class SelectionActionSpec(
  val label: String,
  val icon: ImageVector,
  val tint: Color,
  val tag: String,
  val onClick: () -> Unit,
)

@Composable
fun SelectionActionPopupBar(
  selectedItems: List<FileItem>,
  onClearSelection: () -> Unit,
  onSelectAll: () -> Unit,
  onOpenWith: (File) -> Unit,
  onRename: (FileItem) -> Unit,
  onShare: (List<FileItem>) -> Unit,
  onProperties: (List<FileItem>) -> Unit,
  onCopy: () -> Unit,
  onMove: () -> Unit,
  onCompressZip: () -> Unit,
  onMoveToLocker: () -> Unit,
  onDelete: () -> Unit,
) {
  val palette = LocalAppPalette.current
  val singleItem = selectedItems.singleOrNull()
  val errorTint = MaterialTheme.colorScheme.error

  val actions = buildList {
    if (singleItem != null && !singleItem.isDirectory) {
      add(
        SelectionActionSpec(
          label = "Open with",
          icon = Icons.AutoMirrored.Outlined.OpenInNew,
          tint = palette.accentCyan,
          tag = "selection_open_with",
          onClick = { onOpenWith(singleItem.file) },
        )
      )
    }
    if (singleItem != null) {
      add(
        SelectionActionSpec(
          label = "Rename",
          icon = Icons.Outlined.DriveFileRenameOutline,
          tint = palette.textPrimary,
          tag = "selection_rename",
          onClick = { onRename(singleItem) },
        )
      )
    }
    val shareableFiles = selectedItems.filter { !it.isDirectory }
    if (shareableFiles.isNotEmpty()) {
      add(
        SelectionActionSpec(
          label = if (shareableFiles.size > 1) "Share (${shareableFiles.size})" else "Share",
          icon = Icons.Outlined.Share,
          tint = palette.textPrimary,
          tag = "selection_share",
          onClick = { onShare(shareableFiles) },
        )
      )
    }
    add(
      SelectionActionSpec(
        label = "Properties",
        icon = Icons.Outlined.Info,
        tint = palette.textPrimary,
        tag = "selection_properties",
        onClick = { onProperties(selectedItems) },
      )
    )
    add(
      SelectionActionSpec(
        label = "Copy",
        icon = Icons.Default.ContentCopy,
        tint = palette.accentCyan,
        tag = "selection_copy",
        onClick = onCopy,
      )
    )
    add(
      SelectionActionSpec(
        label = "Move",
        icon = Icons.Default.DriveFileMove,
        tint = palette.accentCyan,
        tag = "selection_move",
        onClick = onMove,
      )
    )
    add(
      SelectionActionSpec(
        label = "ZIP",
        icon = Icons.Outlined.Archive,
        tint = palette.accentCyan,
        tag = "selection_compress_zip",
        onClick = onCompressZip,
      )
    )
    add(
      SelectionActionSpec(
        label = "Locker",
        icon = Icons.Default.Lock,
        tint = palette.accentCyan,
        tag = "selection_locker",
        onClick = onMoveToLocker,
      )
    )
    add(
      SelectionActionSpec(
        label = "Delete",
        icon = Icons.Default.Delete,
        tint = errorTint,
        tag = "selection_delete",
        onClick = onDelete,
      )
    )
  }

  val splitAt = (actions.size + 1) / 2
  val firstRow = actions.take(splitAt)
  val secondRow = actions.drop(splitAt)

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = palette.cardSurfaceAlt,
    border = BorderStroke(1.dp, palette.accentCyan.copy(alpha = 0.4f)),
    tonalElevation = 6.dp,
    shadowElevation = 6.dp,
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 4.dp)
        .testTag("bottom_selection_bar"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Compact horizontal header row ("1 selected" never wraps vertically)
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${selectedItems.size} selected",
          color = palette.textPrimary,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = CircleShape,
          color = palette.iconBoxBg,
          modifier =
            Modifier.clip(CircleShape)
              .clickable(onClick = onSelectAll)
              .testTag("selection_select_all"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              Icons.Outlined.SelectAll,
              contentDescription = "Select all",
              tint = palette.accentCyan,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "All",
              color = palette.accentCyan,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
        Spacer(Modifier.width(6.dp))
        Box(
          modifier =
            Modifier.size(28.dp)
              .clip(CircleShape)
              .clickable(onClick = onClearSelection)
              .testTag("selection_cancel"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Default.Close,
            contentDescription = "Cancel selection",
            tint = palette.textSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      HorizontalDivider(color = palette.divider.copy(alpha = 0.7f))

      // Two balanced non-scrolling rows so all actions are visible at once
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          firstRow.forEach { action ->
            SelectionPopupActionItem(
              label = action.label,
              icon = action.icon,
              tint = action.tint,
              modifier = Modifier.weight(1f).testTag(action.tag),
              onClick = action.onClick,
            )
          }
        }
        if (secondRow.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            secondRow.forEach { action ->
              SelectionPopupActionItem(
                label = action.label,
                icon = action.icon,
                tint = action.tint,
                modifier = Modifier.weight(1f).testTag(action.tag),
                onClick = action.onClick,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SelectionPopupActionItem(
  label: String,
  icon: ImageVector,
  tint: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val palette = LocalAppPalette.current
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 2.dp, vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = tint,
      modifier = Modifier.size(18.dp),
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = label,
      color = if (tint == MaterialTheme.colorScheme.error) tint else palette.textPrimary,
      fontSize = 10.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryBrowserView(
  category: LibraryCategory,
  files: List<FileItem>,
  isLoading: Boolean,
  isRefreshing: Boolean,
  prefs: UserPreferences,
  onBack: () -> Unit,
  onGoHome: () -> Unit,
  onSetGridView: (Boolean) -> Unit,
  onToggleHiddenFiles: () -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onRefresh: () -> Unit,
  onOpenFile: (FileItem) -> Unit,
  onOpenInTextEditor: (File) -> Unit,
  onOpenWithExternal: (File) -> Unit,
  onShareFile: (File) -> Unit,
  onMoveToLocker: (List<FileItem>) -> Unit,
  onDeleteToRecycleBin: (List<FileItem>) -> Unit,
  onExtractZip: (FileItem) -> Unit,
  onCompressZip: (List<FileItem>) -> Unit,
  onRequestRename: (FileItem) -> Unit,
  onRequestProperties: (FileItem) -> Unit,
) {
  val palette = LocalAppPalette.current
  Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
    Surface(color = palette.cardSurface) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("category_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.accentCyan)
        }
        Text(
          text = "${category.title} (${files.size})",
          color = palette.textPrimary,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        ViewAndSortMenuButtons(
          prefs = prefs,
          showHiddenOption = false,
          onSetGridView = onSetGridView,
          onToggleHiddenFiles = onToggleHiddenFiles,
          onSelectSort = onSelectSort,
          onRefresh = onRefresh,
        )
        IconButton(onClick = onGoHome, modifier = Modifier.testTag("quick_home_button")) {
          Icon(Icons.Outlined.Home, contentDescription = "Quick Home", tint = palette.accentCyan)
        }
      }
    }
    HorizontalDivider(color = palette.divider)

    val pullRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      state = pullRefreshState,
      indicator = {
        PullToRefreshDefaults.Indicator(
          state = pullRefreshState,
          isRefreshing = isRefreshing,
          color = palette.accentCyan,
          containerColor = palette.cardSurface,
          modifier = Modifier.align(Alignment.TopCenter),
        )
      },
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) {
      if (isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = palette.accentCyan)
        }
      } else if (files.isEmpty()) {
        Box(
          Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("No ${category.title.lowercase()} found.", color = palette.textSecondary)
        }
      } else if (prefs.isGridView) {
        val gridCols = prefs.gridColumns.coerceIn(2, 6)
        if (category == LibraryCategory.IMAGES) {
          val context = LocalContext.current
          LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(files, key = { it.path }, contentType = { "img_tile" }) { img ->
              val req = remember(img.path, img.lastModified, img.contentUri) {
                ImageRequest.Builder(context)
                  .data(img.contentUri ?: img.file)
                  .size(180, 180)
                  .precision(Precision.INEXACT)
                  .allowRgb565(true)
                  .crossfade(false)
                  .build()
              }
              Box(
                modifier =
                  Modifier.aspectRatio(1f)
                    .clip(ThumbBadgeShape)
                    .clickable { onOpenFile(img) }
              ) {
                AsyncImage(
                  model = req,
                  contentDescription = img.name,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        } else {
          LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(files, key = { it.path }, contentType = { it.category }) { item ->
              FileGridCard(
                item = item,
                columnCount = gridCols,
                isSelected = false,
                onClick = { onOpenFile(item) },
                onLongClick = { onRequestProperties(item) },
              )
            }
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(bottom = 88.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(files, key = { it.path }, contentType = { "lib_file" }) { item ->
            FileListRow(
              item = item,
              isSelected = false,
              isSelectionMode = false,
              recycleBinEnabled = prefs.recycleBinEnabled,
              onClick = { onOpenFile(item) },
              onLongClick = {},
              onRename = { onRequestRename(item) },
              onCopy = {},
              onMove = {},
              onMoveToLocker = { onMoveToLocker(listOf(item)) },
              onDelete = { onDeleteToRecycleBin(listOf(item)) },
              onOpenText = { onOpenInTextEditor(item.file) },
              onOpenWith = { onOpenWithExternal(item.file) },
              onShare = { onShareFile(item.file) },
              onExtract = { onExtractZip(item) },
              onCompressZip = { onCompressZip(listOf(item)) },
              onProperties = { onRequestProperties(item) },
            )
            HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileListRow(
  item: FileItem,
  isSelected: Boolean,
  isSelectionMode: Boolean,
  recycleBinEnabled: Boolean = true,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onRename: () -> Unit,
  onCopy: () -> Unit,
  onMove: () -> Unit,
  onMoveToLocker: () -> Unit,
  onDelete: () -> Unit,
  onOpenText: () -> Unit,
  onOpenWith: () -> Unit = {},
  onShare: () -> Unit,
  onExtract: () -> Unit,
  onCompressZip: () -> Unit = {},
  onProperties: () -> Unit,
) {
  val palette = LocalAppPalette.current
  var menuOpen by remember { mutableStateOf(false) }

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(
          if (isSelected) palette.accentCyan.copy(alpha = 0.14f)
          else Color.Transparent
        )
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .padding(horizontal = 16.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (isSelectionMode) {
      Checkbox(checked = isSelected, onCheckedChange = { onClick() })
      Spacer(Modifier.width(6.dp))
    }

    FileIconBadge(item = item, sizeDp = if (item.isDirectory) 48 else 46)

    Spacer(Modifier.width(16.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = item.name,
        color = palette.textPrimary,
        fontSize = if (item.isDirectory) 16.sp else 15.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      val subtitle = remember(item.path, item.isDirectory, item.childCount, item.sizeBytes, item.lastModified) {
        if (item.isDirectory) {
          if (item.childCount >= 0) "${item.childCount} item(s)" else "Folder • ${formatDate(item.lastModified)}"
        } else {
          "${FileRepository.formatBytes(item.sizeBytes)} • ${formatDate(item.lastModified)}"
        }
      }
      Text(
        text = subtitle,
        color = palette.textSecondary,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Box {
      IconButton(onClick = { menuOpen = true }) {
        Icon(Icons.Default.MoreVert, contentDescription = "File options", tint = palette.textSecondary)
      }
      if (menuOpen) {
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
        if (!item.isDirectory) {
          DropdownMenuItem(
            text = { Text("Open with...") },
            onClick = {
              menuOpen = false
              onOpenWith()
            },
          )
          DropdownMenuItem(
            text = { Text("Open in Text Editor") },
            onClick = {
              menuOpen = false
              onOpenText()
            },
          )
          if (item.extension == "zip") {
            DropdownMenuItem(
              text = { Text("Extract ZIP Here") },
              onClick = {
                menuOpen = false
                onExtract()
              },
            )
          }
          DropdownMenuItem(
            text = { Text("Share") },
            onClick = {
              menuOpen = false
              onShare()
            },
          )
        }
        DropdownMenuItem(
          text = { Text("Compress to ZIP") },
          onClick = {
            menuOpen = false
            onCompressZip()
          },
        )
        DropdownMenuItem(
          text = { Text("Rename") },
          onClick = {
            menuOpen = false
            onRename()
          },
        )
        DropdownMenuItem(
          text = { Text("Copy") },
          onClick = {
            menuOpen = false
            onCopy()
          },
        )
        DropdownMenuItem(
          text = { Text("Move") },
          onClick = {
            menuOpen = false
            onMove()
          },
        )
        DropdownMenuItem(
          text = { Text("Move to Locker") },
          onClick = {
            menuOpen = false
            onMoveToLocker()
          },
        )
        DropdownMenuItem(
          text = { Text(if (recycleBinEnabled) "Move to Recycle Bin" else "Delete Permanently") },
          onClick = {
            menuOpen = false
            onDelete()
          },
        )
        DropdownMenuItem(
          text = { Text("Properties") },
          onClick = {
            menuOpen = false
            onProperties()
          },
        )
        }
      }
    }
  }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridCard(
  item: FileItem,
  columnCount: Int,
  isSelected: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  val palette = LocalAppPalette.current
  val folderSize = when {
    columnCount <= 2 -> 80
    columnCount == 3 -> 72
    columnCount == 4 -> 64
    else -> 54
  }
  val fileSize = when {
    columnCount <= 2 -> 76
    columnCount == 3 -> 68
    columnCount == 4 -> 60
    else -> 50
  }
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(GridCardShape)
        .background(if (isSelected) palette.accentCyan.copy(alpha = 0.16f) else Color.Transparent)
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .padding(horizontal = 4.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(contentAlignment = Alignment.TopEnd) {
      FileIconBadge(item = item, sizeDp = if (item.isDirectory) folderSize else fileSize)
      if (isSelected) {
        Icon(
          Icons.Default.CheckCircle,
          contentDescription = "Selected",
          tint = palette.accentCyan,
          modifier = Modifier.size(16.dp),
        )
      }
    }
    Spacer(Modifier.height(4.dp))
    Text(
      text = item.name,
      color = palette.textPrimary,
      fontSize = if (columnCount >= 5) 11.sp else 12.sp,
      lineHeight = if (columnCount >= 5) 13.sp else 15.sp,
      fontWeight = FontWeight.Medium,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    if (!item.isDirectory) {
      Text(
        text = FileRepository.formatBytes(item.sizeBytes),
        color = palette.textSecondary,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private fun fileVisualSpec(item: FileItem): Pair<ImageVector, Color> {
  val ext = item.extension.lowercase()
  return when (item.category) {
    FileCategory.FOLDER -> Icons.Default.Folder to Color(0xFFFFCA28)
    FileCategory.PDF -> Icons.Filled.PictureAsPdf to Color(0xFFE53935)
    FileCategory.VIDEO -> Icons.Filled.VideoFile to Color(0xFFD81B60)
    FileCategory.AUDIO -> Icons.Filled.AudioFile to Color(0xFFFB8C00)
    FileCategory.ARCHIVE -> Icons.Filled.FolderZip to Color(0xFFFBC02D)
    FileCategory.APK -> Icons.Filled.Android to Color(0xFF43A047)
    FileCategory.IMAGE -> Icons.Filled.Image to Color(0xFF00ACC1)
    FileCategory.TEXT -> when (ext) {
      "csv" -> Icons.Filled.TableChart to Color(0xFF2E7D32)
      "json", "xml", "kt", "java", "py", "js", "ts", "html", "css", "yaml", "yml", "sh", "c", "cpp", "h", "gradle" ->
        Icons.Filled.Code to Color(0xFF7C4DFF)
      else -> Icons.Filled.Description to Color(0xFF1E88E5)
    }
    FileCategory.OTHER -> when (ext) {
      "doc", "docx", "rtf", "odt" -> Icons.Filled.Description to Color(0xFF1E88E5)
      "xls", "xlsx", "ods" -> Icons.Filled.TableChart to Color(0xFF43A047)
      "ppt", "pptx", "odp" -> Icons.Filled.Slideshow to Color(0xFFF4511E)
      else -> Icons.Filled.InsertDriveFile to Color(0xFF3F51B5)
    }
  }
}

private val ThumbBadgeShape = RoundedCornerShape(8.dp)
private val ApkBadgeShape = RoundedCornerShape(12.dp)
private val GridCardShape = RoundedCornerShape(12.dp)
private val PdfLabelShape = RoundedCornerShape(4.dp)

private class TintedPainter(
  private val delegate: Painter,
  tint: Color,
) : Painter() {
  private val tintFilter = ColorFilter.tint(tint)
  private var alpha: Float = 1f
  private var customColorFilter: ColorFilter? = null

  override val intrinsicSize: Size
    get() = delegate.intrinsicSize

  override fun applyAlpha(alpha: Float): Boolean {
    this.alpha = alpha
    return true
  }

  override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
    this.customColorFilter = colorFilter
    return true
  }

  override fun DrawScope.onDraw() {
    with(delegate) {
      draw(size = size, alpha = alpha, colorFilter = customColorFilter ?: tintFilter)
    }
  }
}

@Composable
fun FileIconBadge(item: FileItem, sizeDp: Int) {
  val palette = LocalAppPalette.current
  if (item.category == FileCategory.FOLDER) {
    Icon(
      imageVector = Icons.Default.Folder,
      contentDescription = item.name,
      tint = palette.folderColor,
      modifier = Modifier.size(sizeDp.dp),
    )
    return
  }

  val (fallbackIcon, solidColor) = remember(item.category, item.extension) {
    fileVisualSpec(item)
  }

  if (item.category == FileCategory.IMAGE ||
    item.category == FileCategory.VIDEO ||
    item.category == FileCategory.APK ||
    item.category == FileCategory.PDF
  ) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { sizeDp.dp.roundToPx().coerceIn(64, 160) }
    val request = remember(item.path, item.lastModified, px, item.category, item.contentUri) {
      ImageRequest.Builder(context)
        .data(item.contentUri ?: item.file)
        .size(px, px)
        .precision(Precision.INEXACT)
        .allowRgb565(item.category != FileCategory.APK)
        .crossfade(false)
        .build()
    }
    val vectorPainter = rememberVectorPainter(fallbackIcon)
    val fallbackPainter = remember(vectorPainter, solidColor) {
      TintedPainter(vectorPainter, solidColor)
    }
    val clipShape = if (item.category == FileCategory.APK) ApkBadgeShape else ThumbBadgeShape
    val scale = if (item.category == FileCategory.APK || item.category == FileCategory.PDF) ContentScale.Fit else ContentScale.Crop

    if (item.category == FileCategory.VIDEO || item.category == FileCategory.PDF) {
      Box(
        modifier = Modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center,
      ) {
        AsyncImage(
          model = request,
          contentDescription = item.name,
          placeholder = fallbackPainter,
          error = fallbackPainter,
          fallback = fallbackPainter,
          contentScale = scale,
          modifier = Modifier.fillMaxSize().clip(clipShape),
        )
        if (item.category == FileCategory.VIDEO) {
          Box(
            modifier =
              Modifier.align(Alignment.BottomEnd)
                .padding(2.dp)
                .size((sizeDp * 0.34f).coerceAtLeast(16f).dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.PlayCircleFilled,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size((sizeDp * 0.28f).coerceAtLeast(13f).dp),
            )
          }
        } else {
          Box(
            modifier =
              Modifier.align(Alignment.BottomEnd)
                .padding(2.dp)
                .clip(PdfLabelShape)
                .background(Color(0xFFE53935))
                .padding(horizontal = 4.dp, vertical = 1.dp),
          ) {
            Text(
              text = "PDF",
              color = Color.White,
              fontSize = if (sizeDp >= 60) 8.5.sp else 7.sp,
              fontWeight = FontWeight.Bold,
              lineHeight = if (sizeDp >= 60) 10.sp else 8.sp,
            )
          }
        }
      }
    } else {
      AsyncImage(
        model = request,
        contentDescription = item.name,
        placeholder = fallbackPainter,
        error = fallbackPainter,
        fallback = fallbackPainter,
        contentScale = scale,
        modifier = Modifier.size(sizeDp.dp).clip(clipShape),
      )
    }
    return
  }

  Icon(
    imageVector = fallbackIcon,
    contentDescription = item.name,
    tint = solidColor,
    modifier = Modifier.size((sizeDp * 0.94f).dp),
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppsManagerView(
  apps: List<InstalledAppInfo>,
  isLoading: Boolean,
  isRefreshing: Boolean,
  includeSystemApps: Boolean,
  onToggleSystemApps: () -> Unit,
  onRefresh: () -> Unit,
  onBack: () -> Unit,
  onGoHome: () -> Unit,
  onLaunchApp: (String) -> Unit,
  onAppInfo: (String) -> Unit,
) {
  val palette = LocalAppPalette.current
  Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
    Surface(color = palette.cardSurface) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.accentCyan)
        }
        Text(
          text = "App Manager (${apps.size})",
          color = palette.textPrimary,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
        )
        Text("System", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.width(6.dp))
        Switch(checked = includeSystemApps, onCheckedChange = { onToggleSystemApps() })
        IconButton(onClick = onGoHome, modifier = Modifier.testTag("quick_home_button")) {
          Icon(Icons.Outlined.Home, contentDescription = "Quick Home", tint = palette.accentCyan)
        }
      }
    }
    HorizontalDivider(color = palette.divider)

    val pullRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      state = pullRefreshState,
      indicator = {
        PullToRefreshDefaults.Indicator(
          state = pullRefreshState,
          isRefreshing = isRefreshing,
          color = palette.accentCyan,
          containerColor = palette.cardSurface,
          modifier = Modifier.align(Alignment.TopCenter),
        )
      },
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) {
      if (isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = palette.accentCyan)
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(bottom = 80.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(apps, key = { it.packageName }) { app ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { onLaunchApp(app.packageName) }
                  .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val bmp = remember(app.packageName) {
                app.icon?.toBitmap(width = 96, height = 96)?.asImageBitmap()
              }
              if (bmp != null) {
                Image(
                  bitmap = bmp,
                  contentDescription = app.appName,
                  modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                )
              } else {
                Box(
                  modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(palette.iconBoxBg),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Default.Android, contentDescription = null, tint = palette.accentCyan)
                }
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(app.appName, color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                  "v${app.versionName} • ${FileRepository.formatBytes(app.apkSizeBytes)}",
                  color = palette.textSecondary,
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
              TextButton(onClick = { onAppInfo(app.packageName) }) {
                Text("Info")
              }
            }
            HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecycleBinView(
  items: List<RecycleBinItem>,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onBack: () -> Unit,
  onGoHome: () -> Unit,
  onRestore: (RecycleBinItem) -> Unit,
  onDeleteForever: (RecycleBinItem) -> Unit,
  onEmptyAll: () -> Unit,
) {
  val palette = LocalAppPalette.current
  Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
    Surface(color = palette.cardSurface) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.accentCyan)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Recycle Bin (${items.size})",
            color = palette.textPrimary,
            style = MaterialTheme.typography.titleMedium,
          )
          if (items.isNotEmpty()) {
            val totalTrashBytes = remember(items) { items.sumOf { it.sizeBytes } }
            Text(
              text = "Total: ${FileRepository.formatBytes(totalTrashBytes)}",
              color = palette.textSecondary,
              fontSize = 12.sp,
            )
          }
        }
        if (items.isNotEmpty()) {
          TextButton(onClick = onEmptyAll) {
            Text("Empty All", color = MaterialTheme.colorScheme.error)
          }
        }
        IconButton(onClick = onGoHome, modifier = Modifier.testTag("quick_home_button")) {
          Icon(Icons.Outlined.Home, contentDescription = "Quick Home", tint = palette.accentCyan)
        }
      }
    }
    HorizontalDivider(color = palette.divider)

    val pullRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      state = pullRefreshState,
      indicator = {
        PullToRefreshDefaults.Indicator(
          state = pullRefreshState,
          isRefreshing = isRefreshing,
          color = palette.accentCyan,
          containerColor = palette.cardSurface,
          modifier = Modifier.align(Alignment.TopCenter),
        )
      },
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) {
      if (items.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              Icons.Default.Delete,
              contentDescription = null,
              tint = palette.textSecondary,
              modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text("Recycle Bin is empty", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
            Text(
              "Deleted files stay here until restored or permanently deleted.",
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(bottom = 80.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(items, key = { it.id }) { item ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Filled.InsertDriveFile,
                contentDescription = null,
                tint = if (item.isDirectory) palette.folderColor else Color(0xFF1E88E5),
                modifier = Modifier.size(40.dp),
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(item.originalName, color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                  "${FileRepository.formatBytes(item.sizeBytes)} • Deleted ${formatDate(item.trashedAt)}",
                  color = palette.textSecondary,
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
              IconButton(onClick = { onRestore(item) }) {
                Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore", tint = palette.accentCyan)
              }
              IconButton(onClick = { onDeleteForever(item) }) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = "Delete forever", tint = MaterialTheme.colorScheme.error)
              }
            }
            HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchResultsView(
  query: String,
  results: List<FileItem>,
  isRefreshing: Boolean,
  prefs: UserPreferences,
  onBack: () -> Unit,
  onGoHome: () -> Unit,
  onSetGridView: (Boolean) -> Unit,
  onToggleHiddenFiles: () -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onRefresh: () -> Unit,
  onOpenItem: (FileItem) -> Unit,
  onOpenInTextEditor: (File) -> Unit,
  onOpenWithExternal: (File) -> Unit,
  onShareFile: (File) -> Unit,
  onExtractZip: (FileItem) -> Unit,
  onCompressZip: (List<FileItem>) -> Unit,
  onRequestProperties: (FileItem) -> Unit,
) {
  val palette = LocalAppPalette.current
  Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
    Surface(color = palette.cardSurface) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.accentCyan)
        }
        Text(
          text = "Results for \"$query\" (${results.size})",
          color = palette.textPrimary,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        ViewAndSortMenuButtons(
          prefs = prefs,
          showHiddenOption = true,
          onSetGridView = onSetGridView,
          onToggleHiddenFiles = onToggleHiddenFiles,
          onSelectSort = onSelectSort,
          onRefresh = onRefresh,
        )
        IconButton(onClick = onGoHome, modifier = Modifier.testTag("quick_home_button")) {
          Icon(Icons.Outlined.Home, contentDescription = "Quick Home", tint = palette.accentCyan)
        }
      }
    }
    HorizontalDivider(color = palette.divider)

    val pullRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      state = pullRefreshState,
      indicator = {
        PullToRefreshDefaults.Indicator(
          state = pullRefreshState,
          isRefreshing = isRefreshing,
          color = palette.accentCyan,
          containerColor = palette.cardSurface,
          modifier = Modifier.align(Alignment.TopCenter),
        )
      },
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) {
      if (results.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
          contentAlignment = Alignment.Center,
        ) {
          Text("No matching files found.", color = palette.textSecondary)
        }
      } else if (prefs.isGridView) {
        val gridCols = prefs.gridColumns.coerceIn(2, 6)
        LazyVerticalGrid(
          columns = GridCells.Fixed(gridCols),
          contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(results, key = { it.path }) { item ->
            FileGridCard(
              item = item,
              columnCount = gridCols,
              isSelected = false,
              onClick = { onOpenItem(item) },
              onLongClick = { onRequestProperties(item) },
            )
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(bottom = 80.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(results, key = { it.path }) { item ->
            FileListRow(
              item = item,
              isSelected = false,
              isSelectionMode = false,
              recycleBinEnabled = prefs.recycleBinEnabled,
              onClick = { onOpenItem(item) },
              onLongClick = {},
              onRename = {},
              onCopy = {},
              onMove = {},
              onMoveToLocker = {},
              onDelete = {},
              onOpenText = { onOpenInTextEditor(item.file) },
              onOpenWith = { onOpenWithExternal(item.file) },
              onShare = { onShareFile(item.file) },
              onExtract = { onExtractZip(item) },
              onCompressZip = { onCompressZip(listOf(item)) },
              onProperties = { onRequestProperties(item) },
            )
            HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))
          }
        }
      }
    }
  }
}

@Composable
fun RenameFileDialog(
  currentName: String,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember(currentName) { mutableStateOf(currentName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Rename") },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        singleLine = true,
        label = { Text("New name") },
      )
    },
    confirmButton = {
      Button(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

private data class ComputedPropertiesStats(
  val totalBytes: Long = 0L,
  val fileCount: Int = 0,
  val folderCount: Int = 0,
  val isCalculating: Boolean = true,
)

@Composable
fun FilePropertiesDialog(
  items: List<FileItem>,
  onDismiss: () -> Unit,
) {
  val palette = LocalAppPalette.current
  val singleItem = items.singleOrNull()
  var stats by remember(items) {
    mutableStateOf(
      ComputedPropertiesStats(
        totalBytes = items.filter { !it.isDirectory }.sumOf { it.sizeBytes },
        fileCount = items.count { !it.isDirectory },
        folderCount = items.count { it.isDirectory },
        isCalculating = items.any { it.isDirectory },
      )
    )
  }

  LaunchedEffect(items) {
    if (items.any { it.isDirectory }) {
      val computed = withContext(Dispatchers.IO) {
        var bytes = 0L
        var files = 0
        var folders = 0
        for (item in items) {
          if (!isActive) break
          if (item.isDirectory) {
            item.file.walkTopDown().forEach { f ->
              if (!isActive) return@forEach
              if (f.isDirectory) {
                folders++
              } else {
                files++
                bytes += f.length()
              }
            }
          } else {
            files++
            bytes += item.sizeBytes
          }
        }
        ComputedPropertiesStats(
          totalBytes = bytes,
          fileCount = files,
          folderCount = folders,
          isCalculating = false,
        )
      }
      stats = computed
    }
  }

  val formattedExactBytes = remember(stats.totalBytes) {
    NumberFormat.getIntegerInstance(Locale.US).format(stats.totalBytes)
  }
  val titleText = singleItem?.name ?: "${items.size} items selected"
  val typeText = if (singleItem != null) {
    if (singleItem.isDirectory) "Folder"
    else {
      val extLabel = singleItem.extension.uppercase().ifBlank { "File" }
      val mime = FileRepository.getMimeType(singleItem.file)
      if (mime != "*/*") "$extLabel ($mime)" else extLabel
    }
  } else {
    val topDirs = items.count { it.isDirectory }
    val topFiles = items.size - topDirs
    buildString {
      if (topDirs > 0) append("$topDirs folder(s)")
      if (topDirs > 0 && topFiles > 0) append(", ")
      if (topFiles > 0) append("$topFiles file(s)")
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = titleText,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Type: $typeText", color = palette.textPrimary)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = if (stats.isCalculating) {
              "Size: Calculating..."
            } else {
              "Size: ${FileRepository.formatBytes(stats.totalBytes)} ($formattedExactBytes bytes)"
            },
            fontWeight = FontWeight.SemiBold,
            color = palette.accentCyan,
          )
          if (stats.isCalculating) {
            CircularProgressIndicator(
              modifier = Modifier.size(14.dp),
              strokeWidth = 2.dp,
              color = palette.accentCyan,
            )
          }
        }
        if (items.any { it.isDirectory } || items.size > 1) {
          Text(
            text = "Contains: ${stats.fileCount} file(s), ${stats.folderCount} folder(s)",
            color = palette.textPrimary,
          )
        }
        if (singleItem != null) {
          Text("Modified: ${formatDate(singleItem.lastModified)}", color = palette.textSecondary)
          Text(
            text = "Path: ${singleItem.path}",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        } else {
          val latestMod = remember(items) { items.maxOfOrNull { it.lastModified } ?: 0L }
          val parentPath = items.firstOrNull()?.file?.parent ?: ""
          if (latestMod > 0L) {
            Text("Latest modified: ${formatDate(latestMod)}", color = palette.textSecondary)
          }
          if (parentPath.isNotBlank()) {
            Text(
              text = "Location: $parentPath",
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
fun DeleteConfirmDialog(
  items: List<FileItem>,
  recycleBinEnabled: Boolean,
  onConfirm: (permanent: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalAppPalette.current
  var deletePermanently by remember(items, recycleBinEnabled) {
    mutableStateOf(!recycleBinEnabled)
  }
  val title = if (items.size == 1) {
    "Delete \"${items.first().name}\"?"
  } else {
    "Delete ${items.size} selected items?"
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = title,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (deletePermanently) {
            "Selected items will be permanently removed and storage space freed immediately."
          } else {
            "Items will be moved to Recycle Bin on the same storage."
          },
          color = palette.textSecondary,
        )
        if (recycleBinEnabled) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { deletePermanently = !deletePermanently },
          ) {
            Checkbox(
              checked = deletePermanently,
              onCheckedChange = { deletePermanently = it },
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "Delete permanently (skip Recycle Bin)",
              color = palette.textPrimary,
              fontSize = 13.5.sp,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(deletePermanently) }) {
        Text(if (deletePermanently) "Delete Permanently" else "Move to Trash")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

private val DATE_FORMAT_LOCAL = ThreadLocal.withInitial {
  SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
}

fun formatDate(millis: Long): String {
  if (millis <= 0L) return "Unknown"
  return DATE_FORMAT_LOCAL.get()?.format(Date(millis)) ?: "Unknown"
}

@Composable
fun ExtractZipDialog(
  preview: ZipPreviewInfo,
  isExtracting: Boolean,
  hasAllFilesAccess: Boolean,
  onConfirm: (extractToWorkspace: Boolean, createSubfolder: Boolean) -> Unit,
  onRequestAllFilesAccess: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalAppPalette.current
  var extractToWorkspace by remember(preview.zipFile.absolutePath) {
    mutableStateOf(!preview.canWriteParent)
  }
  var createSubfolder by remember(preview.zipFile.absolutePath) {
    mutableStateOf(true)
  }

  AlertDialog(
    onDismissRequest = { if (!isExtracting) onDismiss() },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Outlined.Archive, contentDescription = null, tint = palette.accentCyan)
        Text(
          text = "Extract ZIP",
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = preview.zipFile.name,
          fontWeight = FontWeight.SemiBold,
          color = palette.textPrimary,
        )
        Text(
          text = "${preview.entryCount} file(s) • ${FileRepository.formatBytes(preview.totalUncompressedBytes)}",
          fontSize = 12.5.sp,
          color = palette.textSecondary,
        )

        if (preview.sampleEntries.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.iconBoxBg,
            border = BorderStroke(1.dp, palette.cardBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              preview.sampleEntries.forEach { entry ->
                Text(
                  text = "• $entry",
                  fontSize = 11.5.sp,
                  color = palette.textSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (preview.entryCount > preview.sampleEntries.size) {
                Text(
                  text = "+ ${preview.entryCount - preview.sampleEntries.size} more...",
                  fontSize = 11.sp,
                  color = palette.accentCyan,
                )
              }
            }
          }
        }

        Text("Destination", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = palette.textPrimary)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val onAccentText = if (palette.accentCyan.luminance() > 0.45f) Color(0xFF0A1418) else Color.White
          val currentSelected = !extractToWorkspace
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (currentSelected) palette.accentCyan else palette.iconBoxBg,
            border = BorderStroke(1.dp, if (currentSelected) palette.accentCyan else palette.cardBorder),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !isExtracting && preview.canWriteParent) {
                  extractToWorkspace = false
                }
                .testTag("extract_dest_current"),
          ) {
            Text(
              text = if (preview.canWriteParent) "Current Folder" else "Current (Locked)",
              color = if (currentSelected) onAccentText else palette.textPrimary.copy(alpha = if (preview.canWriteParent) 1f else 0.45f),
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            )
          }

          val wsSelected = extractToWorkspace
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (wsSelected) palette.accentCyan else palette.iconBoxBg,
            border = BorderStroke(1.dp, if (wsSelected) palette.accentCyan else palette.cardBorder),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !isExtracting) { extractToWorkspace = true }
                .testTag("extract_dest_workspace"),
          ) {
            Text(
              text = "Workspace",
              color = if (wsSelected) onAccentText else palette.textPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            )
          }
        }

        if (!preview.canWriteParent && !hasAllFilesAccess) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Current folder needs storage access.",
              fontSize = 11.5.sp,
              color = palette.textSecondary,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRequestAllFilesAccess) {
              Text("Grant")
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().clickable(enabled = !isExtracting) { createSubfolder = !createSubfolder },
        ) {
          Checkbox(
            checked = createSubfolder,
            onCheckedChange = { if (!isExtracting) createSubfolder = it },
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Create subfolder (${preview.zipFile.nameWithoutExtension}/)",
            fontSize = 12.5.sp,
            color = palette.textPrimary,
          )
        }

        if (isExtracting) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentCyan)
            Text("Extracting files...", fontSize = 12.5.sp, color = palette.textSecondary)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(extractToWorkspace, createSubfolder) },
        enabled = !isExtracting,
        modifier = Modifier.testTag("confirm_extract_zip_button"),
      ) {
        Text(if (isExtracting) "Extracting..." else "Extract")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isExtracting) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun CompressZipDialog(
  request: ZipCompressRequest,
  isCompressing: Boolean,
  hasAllFilesAccess: Boolean,
  onConfirm: (archiveName: String, saveToWorkspace: Boolean) -> Unit,
  onRequestAllFilesAccess: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalAppPalette.current
  var archiveName by remember(request.suggestedName) { mutableStateOf(request.suggestedName) }
  var saveToWorkspace by remember(request.items) { mutableStateOf(!request.canWriteParent) }

  val folderCount = remember(request.items) { request.items.count { it.isDirectory } }
  val fileCount = request.items.size - folderCount
  val summaryText = buildString {
    if (folderCount > 0) append("$folderCount folder(s)")
    if (folderCount > 0 && fileCount > 0) append(" • ")
    if (fileCount > 0) append("$fileCount file(s)")
  }

  AlertDialog(
    onDismissRequest = { if (!isCompressing) onDismiss() },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Outlined.Archive, contentDescription = null, tint = palette.accentCyan)
        Text(
          text = "Compress to ZIP",
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (request.items.size == 1) request.items.first().name else "${request.items.size} selected items",
          fontWeight = FontWeight.SemiBold,
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (summaryText.isNotEmpty()) {
          Text(
            text = summaryText,
            fontSize = 12.5.sp,
            color = palette.textSecondary,
          )
        }

        OutlinedTextField(
          value = archiveName,
          onValueChange = { archiveName = it },
          singleLine = true,
          enabled = !isCompressing,
          label = { Text("ZIP file name") },
          modifier = Modifier.fillMaxWidth().testTag("compress_zip_name_input"),
        )

        Text("Destination", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = palette.textPrimary)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val onAccentText = if (palette.accentCyan.luminance() > 0.45f) Color(0xFF0A1418) else Color.White
          val currentSelected = !saveToWorkspace
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (currentSelected) palette.accentCyan else palette.iconBoxBg,
            border = BorderStroke(1.dp, if (currentSelected) palette.accentCyan else palette.cardBorder),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !isCompressing && request.canWriteParent) {
                  saveToWorkspace = false
                }
                .testTag("compress_dest_current"),
          ) {
            Text(
              text = if (request.canWriteParent) "Current Folder" else "Current (Locked)",
              color = if (currentSelected) onAccentText else palette.textPrimary.copy(alpha = if (request.canWriteParent) 1f else 0.45f),
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            )
          }

          val wsSelected = saveToWorkspace
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (wsSelected) palette.accentCyan else palette.iconBoxBg,
            border = BorderStroke(1.dp, if (wsSelected) palette.accentCyan else palette.cardBorder),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !isCompressing) { saveToWorkspace = true }
                .testTag("compress_dest_workspace"),
          ) {
            Text(
              text = "Workspace",
              color = if (wsSelected) onAccentText else palette.textPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            )
          }
        }

        if (!request.canWriteParent && !hasAllFilesAccess) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Current folder needs storage access.",
              fontSize = 11.5.sp,
              color = palette.textSecondary,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRequestAllFilesAccess) {
              Text("Grant")
            }
          }
        }

        if (isCompressing) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentCyan)
            Text("Creating ZIP archive...", fontSize = 12.5.sp, color = palette.textSecondary)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(archiveName.trim(), saveToWorkspace) },
        enabled = !isCompressing && archiveName.isNotBlank(),
        modifier = Modifier.testTag("confirm_compress_zip_button"),
      ) {
        Text(if (isCompressing) "Compressing..." else "Compress")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isCompressing) {
        Text("Cancel")
      }
    },
  )
}

