package com.example

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.FileCategory
import com.example.data.FileItem
import com.example.data.FileRepository
import com.example.data.SortOption
import com.example.data.ThemePreferencesRepository
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.NovaFilesTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles ACTION_GET_CONTENT and ACTION_OPEN_DOCUMENT so browsers and other apps
 * list Nest File Explorer when uploading or attaching files.
 */
class FilePickerActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)

    val repository = FileRepository(applicationContext)
    val prefsRepo = ThemePreferencesRepository(applicationContext)
    val userPrefs = prefsRepo.readInitialPreferences()

    val allowMultiple = intent?.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false) == true
    val extraMimeTypes = intent?.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)
      ?.map { it.trim().lowercase() }
      ?.filter { it.isNotEmpty() }
      .orEmpty()
    val primaryType = intent?.type?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    val requestedMimeFilters = if (extraMimeTypes.isNotEmpty()) {
      extraMimeTypes.filter { it != "*/*" }
    } else if (primaryType != null && primaryType != "*/*") {
      listOf(primaryType)
    } else {
      emptyList()
    }

    setContent {
      NovaFilesTheme(
        themeMode = userPrefs.themeMode,
        customThemeColorArgb = userPrefs.customThemeColorArgb,
        customFolderColorArgb = userPrefs.customFolderColorArgb,
        customBackgroundColorArgb = userPrefs.customBackgroundColorArgb,
      ) {
        FilePickerScreen(
          repository = repository,
          allowMultiple = allowMultiple,
          requestedMimeFilters = requestedMimeFilters,
          showHiddenInitial = userPrefs.showHiddenFiles,
          sortOption = userPrefs.sortOption,
          onCancel = {
            setResult(Activity.RESULT_CANCELED)
            finish()
          },
          onPickFiles = { items ->
            returnSelectedFiles(repository, items)
          },
        )
      }
    }
  }

  private fun returnSelectedFiles(repository: FileRepository, items: List<FileItem>) {
    val resolved = items.mapNotNull { item ->
      if (item.isDirectory) return@mapNotNull null
      val uri = item.contentUri
        ?: if (repository.saf.isAndroidRestrictedPath(item.file)) repository.saf.getDocumentUriForFile(item.file) else null
        ?: runCatching { repository.getShareableUri(item.file) }.getOrNull()
        ?: return@mapNotNull null
      item.name to uri
    }
    if (resolved.isEmpty()) {
      setResult(Activity.RESULT_CANCELED)
      finish()
      return
    }
    val resultIntent = Intent().apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      if (resolved.size == 1) {
        val (name, uri) = resolved.first()
        data = uri
        clipData = ClipData.newRawUri(name, uri)
      } else {
        val clip = ClipData.newRawUri(resolved.first().first, resolved.first().second)
        for (i in 1 until resolved.size) {
          clip.addItem(ClipData.Item(resolved[i].second))
        }
        clipData = clip
      }
    }
    setResult(Activity.RESULT_OK, resultIntent)
    finish()
  }
}

private fun matchesMimeFilters(item: FileItem, filters: List<String>): Boolean {
  if (item.isDirectory || filters.isEmpty()) return true
  val mime = (item.mimeType?.takeIf { it.isNotBlank() && it != "*/*" }
    ?: FileRepository.getMimeType(item.file)).lowercase()
  return filters.any { pattern ->
    when {
      pattern == "*/*" -> true
      pattern.endsWith("/*") -> mime.startsWith(pattern.removeSuffix("*"))
      else -> mime == pattern
    }
  }
}

