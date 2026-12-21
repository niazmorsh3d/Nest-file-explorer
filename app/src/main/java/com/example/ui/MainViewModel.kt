package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
import com.example.data.CleanReport
import com.example.data.ClipboardMode
import com.example.data.FileCategory
import com.example.data.FileClipboard
import com.example.data.FileItem
import com.example.data.FileOperationController
import com.example.data.FileOperationKind
import com.example.data.FileOperationService
import com.example.data.FileRepository
import com.example.data.FileTransferProgress
import com.example.data.InstalledAppInfo
import com.example.data.LibraryCategory
import com.example.data.LocalWifiFileServer
import com.example.data.MainTab
import com.example.data.OpenWithCandidate
import com.example.data.OpenWithPreferences
import com.example.data.OpenWithRequest
import com.example.data.RecycleBinItem
import com.example.data.SortOption
import com.example.data.StartupDirectory
import com.example.data.StorageStats
import com.example.data.ThemePreferencesRepository
import com.example.data.UserPreferences
import com.example.data.WifiServerState
import com.example.data.ZipCompressRequest
import com.example.data.ZipPreviewInfo
import com.example.player.AudioPlayerManager
import com.example.player.AudioPlayerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

enum class StorageRootKind {
  INTERNAL,
  SD_CARD,
  DOWNLOADS,
  WORKSPACE,
  LOCKER,
  FOLDER,
}

sealed interface FilesDestination {
  data object LocationsRoot : FilesDestination
  data class DirectoryBrowser(
    val directory: File,
    val rootTitle: String,
    val rootDirectory: File = directory,
    val rootKind: StorageRootKind = StorageRootKind.FOLDER,
  ) : FilesDestination
  data class CategoryBrowser(val category: LibraryCategory) : FilesDestination
  data object AppsManager : FilesDestination
  data object RecycleBin : FilesDestination
  data class SearchResults(val query: String) : FilesDestination
}

sealed interface ActiveViewer {
  data class PictureViewer(val images: List<FileItem>, val initialIndex: Int) : ActiveViewer
  data class TextEditor(val file: File, val initialContent: String) : ActiveViewer
}

data class MountedSafFolder(
  val name: String,
  val uri: Uri,
)