@Composable
private fun FilePickerScreen(
  repository: FileRepository,
  allowMultiple: Boolean,
  requestedMimeFilters: List<String>,
  showHiddenInitial: Boolean,
  sortOption: SortOption,
  onCancel: () -> Unit,
  onPickFiles: (List<FileItem>) -> Unit,
) {
  val palette = LocalAppPalette.current
  val context = LocalContext.current

  val mainRoot = remember { repository.getMainStorageRoot() }
  val sdRoot = remember { repository.getSdCardRoot() }
  val quickRoots = remember(mainRoot, sdRoot) {
    buildList {
      add("Internal" to mainRoot)
      if (sdRoot != null && sdRoot.exists() && sdRoot.canRead()) {
        add("SD Card" to sdRoot)
      }
      val downloads = File(mainRoot, "Download")
      if (downloads.exists() && downloads.isDirectory) add("Download" to downloads)
      val dcim = File(mainRoot, "DCIM")
      if (dcim.exists() && dcim.isDirectory) add("DCIM" to dcim)
      val pictures = File(mainRoot, "Pictures")
      if (pictures.exists() && pictures.isDirectory) add("Pictures" to pictures)
      val docs = File(mainRoot, "Documents")
      if (docs.exists() && docs.isDirectory) add("Documents" to docs)
    }
  }

  var currentDir by remember { mutableStateOf(mainRoot) }
  var rawFiles by remember { mutableStateOf<List<FileItem>>(emptyList()) }
  var isLoading by remember { mutableStateOf(false) }
  var searchVisible by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var applyMimeFilter by remember { mutableStateOf(requestedMimeFilters.isNotEmpty()) }
  var selectedMap by remember { mutableStateOf<Map<String, FileItem>>(emptyMap()) }
  val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

  val activeRootPath = remember(currentDir, mainRoot, sdRoot) {
    when {
      sdRoot != null && currentDir.path.startsWith(sdRoot.path) -> sdRoot.path
      else -> mainRoot.path
    }
  }

  BackHandler {
    val parent = currentDir.parentFile
    if (parent != null && currentDir.path != activeRootPath && parent.canRead()) {
      currentDir = parent
    } else {
      onCancel()
    }
  }

  LaunchedEffect(currentDir, showHiddenInitial, sortOption) {
    isLoading = true
    rawFiles = repository.listFiles(currentDir, showHidden = showHiddenInitial, sortOption = sortOption)
    isLoading = false
  }

  val displayedFiles = remember(rawFiles, searchQuery, applyMimeFilter, requestedMimeFilters) {
    val q = searchQuery.trim()
    rawFiles.filter { item ->
      val queryOk = q.isEmpty() || item.name.contains(q, ignoreCase = true)
      val mimeOk = !applyMimeFilter || matchesMimeFilters(item, requestedMimeFilters)
      queryOk && mimeOk
    }
  }

  val relativePath = remember(currentDir, mainRoot, sdRoot) {
    when {
      currentDir.path == mainRoot.path -> "Internal Storage"
      sdRoot != null && currentDir.path == sdRoot.path -> "SD Card"
      currentDir.path.startsWith(mainRoot.path) ->
        "Internal Storage" + currentDir.path.removePrefix(mainRoot.path)
      sdRoot != null && currentDir.path.startsWith(sdRoot.path) ->
        "SD Card" + currentDir.path.removePrefix(sdRoot.path)
      else -> currentDir.path
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(listOf(palette.bgTopGlow, palette.bgMid, palette.bgBottom))
      )
      .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = {
                val parent = currentDir.parentFile
                if (parent != null && currentDir.path != activeRootPath && parent.canRead()) {
                  currentDir = parent
                } else {
                  onCancel()
                }
              },
              modifier = Modifier.testTag("picker_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = palette.textPrimary,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (allowMultiple) "Select files" else "Select a file",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = relativePath,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = {
                searchVisible = !searchVisible
                if (!searchVisible) searchQuery = ""
              },
              modifier = Modifier.testTag("picker_search_toggle"),
            ) {
              Icon(
                imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = if (searchVisible) "Close search" else "Search",
                tint = palette.textPrimary,
              )
            }
            IconButton(
              onClick = onCancel,
              modifier = Modifier.testTag("picker_close_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cancel",
                tint = palette.textSecondary,
              )
            }
          }

          if (searchVisible) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              singleLine = true,
              placeholder = { Text("Search in folder...") },
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .testTag("picker_search_input"),
            )
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            quickRoots.forEach { (label, dir) ->
              val isCurrent = currentDir.path == dir.path
              FilterChip(
                selected = isCurrent,
                onClick = { currentDir = dir },
                label = { Text(label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = palette.accentCyan.copy(alpha = 0.2f),
                  selectedLabelColor = palette.accentCyan,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
              )
            }
            if (requestedMimeFilters.isNotEmpty()) {
              FilterChip(
                selected = applyMimeFilter,
                onClick = { applyMimeFilter = !applyMimeFilter },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.FilterList,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = {
                  val summary = if (requestedMimeFilters.size == 1) requestedMimeFilters.first() else "Matching"
                  Text(if (applyMimeFilter) summary else "All files", maxLines = 1)
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("picker_mime_filter_chip"),
              )
            }
          }
          HorizontalDivider(color = palette.divider, thickness = 1.dp)
        }
      },
      bottomBar = {
        if (allowMultiple && selectedMap.isNotEmpty()) {
          Surface(
            color = palette.cardSurface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, palette.cardBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = "${selectedMap.size} file(s) selected",
                color = palette.textPrimary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
              )
              Button(
                onClick = { onPickFiles(selectedMap.values.toList()) },
                colors = ButtonDefaults.buttonColors(
                  containerColor = palette.accentCyan,
                  contentColor = palette.cardSurface,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("picker_confirm_button"),
              ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Select", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      },
    ) { padding ->
      when {
        isLoading -> {
          Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = palette.accentCyan)
          }
        }
        displayedFiles.isEmpty() -> {
          Box(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(48.dp),
              )
              Spacer(Modifier.height(10.dp))
              Text(
                text = if (applyMimeFilter && requestedMimeFilters.isNotEmpty()) {
                  "No matching files in this folder"
                } else {
                  "This folder is empty"
                },
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
        else -> {
          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .padding(padding),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(displayedFiles, key = { it.path }) { item ->
              val isSelected = selectedMap.containsKey(item.path)
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) palette.accentCyan.copy(alpha = 0.14f) else palette.cardSurface,
                border = BorderStroke(
                  width = 1.dp,
                  color = if (isSelected) palette.accentCyan else palette.cardBorder,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    if (item.isDirectory) {
                      searchQuery = ""
                      currentDir = item.file
                    } else if (allowMultiple) {
                      selectedMap = if (isSelected) {
                        selectedMap - item.path
                      } else {
                        selectedMap + (item.path to item)
                      }
                    } else {
                      onPickFiles(listOf(item))
                    }
                  },
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(42.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(palette.iconBoxBg),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (!item.isDirectory && item.category == FileCategory.IMAGE) {
                      AsyncImage(
                        model = ImageRequest.Builder(context)
                          .data(item.contentUri ?: item.file)
                          .crossfade(false)
                          .size(96)
                          .build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    } else {
                      val icon = when (item.category) {
                        FileCategory.FOLDER -> Icons.Rounded.Folder
                        FileCategory.IMAGE -> Icons.Rounded.Image
                        FileCategory.AUDIO -> Icons.Rounded.AudioFile
                        FileCategory.VIDEO -> Icons.Rounded.VideoFile
                        FileCategory.PDF -> Icons.Rounded.PictureAsPdf
                        FileCategory.ARCHIVE -> Icons.Rounded.Archive
                        FileCategory.APK -> Icons.Rounded.Android
                        FileCategory.TEXT -> Icons.Rounded.Description
                        FileCategory.OTHER -> Icons.AutoMirrored.Rounded.InsertDriveFile
                      }
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (item.isDirectory) palette.folderColor else palette.accentCyan,
                        modifier = Modifier.size(24.dp),
                      )
                    }
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.name,
                      color = palette.textPrimary,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    val meta = if (item.isDirectory) {
                      dateFormat.format(Date(item.lastModified))
                    } else {
                      "${FileRepository.formatBytes(item.sizeBytes)} • ${dateFormat.format(Date(item.lastModified))}"
                    }
                    Text(
                      text = meta,
                      color = palette.textSecondary,
                      fontSize = 12.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (allowMultiple && !item.isDirectory) {
                    Checkbox(
                      checked = isSelected,
                      onCheckedChange = { checked ->
                        selectedMap = if (checked) selectedMap + (item.path to item) else selectedMap - item.path
                      },
                      colors = CheckboxDefaults.colors(
                        checkedColor = palette.accentCyan,
                      ),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