@Immutable
data class MainUiState(
  val currentTab: MainTab = MainTab.HOME,
  val filesDestination: FilesDestination = FilesDestination.LocationsRoot,
  val storageStats: StorageStats = StorageStats(),
  val hasAllFilesAccess: Boolean = false,
  val showLaunchStoragePermissionPrompt: Boolean = false,
  val hasSdCard: Boolean = false,
  val directoryFiles: List<FileItem> = emptyList(),
  val isLoadingDirectory: Boolean = false,
  val selectedPaths: Set<String> = emptySet(),
  val clipboard: FileClipboard? = null,
  val categoryFiles: List<FileItem> = emptyList(),
  val isLoadingCategory: Boolean = false,
  val libraryCounts: Map<LibraryCategory, Int> = emptyMap(),
  val installedApps: List<InstalledAppInfo> = emptyList(),
  val includeSystemApps: Boolean = false,
  val isLoadingApps: Boolean = false,
  val recycleBinItems: List<RecycleBinItem> = emptyList(),
  val searchQuery: String = "",
  val searchResults: List<FileItem> = emptyList(),
  val activeViewer: ActiveViewer? = null,
  val showCleanSheet: Boolean = false,
  val cleanReport: CleanReport? = null,
  val isAnalyzingClean: Boolean = false,
  val mountedSafFolders: List<MountedSafFolder> = emptyList(),
  val pendingExtractZip: ZipPreviewInfo? = null,
  val isExtractingZip: Boolean = false,
  val pendingCompressZip: ZipCompressRequest? = null,
  val isCompressingZip: Boolean = false,
  val pendingRenameItem: FileItem? = null,
  val pendingPropertiesItems: List<FileItem> = emptyList(),
  val pendingDeleteItems: List<FileItem> = emptyList(),
  val pendingApkPermissionFile: File? = null,
  val pendingOpenWithRequest: OpenWithRequest? = null,
  val transferProgress: FileTransferProgress? = null,
  val isRefreshing: Boolean = false,
  val isRestrictedDirectory: Boolean = false,
  val isAndroidDataOrObbRoot: Boolean = false,
  val hasSafGrantForCurrentDir: Boolean = false,
  val snackbarMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  val repository = FileRepository(application)
  private val prefsRepo = ThemePreferencesRepository(application)
  private val openWithPrefs = OpenWithPreferences(application)
  val audioPlayer = AudioPlayerManager.getInstance(application)
  private val wifiServer = LocalWifiFileServer(application)

  private val initialPrefsSnapshot = prefsRepo.readInitialPreferences()

  val userPreferences: StateFlow<UserPreferences> =
    prefsRepo.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = initialPrefsSnapshot,
    )

  val audioState: StateFlow<AudioPlayerState> = audioPlayer.state
  val wifiServerState: StateFlow<WifiServerState> = wifiServer.state

  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private var lastDirectoryRoot: File = repository.getMainStorageRoot()
  private var lastDirectoryRootKind: StorageRootKind = StorageRootKind.INTERNAL
  private var awaitingInstallPermissionFor: File? = null
  private val transferCancelFlag = AtomicBoolean(false)
  private val zipCancelFlag = AtomicBoolean(false)

  val transferProgressState: StateFlow<FileTransferProgress?> = FileOperationController.transferProgress
  val isTransferMinimizedState: StateFlow<Boolean> = FileOperationController.isTransferMinimized
  val zipProgressState: StateFlow<FileTransferProgress?> = FileOperationController.zipProgress
  val isZipMinimizedState: StateFlow<Boolean> = FileOperationController.isZipMinimized

  init {
    FileOperationController.registerCancelHandlers(
      cancelTransfer = ::cancelFileTransfer,
      cancelZip = ::cancelZipCompress,
    )
    val initialAccess = repository.hasAllFilesAccess()
    val persistedSaf = repository.saf.getPersistedFolderEntries()
      .map { (name, uri) -> MountedSafFolder(name = name, uri = uri) }
    _uiState.update {
      it.copy(
        hasAllFilesAccess = initialAccess,
        showLaunchStoragePermissionPrompt = !initialAccess,
        mountedSafFolders = persistedSaf,
      )
    }
    when (initialPrefsSnapshot.startupDirectory) {
      StartupDirectory.INTERNAL -> openMainStorage()
      StartupDirectory.EXTERNAL -> {
        val sd = repository.getSdCardRoot()
        if (sd != null) {
          lastDirectoryRoot = sd
          lastDirectoryRootKind = StorageRootKind.SD_CARD
          openDirectory(sd, "SD Card", sd, StorageRootKind.SD_CARD)
        } else {
          postMessage("External storage (SD Card) not detected; showing Home.")
        }
      }
      StartupDirectory.HOME -> Unit
    }
    viewModelScope.launch {
      repository.ensureStarterWorkspace()
      repository.cleanupStaleShareCache()
      refreshAllStats(includeLibraryCounts = true)
    }
  }

  fun dismissLaunchStoragePermissionPrompt() {
    _uiState.update { it.copy(showLaunchStoragePermissionPrompt = false) }
  }

  fun onStoragePermissionReturned() {
    val hasAccess = repository.hasAllFilesAccess()
    val prev = _uiState.value.hasAllFilesAccess
    if (hasAccess != prev) {
      _uiState.update {
        it.copy(
          hasAllFilesAccess = hasAccess,
          showLaunchStoragePermissionPrompt = if (hasAccess) false else it.showLaunchStoragePermissionPrompt,
        )
      }
      if (hasAccess) {
        reloadCurrentView()
        refreshAllStats(includeLibraryCounts = true)
      }
    }
  }

  fun refreshAllStats(includeLibraryCounts: Boolean = false) {
    viewModelScope.launch {
      val stats = repository.getStorageStats()
      val hasAccess = repository.hasAllFilesAccess()
      val sdRoot = repository.getSdCardRoot()
      val counts = if (includeLibraryCounts || _uiState.value.libraryCounts.isEmpty()) {
        repository.getLibraryCounts()
      } else {
        _uiState.value.libraryCounts
      }
      _uiState.update {
        it.copy(
          storageStats = stats,
          hasAllFilesAccess = hasAccess,
          hasSdCard = sdRoot != null,
          libraryCounts = counts,
        )
      }
    }
  }

  fun selectTab(tab: MainTab) {
    _uiState.update {
      it.copy(
        currentTab = tab,
        selectedPaths = emptySet(),
      )
    }
    if (tab == MainTab.HOME) {
      refreshAllStats(includeLibraryCounts = true)
    }
  }

  fun goHome() {
    selectTab(MainTab.HOME)
  }

  fun toggleGridView() {
    viewModelScope.launch {
      prefsRepo.setGridView(!userPreferences.value.isGridView)
    }
  }

  fun setGridView(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.setGridView(enabled)
    }
  }

  fun setGridColumns(columns: Int) {
    viewModelScope.launch {
      prefsRepo.setGridColumns(columns)
    }
  }

  fun toggleShowHiddenFiles() {
    viewModelScope.launch {
      prefsRepo.setShowHiddenFiles(!userPreferences.value.showHiddenFiles)
      reloadCurrentView()
    }
  }

  fun setSortOption(sort: SortOption) {
    _uiState.update { state ->
      state.copy(
        directoryFiles = repository.sortFileItems(state.directoryFiles, sort),
        categoryFiles = repository.sortFileItems(state.categoryFiles, sort),
        searchResults = repository.sortFileItems(state.searchResults, sort),
      )
    }
    viewModelScope.launch {
      prefsRepo.setSortOption(sort)
      reloadCurrentView()
    }
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch {
      prefsRepo.setThemeMode(mode)
    }
  }

  fun setCustomThemeColor(argb: Long?) {
    viewModelScope.launch {
      prefsRepo.setCustomThemeColor(argb)
    }
  }

  fun setCustomFolderColor(argb: Long?) {
    viewModelScope.launch {
      prefsRepo.setCustomFolderColor(argb)
    }
  }

  fun setCustomBackgroundColor(argb: Long?) {
    viewModelScope.launch {
      prefsRepo.setCustomBackgroundColor(argb)
    }
  }

  fun toggleBuiltInImageViewer() {
    viewModelScope.launch {
      prefsRepo.setUseBuiltInImageViewer(!userPreferences.value.useBuiltInImageViewer)
    }
  }

  fun toggleBuiltInAudioPlayer() {
    viewModelScope.launch {
      val next = !userPreferences.value.useBuiltInAudioPlayer
      prefsRepo.setUseBuiltInAudioPlayer(next)
      if (!next && audioState.value.currentTrack != null) {
        audioPlayer.stopAndDismiss()
      }
    }
  }

  fun setStartupDirectory(directory: StartupDirectory) {
    viewModelScope.launch {
      prefsRepo.setStartupDirectory(directory)
    }
  }

  fun toggleRecycleBinEnabled() {
    viewModelScope.launch {
      val next = !userPreferences.value.recycleBinEnabled
      prefsRepo.setRecycleBinEnabled(next)
      if (!next && _uiState.value.filesDestination is FilesDestination.RecycleBin) {
        _uiState.update { it.copy(filesDestination = FilesDestination.LocationsRoot) }
      }
    }
  }

  // --- Navigation into Storage / Categories ---

  fun openMainStorage() {
    val root = repository.getMainStorageRoot()
    lastDirectoryRoot = root
    lastDirectoryRootKind = StorageRootKind.INTERNAL
    openDirectory(root, "Internal Storage", root, StorageRootKind.INTERNAL)
  }

  fun openAppWorkspace() {
    val ws = repository.appWorkspaceDir
    lastDirectoryRoot = ws
    lastDirectoryRootKind = StorageRootKind.WORKSPACE
    openDirectory(ws, "Workspace", ws, StorageRootKind.WORKSPACE)
  }

  fun openLocker() {
    val locker = repository.lockerDir
    lastDirectoryRoot = locker
    lastDirectoryRootKind = StorageRootKind.LOCKER
    openDirectory(locker, "Private Locker", locker, StorageRootKind.LOCKER)
  }

  fun openSdCard() {
    val sd = repository.getSdCardRoot()
    if (sd != null) {
      lastDirectoryRoot = sd
      lastDirectoryRootKind = StorageRootKind.SD_CARD
      openDirectory(sd, "SD Card", sd, StorageRootKind.SD_CARD)
    } else {
      postMessage("No physical SD Card detected. You can mount an external drive below.")
    }
  }

  fun openDownloads() {
    val dl = repository.getDownloadsDir()
    lastDirectoryRoot = dl
    lastDirectoryRootKind = StorageRootKind.DOWNLOADS
    openDirectory(dl, "Downloads", dl, StorageRootKind.DOWNLOADS)
  }

  fun openDirectory(
    directory: File,
    rootTitle: String? = null,
    rootDirectory: File? = null,
    rootKind: StorageRootKind? = null,
  ) {
    val currentDest = _uiState.value.filesDestination as? FilesDestination.DirectoryBrowser
    val title = rootTitle ?: currentDest?.rootTitle ?: directory.name
    val resolvedRoot = rootDirectory ?: currentDest?.rootDirectory ?: lastDirectoryRoot
    val resolvedKind = rootKind ?: currentDest?.rootKind ?: lastDirectoryRootKind
    lastDirectoryRoot = resolvedRoot
    lastDirectoryRootKind = resolvedKind

    val isRestricted = repository.saf.isAndroidRestrictedPath(directory)
    val isDataOrObbRoot = repository.saf.isAndroidDataOrObbRoot(directory)
    val hasSafGrant = repository.saf.findPersistedTreeFor(directory) != null

    _uiState.update {
      it.copy(
        currentTab = MainTab.FILES,
        filesDestination = FilesDestination.DirectoryBrowser(
          directory = directory,
          rootTitle = title,
          rootDirectory = resolvedRoot,
          rootKind = resolvedKind,
        ),
        isLoadingDirectory = true,
        selectedPaths = emptySet(),
        isRestrictedDirectory = isRestricted,
        isAndroidDataOrObbRoot = isDataOrObbRoot,
        hasSafGrantForCurrentDir = hasSafGrant,
      )
    }
    viewModelScope.launch {
      val prefs = userPreferences.value
      val files = repository.listFiles(directory, prefs.showHiddenFiles, prefs.sortOption)
      val grantNow = repository.saf.findPersistedTreeFor(directory) != null
      _uiState.update {
        it.copy(
          directoryFiles = files,
          isLoadingDirectory = false,
          hasAllFilesAccess = repository.hasAllFilesAccess(),
          isRestrictedDirectory = repository.saf.isAndroidRestrictedPath(directory),
          isAndroidDataOrObbRoot = repository.saf.isAndroidDataOrObbRoot(directory),
          hasSafGrantForCurrentDir = grantNow,
        )
      }
    }
  }

  fun openLibraryCategory(category: LibraryCategory) {
    _uiState.update {
      it.copy(
        currentTab = MainTab.FILES,
        filesDestination = FilesDestination.CategoryBrowser(category),
        isLoadingCategory = true,
        selectedPaths = emptySet(),
      )
    }
    viewModelScope.launch {
      val files = repository.sortFileItems(
        repository.listLibraryFiles(category),
        userPreferences.value.sortOption,
      )
      _uiState.update { it.copy(categoryFiles = files, isLoadingCategory = false) }
    }
  }

  fun openAppsManager() {
    _uiState.update {
      it.copy(
        currentTab = MainTab.FILES,
        filesDestination = FilesDestination.AppsManager,
        isLoadingApps = true,
      )
    }
    loadApps(_uiState.value.includeSystemApps)
  }

  fun toggleIncludeSystemApps() {
    val next = !_uiState.value.includeSystemApps
    _uiState.update { it.copy(includeSystemApps = next, isLoadingApps = true) }
    loadApps(next)
  }

  private fun loadApps(includeSystem: Boolean) {
    viewModelScope.launch {
      val apps = repository.listInstalledApps(includeSystem)
      _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
    }
  }

  fun openRecycleBin() {
    if (!userPreferences.value.recycleBinEnabled) {
      postMessage("Recycle Bin is turned off in Settings")
      return
    }
    _uiState.update {
      it.copy(
        currentTab = MainTab.FILES,
        filesDestination = FilesDestination.RecycleBin,
      )
    }
    reloadRecycleBin()
  }

  private fun reloadRecycleBin() {
    viewModelScope.launch {
      val items = repository.listRecycleBinItems()
      _uiState.update { it.copy(recycleBinItems = items) }
      refreshAllStats()
    }
  }

  fun navigateUpInFiles(): Boolean {
    if (_uiState.value.selectedPaths.isNotEmpty()) {
      _uiState.update { it.copy(selectedPaths = emptySet()) }
      return true
    }
    return when (val dest = _uiState.value.filesDestination) {
      is FilesDestination.LocationsRoot -> false
      is FilesDestination.DirectoryBrowser -> {
        val parent = dest.directory.parentFile
        val isAtRoot = dest.directory.absolutePath == dest.rootDirectory.absolutePath ||
          dest.directory.absolutePath == repository.appWorkspaceDir.absolutePath ||
          dest.directory.absolutePath == repository.lockerDir.absolutePath ||
          dest.directory.absolutePath == repository.getMainStorageRoot().absolutePath ||
          dest.directory.absolutePath == repository.getDownloadsDir().absolutePath ||
          parent == null || !parent.canRead()
        if (isAtRoot) {
          _uiState.update {
            it.copy(
              currentTab = MainTab.HOME,
              filesDestination = FilesDestination.LocationsRoot,
            )
          }
          refreshAllStats(includeLibraryCounts = true)
        } else {
          openDirectory(parent, dest.rootTitle, dest.rootDirectory, dest.rootKind)
        }
        true
      }
      is FilesDestination.CategoryBrowser,
      is FilesDestination.AppsManager,
      is FilesDestination.RecycleBin,
      is FilesDestination.SearchResults -> {
        _uiState.update {
          it.copy(
            currentTab = MainTab.HOME,
            filesDestination = FilesDestination.LocationsRoot,
            searchQuery = "",
          )
        }
        refreshAllStats(includeLibraryCounts = true)
        true
      }
    }
  }

  // --- Search ---

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
    if (query.isBlank()) {
      _uiState.update { it.copy(searchResults = emptyList()) }
      return
    }
    viewModelScope.launch {
      val rawResults = repository.searchFiles(
        root = repository.getMainStorageRoot(),
        query = query,
        showHidden = userPreferences.value.showHiddenFiles,
      )
      val results = repository.sortFileItems(rawResults, userPreferences.value.sortOption)
      _uiState.update {
        it.copy(searchResults = results)
      }
    }
  }

  fun submitSearchToFilesTab() {
    val q = _uiState.value.searchQuery.trim()
    if (q.isEmpty()) return
    _uiState.update {
      it.copy(
        currentTab = MainTab.FILES,
        filesDestination = FilesDestination.SearchResults(q),
      )
    }
  }

  // --- File Selection & Operations ---

  fun toggleFileSelection(path: String) {
    _uiState.update { state ->
      val next = state.selectedPaths.toMutableSet()
      if (!next.add(path)) next.remove(path)
      state.copy(selectedPaths = next)
    }
  }

  fun clearSelection() {
    _uiState.update { it.copy(selectedPaths = emptySet()) }
  }

  fun selectAllInCurrentDir() {
    _uiState.update { state ->
      state.copy(selectedPaths = state.directoryFiles.map { it.path }.toSet())
    }
  }

  fun createFolder(name: String) {
    val dir = (_uiState.value.filesDestination as? FilesDestination.DirectoryBrowser)?.directory
      ?: repository.appWorkspaceDir
    viewModelScope.launch {
      repository.createFolderSafOrFile(dir, name)
        .onSuccess {
          postMessage("Created folder \"$name\"")
          reloadCurrentView()
        }
        .onFailure { postMessage(it.message ?: "Unable to create folder") }
    }
  }

  fun createAndOpenTextFile(name: String) {
    val dir = (_uiState.value.filesDestination as? FilesDestination.DirectoryBrowser)?.directory
      ?: repository.appWorkspaceDir
    viewModelScope.launch {
      repository.createTextFileSafOrFile(dir, name, "")
        .onSuccess { file ->
          reloadCurrentView()
          openTextFile(file)
        }
        .onFailure { postMessage(it.message ?: "Unable to create file") }
    }
  }

  fun requestRename(item: FileItem) {
    _uiState.update { it.copy(pendingRenameItem = item) }
  }

  fun dismissRename() {
    _uiState.update { it.copy(pendingRenameItem = null) }
  }

  fun requestProperties(items: List<FileItem>) {
    if (items.isNotEmpty()) {
      _uiState.update { it.copy(pendingPropertiesItems = items) }
    }
  }

  fun requestProperties(item: FileItem) {
    requestProperties(listOf(item))
  }

  fun dismissProperties() {
    _uiState.update { it.copy(pendingPropertiesItems = emptyList()) }
  }

  fun renameFile(item: FileItem, newName: String) {
    viewModelScope.launch {
      repository.renameFileItem(item, newName)
        .onSuccess {
          _uiState.update { it.copy(pendingRenameItem = null, selectedPaths = emptySet()) }
          postMessage("Renamed to \"$newName\"")
          reloadCurrentView()
        }
        .onFailure { postMessage(it.message ?: "Rename failed") }
    }
  }

  fun setClipboard(items: List<FileItem>, mode: ClipboardMode) {
    _uiState.update {
      it.copy(
        clipboard = FileClipboard(items, mode),
        selectedPaths = emptySet(),
      )
    }
    postMessage("${items.size} item(s) ready to ${if (mode == ClipboardMode.COPY) "copy" else "move"}")
  }

  fun cancelFileTransfer() {
    transferCancelFlag.set(true)
  }

  fun minimizeFileTransfer() {
    FileOperationController.setTransferMinimized(getApplication(), true)
  }

  fun expandFileTransfer() {
    FileOperationController.setTransferMinimized(getApplication(), false)
  }

  fun cancelZipCompress() {
    zipCancelFlag.set(true)
  }

  fun minimizeZipCompress() {
    FileOperationController.setZipMinimized(getApplication(), true)
  }

  fun expandZipCompress() {
    FileOperationController.setZipMinimized(getApplication(), false)
  }

  fun expandOperationFromNotification(op: String?) {
    FileOperationController.expandFromNotification(op)
  }

  fun pasteClipboardHere() {
    val cb = _uiState.value.clipboard ?: return
    val target = (_uiState.value.filesDestination as? FilesDestination.DirectoryBrowser)?.directory ?: return
    val isMove = cb.mode == ClipboardMode.MOVE
    transferCancelFlag.set(false)
    val transferFinished = AtomicBoolean(false)
    val initialProgress = FileTransferProgress(
      isMove = isMove,
      currentFileName = cb.files.firstOrNull()?.name.orEmpty(),
      completedFiles = 0,
      totalFiles = cb.files.size.coerceAtLeast(1),
      copiedBytes = 0L,
      totalBytes = cb.files.sumOf { f -> if (f.isDirectory) 0L else f.sizeBytes },
      kind = if (isMove) FileOperationKind.MOVE else FileOperationKind.COPY,
    )
    FileOperationController.updateTransfer(initialProgress)
    _uiState.update { it.copy(clipboard = null, transferProgress = initialProgress) }
    viewModelScope.launch {
      var completionTitle: String? = null
      var completionMessage: String? = null
      var wasMinimized = false
      var shouldRefreshStats = false
      try {
        val hasSafItems = cb.files.any { it.contentUri != null || repository.saf.isAndroidRestrictedPath(it.file) }
        if (hasSafItems) {
          var totalCount = 0
          var lastError: Throwable? = null
          for (item in cb.files) {
            if (transferCancelFlag.get()) {
              lastError = Exception("Transfer cancelled")
              break
            }
            val res = if (item.contentUri != null || repository.saf.isAndroidRestrictedPath(item.file)) {
              repository.copySafItemToDirectory(item, target, isMove)
            } else {
              repository.copyOrMoveFiles(listOf(item.file), target, isMove, { transferCancelFlag.get() }) { progress ->
                if (!transferFinished.get()) {
                  FileOperationController.updateTransfer(progress)
                  _uiState.update { state -> state.copy(transferProgress = progress) }
                }
              }
            }
            res.onSuccess { totalCount += it }.onFailure { lastError = it }
          }
          val msg = if (lastError != null && totalCount == 0) {
            lastError?.message ?: "Operation failed"
          } else {
            shouldRefreshStats = true
            "${if (isMove) "Moved" else "Copied"} $totalCount item(s)"
          }
          completionTitle = if (lastError != null && totalCount == 0) "Transfer stopped" else if (isMove) "Move complete" else "Copy complete"
          completionMessage = msg
        } else {
          repository.copyOrMoveFiles(
            items = cb.files.map { it.file },
            targetDir = target,
            move = isMove,
            isCancelled = { transferCancelFlag.get() },
            onProgress = { progress ->
              if (!transferFinished.get()) {
                FileOperationController.updateTransfer(progress)
                _uiState.update { state -> state.copy(transferProgress = progress) }
              }
            },
          ).onSuccess { count ->
            shouldRefreshStats = true
            completionTitle = if (isMove) "Move complete" else "Copy complete"
            completionMessage = "${if (isMove) "Moved" else "Copied"} $count item(s)"
          }.onFailure { err ->
            completionTitle = "Transfer stopped"
            completionMessage = err.message ?: "Operation failed"
          }
        }
      } catch (e: Exception) {
        completionTitle = "Transfer stopped"
        completionMessage = e.message ?: "Operation failed"
      } finally {
        transferFinished.set(true)
        wasMinimized = FileOperationController.isTransferMinimized.value
        FileOperationController.updateTransfer(null)
        _uiState.update { it.copy(clipboard = null, transferProgress = null) }
      }
      completionMessage?.let { msg ->
        postMessage(msg)
        if (wasMinimized) {
          FileOperationService.postCompletionNotification(
            context = getApplication(),
            isZip = false,
            title = completionTitle ?: if (isMove) "Move complete" else "Copy complete",
            message = msg,
          )
        }
      }
      reloadCurrentView()
      if (shouldRefreshStats) {
        refreshAllStats()
      }
    }
  }

  fun clearClipboard() {
    _uiState.update { it.copy(clipboard = null) }
  }

  fun moveToLocker(items: List<FileItem>) {
    transferCancelFlag.set(false)
    val initialProgress = FileTransferProgress(
      isMove = true,
      currentFileName = items.firstOrNull()?.name.orEmpty(),
      completedFiles = 0,
      totalFiles = items.size.coerceAtLeast(1),
      copiedBytes = 0L,
      totalBytes = items.sumOf { f -> if (f.isDirectory) 0L else f.sizeBytes },
      kind = FileOperationKind.MOVE,
    )
    FileOperationController.updateTransfer(initialProgress)
    _uiState.update { it.copy(transferProgress = initialProgress) }
    viewModelScope.launch {
      repository.copyOrMoveFiles(
        items = items.map { it.file },
        targetDir = repository.lockerDir,
        move = true,
        isCancelled = { transferCancelFlag.get() },
        onProgress = { progress ->
          FileOperationController.updateTransfer(progress)
          _uiState.update { state -> state.copy(transferProgress = progress) }
        },
      ).onSuccess { count ->
        val wasMinimized = FileOperationController.isTransferMinimized.value
        FileOperationController.updateTransfer(null)
        _uiState.update { it.copy(selectedPaths = emptySet(), transferProgress = null) }
        val msg = "Moved $count item(s) to Private Locker"
        postMessage(msg)
        if (wasMinimized) {
          FileOperationService.postCompletionNotification(
            context = getApplication(),
            isZip = false,
            title = "Move complete",
            message = msg,
          )
        }
        reloadCurrentView()
        refreshAllStats()
      }.onFailure { err ->
        val wasMinimized = FileOperationController.isTransferMinimized.value
        FileOperationController.updateTransfer(null)
        _uiState.update { it.copy(transferProgress = null) }
        val msg = err.message ?: "Unable to move to Locker"
        postMessage(msg)
        if (wasMinimized) {
          FileOperationService.postCompletionNotification(
            context = getApplication(),
            isZip = false,
            title = "Transfer stopped",
            message = msg,
          )
        }
        reloadCurrentView()
      }
    }
  }

  fun requestDelete(items: List<FileItem>) {
    if (items.isNotEmpty()) {
      _uiState.update { it.copy(pendingDeleteItems = items) }
    }
  }

  fun dismissDeleteDialog() {
    _uiState.update { it.copy(pendingDeleteItems = emptyList()) }
  }

  fun confirmDelete(items: List<FileItem>, permanent: Boolean) {
    _uiState.update { it.copy(pendingDeleteItems = emptyList()) }
    val files = items.map { it.file }
    val hasSafItems = items.any { it.contentUri != null || repository.saf.isAndroidRestrictedPath(it.file) }
    viewModelScope.launch {
      if (hasSafItems) {
        repository.deleteFileItemsPermanently(items)
          .onSuccess { count ->
            _uiState.update { it.copy(selectedPaths = emptySet()) }
            postMessage("Deleted $count item(s)")
            reloadCurrentView()
          }
          .onFailure { postMessage(it.message ?: "Delete failed") }
      } else if (!permanent && userPreferences.value.recycleBinEnabled) {
        repository.moveToRecycleBin(files)
          .onSuccess { count ->
            _uiState.update { it.copy(selectedPaths = emptySet()) }
            postMessage("Moved $count item(s) to Recycle Bin")
            reloadCurrentView()
          }
          .onFailure { postMessage(it.message ?: "Delete failed") }
      } else {
        repository.deleteFilesPermanently(files)
          .onSuccess { count ->
            _uiState.update { it.copy(selectedPaths = emptySet()) }
            postMessage("Deleted $count item(s)")
            reloadCurrentView()
          }
          .onFailure { postMessage(it.message ?: "Delete failed") }
      }
    }
  }

  fun moveSelectedToRecycleBin(items: List<FileItem>) {
    requestDelete(items)
  }

  fun extractArchive(item: FileItem) {
    viewModelScope.launch {
      repository.inspectZip(item.file)
        .onSuccess { preview ->
          _uiState.update { it.copy(pendingExtractZip = preview, isExtractingZip = false) }
        }
        .onFailure {
          postMessage(it.message ?: "Unable to read ${item.name}")
        }
    }
  }

  fun dismissZipExtractDialog() {
    if (_uiState.value.isExtractingZip) return
    _uiState.update { it.copy(pendingExtractZip = null) }
  }

  fun confirmExtractZip(
    zipFile: File,
    extractToWorkspace: Boolean,
    createSubfolder: Boolean,
  ) {
    val targetDir = if (extractToWorkspace) {
      repository.getExtractedWorkspaceDir()
    } else {
      zipFile.parentFile ?: repository.getExtractedWorkspaceDir()
    }
    _uiState.update { it.copy(isExtractingZip = true) }
    viewModelScope.launch {
      repository.extractZip(zipFile, targetDir, createSubfolder)
        .onSuccess { result ->
          _uiState.update { it.copy(pendingExtractZip = null, isExtractingZip = false) }
          postMessage("Extracted ${result.extractedFiles} file(s) to ${result.outputDirectory.name}")
          openDirectory(result.outputDirectory)
          refreshAllStats()
        }
        .onFailure { err ->
          _uiState.update { it.copy(isExtractingZip = false) }
          postMessage(err.message ?: "Unable to extract archive")
        }
    }
  }

  fun requestCompressZip(items: List<FileItem>) {
    if (items.isEmpty()) return
    val suggestedName = if (items.size == 1) {
      val item = items.first()
      val base = if (item.isDirectory) item.name else item.file.nameWithoutExtension.ifBlank { item.name }
      "$base.zip"
    } else {
      val parentName = items.first().file.parentFile?.name?.takeIf { it.isNotBlank() } ?: "Archive"
      "${parentName}_bundle.zip"
    }
    val canWriteParent = items.first().file.parentFile?.canWrite() == true
    _uiState.update {
      it.copy(
        pendingCompressZip = ZipCompressRequest(
          items = items,
          suggestedName = suggestedName,
          canWriteParent = canWriteParent,
        ),
        isCompressingZip = false,
      )
    }
  }

  fun dismissCompressZipDialog() {
    if (_uiState.value.isCompressingZip) return
    _uiState.update { it.copy(pendingCompressZip = null) }
  }

  fun confirmCompressZip(
    items: List<FileItem>,
    archiveName: String,
    saveToWorkspace: Boolean,
  ) {
    val parentDir = items.firstOrNull()?.file?.parentFile
    val targetDir = if (saveToWorkspace || parentDir == null) {
      repository.appWorkspaceDir
    } else {
      parentDir
    }
    val cleanBase = archiveName.trim()
      .replace("/", "_")
      .replace("\\", "_")
      .ifBlank { "archive" }
    val finalName = if (cleanBase.lowercase().endsWith(".zip")) cleanBase else "$cleanBase.zip"
    zipCancelFlag.set(false)
    val initialProgress = FileTransferProgress(
      isMove = false,
      currentFileName = items.firstOrNull()?.name.orEmpty(),
      completedFiles = 0,
      totalFiles = items.size.coerceAtLeast(1),
      copiedBytes = 0L,
      totalBytes = items.sumOf { f -> if (f.isDirectory) 0L else f.sizeBytes },
      kind = FileOperationKind.ZIP,
      label = finalName,
    )
    FileOperationController.updateZip(initialProgress)
    _uiState.update {
      it.copy(
        pendingCompressZip = null,
        isCompressingZip = true,
        selectedPaths = emptySet(),
      )
    }
    viewModelScope.launch {
      repository.compressToZip(
        sources = items.map { it.file },
        destDir = targetDir,
        archiveName = finalName,
        isCancelled = { zipCancelFlag.get() },
        onProgress = { progress ->
          FileOperationController.updateZip(progress)
        },
      ).onSuccess { result ->
        val wasMinimized = FileOperationController.isZipMinimized.value
        FileOperationController.updateZip(null)
        _uiState.update {
          it.copy(
            pendingCompressZip = null,
            isCompressingZip = false,
            selectedPaths = emptySet(),
          )
        }
        val msg = "Created ${result.zipFile.name} (${result.fileCount} file(s))"
        postMessage(msg)
        if (wasMinimized) {
          FileOperationService.postCompletionNotification(
            context = getApplication(),
            isZip = true,
            title = "ZIP created",
            message = msg,
          )
        }
        val currentDir = (_uiState.value.filesDestination as? FilesDestination.DirectoryBrowser)?.directory
        if (currentDir?.absolutePath == targetDir.absolutePath) {
          reloadCurrentView()
        } else {
          openDirectory(targetDir, targetDir.name, targetDir, StorageRootKind.WORKSPACE)
        }
        refreshAllStats()
      }.onFailure { err ->
        val wasMinimized = FileOperationController.isZipMinimized.value
        FileOperationController.updateZip(null)
        _uiState.update { it.copy(isCompressingZip = false) }
        val msg = err.message ?: "Unable to compress to ZIP"
        postMessage(msg)
        if (wasMinimized) {
          FileOperationService.postCompletionNotification(
            context = getApplication(),
            isZip = true,
            title = "ZIP stopped",
            message = msg,
          )
        }
      }
    }
  }

  fun restoreRecycleItem(item: RecycleBinItem) {
    viewModelScope.launch {
      repository.restoreFromRecycleBin(item)
        .onSuccess {
          postMessage("Restored \"${item.originalName}\"")
          reloadRecycleBin()
        }
        .onFailure { postMessage(it.message ?: "Restore failed") }
    }
  }

  fun deleteRecycleItemPermanently(item: RecycleBinItem) {
    viewModelScope.launch {
      repository.deletePermanently(item)
        .onSuccess {
          postMessage("Permanently deleted \"${item.originalName}\"")
          reloadRecycleBin()
        }
        .onFailure { postMessage(it.message ?: "Delete failed") }
    }
  }

  fun emptyRecycleBin() {
    viewModelScope.launch {
      repository.emptyRecycleBin()
        .onSuccess { count ->
          postMessage("Emptied $count item(s) from Recycle Bin")
          reloadRecycleBin()
        }
    }
  }

  // --- Opening Files in Built-in Viewers ---

  fun openFileItem(item: FileItem, siblingPool: List<FileItem>, callerContext: Context? = null) {
    if (item.isDirectory) {
      openDirectory(item.file)
      return
    }
    when (item.category) {
      FileCategory.AUDIO -> {
        if (userPreferences.value.useBuiltInAudioPlayer) {
          val audioTracks = siblingPool.filter { it.category == FileCategory.AUDIO }
            .ifEmpty { listOf(item) }
          audioPlayer.playTrack(item, audioTracks, expandPlayer = true)
        } else {
          launchExternalViewer(item.file, callerContext)
        }
      }
      FileCategory.IMAGE -> {
        if (userPreferences.value.useBuiltInImageViewer) {
          val images = siblingPool.filter { it.category == FileCategory.IMAGE }
            .ifEmpty { listOf(item) }
          val index = images.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
          _uiState.update { it.copy(activeViewer = ActiveViewer.PictureViewer(images, index)) }
        } else {
          launchExternalViewer(item.file, callerContext)
        }
      }
      FileCategory.TEXT -> {
        openTextFile(item)
      }
      FileCategory.ARCHIVE -> {
        if (item.extension == "zip") {
          extractArchive(item)
        } else {
          launchExternalViewer(item.file, callerContext, item.contentUri, item.mimeType)
        }
      }
      FileCategory.APK -> {
        installApk(item.file, callerContext, item.contentUri)
      }
      else -> {
        launchExternalViewer(item.file, callerContext, item.contentUri, item.mimeType)
      }
    }
  }

  fun openTextFile(item: FileItem) {
    viewModelScope.launch {
      repository.readTextContent(item)
        .onSuccess { text ->
          _uiState.update { it.copy(activeViewer = ActiveViewer.TextEditor(item.file, text)) }
        }
        .onFailure { postMessage(it.message ?: "Unable to read text file") }
    }
  }

  fun openTextFile(file: File) {
    openTextFile(repository.toFileItem(file))
  }

  fun saveEditedText(file: File, newContent: String, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      repository.saveTextContentSafOrFile(file, newContent)
        .onSuccess {
          _uiState.update { state ->
            val updatedViewer = (state.activeViewer as? ActiveViewer.TextEditor)?.copy(initialContent = newContent)
            state.copy(activeViewer = updatedViewer)
          }
          postMessage("Saved ${file.name}")
          reloadCurrentView()
          onSaved()
        }
        .onFailure { postMessage(it.message ?: "Failed to save file") }
    }
  }

  fun closeActiveViewer() {
    _uiState.update { it.copy(activeViewer = null) }
  }

  fun deleteImageFromViewer(item: FileItem) {
    val useRecycleBin = userPreferences.value.recycleBinEnabled
    viewModelScope.launch {
      val result = if (useRecycleBin) {
        repository.moveToRecycleBin(listOf(item.file))
      } else {
        repository.deleteFilesPermanently(listOf(item.file))
      }
      result.onSuccess {
        val viewer = _uiState.value.activeViewer as? ActiveViewer.PictureViewer
        if (viewer != null) {
          val remaining = viewer.images.filter { it.path != item.path }
          if (remaining.isEmpty()) {
            _uiState.update { it.copy(activeViewer = null) }
          } else {
            val nextIndex = viewer.initialIndex.coerceIn(0, remaining.lastIndex)
            _uiState.update { it.copy(activeViewer = ActiveViewer.PictureViewer(remaining, nextIndex)) }
          }
        }
        postMessage(
          if (useRecycleBin) "Moved ${item.name} to Recycle Bin"
          else "Permanently deleted ${item.name}"
        )
        reloadCurrentView()
        refreshAllStats()
      }
    }
  }

  fun installApk(file: File, callerContext: Context? = null, contentUri: Uri? = null) {
    if (contentUri == null && (!file.exists() || file.isDirectory || !file.canRead())) {
      postMessage("Cannot open ${file.name}")
      return
    }
    val ctx = callerContext ?: getApplication<Application>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ctx.packageManager.canRequestPackageInstalls()) {
      awaitingInstallPermissionFor = file
      _uiState.update { it.copy(pendingApkPermissionFile = file) }
      return
    }
    try {
      val intent = repository.createInstallApkIntent(file, contentUri).apply {
        if (ctx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      ctx.startActivity(intent)
    } catch (_: Exception) {
      try {
        val uri = contentUri ?: repository.getShareableUri(file)
        @Suppress("DEPRECATION")
        val fallback = Intent(Intent.ACTION_INSTALL_PACKAGE, uri).apply {
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          if (ctx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(fallback)
      } catch (_: Exception) {
        postMessage("Unable to launch package installer for ${file.name}")
      }
    }
  }

  fun dismissApkPermissionDialog() {
    awaitingInstallPermissionFor = null
    _uiState.update { it.copy(pendingApkPermissionFile = null) }
  }

  fun openInstallUnknownAppsSettings(callerContext: Context? = null) {
    val file = _uiState.value.pendingApkPermissionFile
    awaitingInstallPermissionFor = file
    _uiState.update { it.copy(pendingApkPermissionFile = null) }
    val ctx = callerContext ?: getApplication<Application>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      try {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
          data = Uri.parse("package:${ctx.packageName}")
          if (ctx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
      } catch (_: Exception) {
        postMessage("Enable 'Install unknown apps' in Settings to install APKs")
      }
    }
  }

  fun resumePendingApkInstallIfAllowed(callerContext: Context? = null) {
    val file = awaitingInstallPermissionFor ?: return
    val ctx = callerContext ?: getApplication<Application>()
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ctx.packageManager.canRequestPackageInstalls()) {
      awaitingInstallPermissionFor = null
      installApk(file, ctx)
    }
  }

  fun openWithTypeLabel(key: String): String = openWithPrefs.displayLabelForKey(key)

  private fun queryOpenWithCandidates(
    ctx: Context,
    file: File,
    effectiveUri: Uri?,
    mime: String,
    savedDefault: Pair<String, String>?,
  ): List<OpenWithCandidate> {
    val pm = ctx.packageManager
    val selfPkg = ctx.packageName
    val seen = LinkedHashMap<String, OpenWithCandidate>()

    fun collectForMime(targetMime: String) {
      val intent = repository.createOpenIntent(file, mimeOverride = targetMime, contentUri = effectiveUri)
      val resolves = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
      for (info in resolves) {
        val ai = info.activityInfo ?: continue
        val pkg = ai.packageName ?: continue
        val cls = ai.name ?: continue
        if (pkg == selfPkg) continue
        val key = "$pkg/$cls"
        if (seen.containsKey(key)) continue
        val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg).ifBlank { pkg }
        val icon = runCatching { info.loadIcon(pm) }.getOrNull()
        val isDef = savedDefault != null && savedDefault.first == pkg && savedDefault.second == cls
        seen[key] = OpenWithCandidate(
          packageName = pkg,
          activityName = cls,
          label = label,
          mimeType = targetMime,
          icon = icon,
          isDefault = isDef,
        )
      }
    }

    collectForMime(mime)
    if (seen.isEmpty() && mime != "*/*") {
      collectForMime("*/*")
    }
    return seen.values.sortedWith(
      compareByDescending<OpenWithCandidate> { it.isDefault }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
        .thenBy { it.packageName }
    )
  }

  private fun launchWithComponent(
    ctx: Context,
    file: File,
    effectiveUri: Uri?,
    mime: String,
    packageName: String,
    activityName: String,
  ): Boolean {
    return try {
      val intent = repository.createOpenIntent(file, mimeOverride = mime, contentUri = effectiveUri).apply {
        component = ComponentName(packageName, activityName)
        if (ctx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      ctx.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }

  private fun launchExternalViewer(
    file: File,
    callerContext: Context? = null,
    contentUri: Uri? = null,
    mimeOverride: String? = null,
  ) {
    val ctx = callerContext ?: getApplication<Application>()
    val effectiveUri = contentUri ?: if (repository.saf.isAndroidRestrictedPath(file)) repository.saf.getDocumentUriForFile(file) else null
    val mime = mimeOverride ?: FileRepository.getMimeType(file)
    val defaultKey = openWithPrefs.keyFor(file, mime)
    val savedDefault = openWithPrefs.getDefault(defaultKey)
    if (savedDefault != null) {
      val launched = launchWithComponent(ctx, file, effectiveUri, mime, savedDefault.first, savedDefault.second) ||
        (mime != "*/*" && launchWithComponent(ctx, file, effectiveUri, "*/*", savedDefault.first, savedDefault.second))
      if (launched) return
      // Saved default app is no longer available; clear it and show the custom picker.
      openWithPrefs.clearDefault(defaultKey)
    }
    openWithExternalApp(file, callerContext, effectiveUri, mime)
  }

  fun openWithExternalApp(
    file: File,
    callerContext: Context? = null,
    contentUri: Uri? = null,
    mimeOverride: String? = null,
  ) {
    val effectiveUri = contentUri ?: if (repository.saf.isAndroidRestrictedPath(file)) repository.saf.getDocumentUriForFile(file) else null
    if (effectiveUri == null && (!file.exists() || file.isDirectory)) {
      postMessage("Cannot open ${file.name}")
      return
    }
    val ctx = callerContext ?: getApplication<Application>()
    val mime = mimeOverride ?: FileRepository.getMimeType(file)
    val defaultKey = openWithPrefs.keyFor(file, mime)
    val savedDefault = openWithPrefs.getDefault(defaultKey)
    val candidates = queryOpenWithCandidates(ctx, file, effectiveUri, mime, savedDefault)
    if (candidates.isEmpty()) {
      postMessage("No external app available to open ${file.name}")
      return
    }
    _uiState.update {
      it.copy(
        pendingOpenWithRequest = OpenWithRequest(
          file = file,
          contentUri = effectiveUri,
          mimeType = mime,
          defaultKey = defaultKey,
          savedDefault = savedDefault,
          candidates = candidates,
        )
      )
    }
  }

  fun confirmOpenWith(candidate: OpenWithCandidate, always: Boolean, callerContext: Context? = null) {
    val req = _uiState.value.pendingOpenWithRequest ?: return
    _uiState.update { it.copy(pendingOpenWithRequest = null) }
    val ctx = callerContext ?: getApplication<Application>()
    if (always) {
      openWithPrefs.setDefault(req.defaultKey, candidate.packageName, candidate.activityName)
      postMessage("Always open ${openWithPrefs.displayLabelForKey(req.defaultKey)} with ${candidate.label}")
    }
    val ok = launchWithComponent(ctx, req.file, req.contentUri, candidate.mimeType, candidate.packageName, candidate.activityName)
    if (!ok) {
      postMessage("Unable to open ${req.file.name} with ${candidate.label}")
    }
  }

  fun clearOpenWithDefault() {
    val req = _uiState.value.pendingOpenWithRequest ?: return
    openWithPrefs.clearDefault(req.defaultKey)
    val refreshed = req.candidates
      .map { it.copy(isDefault = false) }
      .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    _uiState.update {
      it.copy(
        pendingOpenWithRequest = req.copy(
          savedDefault = null,
          candidates = refreshed,
        )
      )
    }
    postMessage("Cleared default app for ${openWithPrefs.displayLabelForKey(req.defaultKey)}")
  }

  fun dismissOpenWithDialog() {
    _uiState.update { it.copy(pendingOpenWithRequest = null) }
  }

  fun shareFile(file: File, callerContext: Context? = null, contentUri: Uri? = null) {
    val effectiveUri = contentUri ?: if (repository.saf.isAndroidRestrictedPath(file)) repository.saf.getDocumentUriForFile(file) else null
    if (effectiveUri == null && (!file.exists() || file.isDirectory)) {
      postMessage("Unable to share ${file.name}")
      return
    }
    val ctx = callerContext ?: getApplication<Application>()
    val isNonActivity = ctx !is Activity
    try {
      val shareIntent = repository.createShareIntent(file, contentUri = effectiveUri)
      val chooser = Intent.createChooser(shareIntent, "Share ${file.name}").apply {
        clipData = shareIntent.clipData
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (isNonActivity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      ctx.startActivity(chooser)
    } catch (_: Exception) {
      postMessage("Unable to share ${file.name}")
    }
  }

  fun shareFiles(items: List<FileItem>, callerContext: Context? = null) {
    val files = items.filter { !it.isDirectory }
    if (files.isEmpty()) {
      postMessage("No files selected to share")
      return
    }
    if (files.size == 1) {
      val single = files.first()
      shareFile(single.file, callerContext = callerContext, contentUri = single.contentUri)
      return
    }
    val ctx = callerContext ?: getApplication<Application>()
    val isNonActivity = ctx !is Activity
    try {
      val shareIntent = repository.createShareMultipleIntent(files)
      val chooser = Intent.createChooser(shareIntent, "Share ${files.size} files").apply {
        clipData = shareIntent.clipData
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (isNonActivity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      ctx.startActivity(chooser)
    } catch (_: Exception) {
      postMessage("Unable to share selected files")
    }
  }

  fun launchApp(packageName: String) {
    val ctx = getApplication<Application>()
    val intent = ctx.packageManager.getLaunchIntentForPackage(packageName)
    if (intent != null) {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      ctx.startActivity(intent)
    } else {
      openAppInfo(packageName)
    }
  }

  fun openAppInfo(packageName: String) {
    val ctx = getApplication<Application>()
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.parse("package:$packageName")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ctx.startActivity(intent)
  }

  fun openAllFilesAccessSettings() {
    val ctx = getApplication<Application>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      try {
        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
          data = Uri.parse("package:${ctx.packageName}")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
      } catch (_: Exception) {
        runCatching {
          val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          ctx.startActivity(fallback)
        }
      }
    }
  }

  // --- Storage Cleaner ---

  fun openCleanerSheet() {
    _uiState.update { it.copy(showCleanSheet = true, isAnalyzingClean = true) }
    viewModelScope.launch {
      val report = repository.analyzeCleanable()
      _uiState.update { it.copy(cleanReport = report, isAnalyzingClean = false) }
    }
  }

  fun closeCleanerSheet() {
    _uiState.update { it.copy(showCleanSheet = false) }
  }

  fun runCleaner(
    cleanCache: Boolean,
    cleanTemp: Boolean,
    cleanEmptyFolders: Boolean,
    cleanRecycleBin: Boolean,
  ) {
    val report = _uiState.value.cleanReport ?: return
    viewModelScope.launch {
      val freed = repository.executeClean(
        cleanCache = cleanCache,
        cleanTemp = cleanTemp,
        cleanEmptyFolders = cleanEmptyFolders,
        cleanRecycleBin = cleanRecycleBin,
        report = report,
      )
      _uiState.update { it.copy(showCleanSheet = false) }
      postMessage("Cleaned ${FileRepository.formatBytes(freed)}")
      reloadCurrentView()
      refreshAllStats()
    }
  }

  // --- Network & SAF ---

  fun toggleWifiFileServer(shareWorkspaceOnly: Boolean = false) {
    if (wifiServer.state.value.isRunning) {
      wifiServer.stop()
      postMessage("Wi-Fi File Share stopped")
    } else {
      val root = if (shareWorkspaceOnly) repository.appWorkspaceDir else repository.getMainStorageRoot()
      wifiServer.start(root, viewModelScope)
    }
  }

  fun createSafTreeIntentFor(directory: File): Intent =
    repository.saf.createOpenTreeIntent(directory)

  fun addMountedSafFolder(uri: Uri) {
    val resolvedFile = repository.saf.takePersistablePermission(uri)
    val persisted = repository.saf.getPersistedFolderEntries()
      .map { (name, u) -> MountedSafFolder(name = name, uri = u) }
    val name = resolvedFile?.name
      ?: uri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "External Folder" }
      ?: "External Folder"
    _uiState.update { state ->
      val updated = (persisted + MountedSafFolder(name, uri)).distinctBy { it.uri }
      state.copy(mountedSafFolders = updated)
    }
    postMessage("Access granted for \"$name\"")
    val currentDest = _uiState.value.filesDestination as? FilesDestination.DirectoryBrowser
    if (resolvedFile != null) {
      if (currentDest != null && repository.saf.isAndroidRestrictedPath(currentDest.directory)) {
        reloadCurrentView()
      } else {
        openDirectory(resolvedFile)
      }
    } else if (currentDest != null) {
      reloadCurrentView()
    }
  }

  fun openMountedSafFolder(folder: MountedSafFolder) {
    if (folder.uri.authority == com.example.data.SafHelper.EXTERNAL_STORAGE_AUTHORITY) {
      val resolved = runCatching {
        val docId = android.provider.DocumentsContract.getTreeDocumentId(folder.uri)
        repository.saf.docIdToFile(docId)
      }.getOrNull()
      if (resolved != null) {
        openDirectory(resolved, folder.name, resolved, StorageRootKind.FOLDER)
        return
      }
    }
    postMessage("Granted folder: ${folder.name}")
  }

  fun reloadCurrentView() {
    when (val dest = _uiState.value.filesDestination) {
      is FilesDestination.DirectoryBrowser -> openDirectory(dest.directory, dest.rootTitle, dest.rootDirectory, dest.rootKind)
      is FilesDestination.CategoryBrowser -> openLibraryCategory(dest.category)
      is FilesDestination.RecycleBin -> reloadRecycleBin()
      is FilesDestination.AppsManager -> loadApps(_uiState.value.includeSystemApps)
      is FilesDestination.SearchResults -> updateSearchQuery(dest.query)
      FilesDestination.LocationsRoot -> Unit
    }
    refreshAllStats(includeLibraryCounts = false)
  }

  fun pullRefreshCurrentView() {
    if (_uiState.value.isRefreshing) return
    _uiState.update { it.copy(isRefreshing = true) }
    viewModelScope.launch {
      val startMs = System.currentTimeMillis()
      try {
        val state = _uiState.value
        val prefs = userPreferences.value
        when (state.currentTab) {
          MainTab.HOME -> {
            val stats = repository.getStorageStats()
            val hasAccess = repository.hasAllFilesAccess()
            val sdRoot = repository.getSdCardRoot()
            val counts = repository.getLibraryCounts()
            _uiState.update {
              it.copy(
                storageStats = stats,
                hasAllFilesAccess = hasAccess,
                hasSdCard = sdRoot != null,
                libraryCounts = counts,
              )
            }
          }
          MainTab.FILES -> {
            when (val dest = state.filesDestination) {
              is FilesDestination.DirectoryBrowser -> {
                val files = repository.listFiles(dest.directory, prefs.showHiddenFiles, prefs.sortOption)
                _uiState.update {
                  it.copy(
                    directoryFiles = files,
                    hasAllFilesAccess = repository.hasAllFilesAccess(),
                    isRestrictedDirectory = repository.saf.isAndroidRestrictedPath(dest.directory),
                    isAndroidDataOrObbRoot = repository.saf.isAndroidDataOrObbRoot(dest.directory),
                    hasSafGrantForCurrentDir = repository.saf.findPersistedTreeFor(dest.directory) != null,
                  )
                }
              }
              is FilesDestination.CategoryBrowser -> {
                val files = repository.sortFileItems(
                  repository.listLibraryFiles(dest.category),
                  prefs.sortOption,
                )
                _uiState.update { it.copy(categoryFiles = files) }
              }
              is FilesDestination.AppsManager -> {
                val apps = repository.listInstalledApps(state.includeSystemApps)
                _uiState.update { it.copy(installedApps = apps) }
              }
              is FilesDestination.RecycleBin -> {
                val items = repository.listRecycleBinItems()
                _uiState.update { it.copy(recycleBinItems = items) }
              }
              is FilesDestination.SearchResults -> {
                val results = repository.sortFileItems(
                  repository.searchFiles(
                    root = repository.getMainStorageRoot(),
                    query = dest.query,
                    showHidden = prefs.showHiddenFiles,
                  ),
                  prefs.sortOption,
                )
                _uiState.update { it.copy(searchResults = results) }
              }
              FilesDestination.LocationsRoot -> Unit
            }
            val stats = repository.getStorageStats()
            _uiState.update { it.copy(storageStats = stats) }
          }
          else -> refreshAllStats(includeLibraryCounts = false)
        }
        val elapsed = System.currentTimeMillis() - startMs
        if (elapsed < 300L) delay(300L - elapsed)
      } finally {
        _uiState.update { it.copy(isRefreshing = false) }
      }
    }
  }

  fun postMessage(msg: String) {
    _uiState.update { it.copy(snackbarMessage = msg) }
  }

  fun consumeMessage() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  override fun onCleared() {
    super.onCleared()
    wifiServer.stop()
  }
}
