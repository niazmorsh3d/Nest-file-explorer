package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppThemeMode
import com.example.data.SortOption
import com.example.data.StartupDirectory
import com.example.data.UserPreferences
import com.example.ui.theme.LocalAppPalette

@Composable
fun SettingsTabContent(
  prefs: UserPreferences,
  hasAllFilesAccess: Boolean,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  onSelectCustomThemeColor: (Long?) -> Unit,
  onSelectCustomFolderColor: (Long?) -> Unit,
  onSelectCustomBackgroundColor: (Long?) -> Unit,
  onSelectStartupDirectory: (StartupDirectory) -> Unit,
  onToggleBuiltInImageViewer: () -> Unit,
  onToggleBuiltInAudioPlayer: () -> Unit,
  onToggleRecycleBin: () -> Unit,
  onToggleHiddenFiles: () -> Unit,
  onSetGridView: (Boolean) -> Unit,
  onSelectGridColumns: (Int) -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onRequestAllFilesAccess: () -> Unit,
  onBack: () -> Unit,
  onGoHome: () -> Unit,
) {
  val palette = LocalAppPalette.current
  val isSystemDark = isSystemInDarkTheme()
  val onAccentText = if (palette.accentCyan.luminance() > 0.45f) Color(0xFF0A1418) else Color.White
  var sortMenuOpen by remember { mutableStateOf(false) }
  var activeColorPickerTarget by remember { mutableStateOf<ColorPickerTarget?>(null) }

  Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.accentCyan)
      }
      Text(
        text = "Settings",
        color = palette.textPrimary,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f),
      )
      IconButton(onClick = onGoHome, modifier = Modifier.testTag("quick_home_button")) {
        Icon(Icons.Outlined.Home, contentDescription = "Quick Home", tint = palette.accentCyan)
      }
    }
    HorizontalDivider(color = palette.divider)

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {

    // Theme Selector Card (System, Gray, Light)
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = palette.iconBoxBg,
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = when (prefs.themeMode) {
                    AppThemeMode.GRAY -> Icons.Outlined.Contrast
                    AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                    AppThemeMode.SYSTEM -> if (isSystemDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode
                  },
                  contentDescription = null,
                  tint = palette.accentCyan,
                )
              }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "App Theme",
                color = palette.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = when (prefs.themeMode) {
                  AppThemeMode.GRAY -> "Gray theme active (neutral slate)"
                  AppThemeMode.LIGHT -> "Light theme active"
                  AppThemeMode.SYSTEM -> if (isSystemDark) "System Default (Dark)" else "System Default (Light)"
                },
                color = palette.textSecondary,
                fontSize = 12.5.sp,
              )
            }
          }

          Spacer(Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppThemeMode.entries.forEach { mode ->
              val selected = prefs.themeMode == mode
              val previewBg = when (mode) {
                AppThemeMode.SYSTEM -> if (isSystemDark) Color(0xFF171B22) else Color(0xFFF3F8FB)
                AppThemeMode.GRAY -> Color(0xFF3C424A)
                AppThemeMode.LIGHT -> Color(0xFFFFFFFF)
              }
              val previewAccent = palette.accentCyan
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) palette.cardSurfaceAlt else palette.iconBoxBg.copy(alpha = 0.55f),
                border = BorderStroke(
                  width = if (selected) 1.5.dp else 1.dp,
                  color = if (selected) palette.accentCyan else palette.cardBorder,
                ),
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectThemeMode(mode) }
                    .testTag("theme_option_${mode.name.lowercase()}"),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      Box(
                        modifier =
                          Modifier.size(14.dp)
                            .clip(CircleShape)
                            .background(previewBg)
                            .border(1.dp, palette.cardBorder, CircleShape)
                      )
                      Box(
                        modifier =
                          Modifier.size(14.dp)
                            .clip(CircleShape)
                            .background(previewAccent)
                      )
                    }
                    if (selected) {
                      Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = palette.accentCyan,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Spacer(Modifier.height(8.dp))
                  Text(
                    text = mode.title,
                    color = palette.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = mode.subtitle,
                    color = palette.textSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Custom Theme Color & Folder Color Card
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Palette, contentDescription = null, tint = palette.accentCyan)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Color Customization",
                color = palette.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Pick any custom Theme, Folder, or Background color",
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
          }

          HorizontalDivider(color = palette.divider)

          // Theme Accent Color Row
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { activeColorPickerTarget = ColorPickerTarget.THEME }
                .padding(vertical = 4.dp)
                .testTag("customize_theme_color_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.iconBoxBg,
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.ColorLens, contentDescription = null, tint = palette.accentCyan)
              }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Theme Color", color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
              Text(
                text = prefs.customThemeColorArgb?.let { formatHexColor(it) } ?: "Default (${formatHexColor(palette.accentCyan.toArgb().toLong())})",
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
            if (prefs.customThemeColorArgb != null) {
              TextButton(onClick = { onSelectCustomThemeColor(null) }) {
                Text("Reset", fontSize = 12.sp)
              }
            }
            Box(
              modifier =
                Modifier.size(28.dp)
                  .clip(CircleShape)
                  .background(palette.accentCyan)
                  .border(1.5.dp, palette.cardBorder, CircleShape)
            )
          }

          // Folder Color Row
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { activeColorPickerTarget = ColorPickerTarget.FOLDER }
                .padding(vertical = 4.dp)
                .testTag("customize_folder_color_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.iconBoxBg,
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = palette.folderColor)
              }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Folder Color", color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
              Text(
                text = prefs.customFolderColorArgb?.let { formatHexColor(it) } ?: "Follows Theme Color",
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
            if (prefs.customFolderColorArgb != null) {
              TextButton(onClick = { onSelectCustomFolderColor(null) }) {
                Text("Reset", fontSize = 12.sp)
              }
            }
            Box(
              modifier =
                Modifier.size(28.dp)
                  .clip(CircleShape)
                  .background(palette.folderColor)
                  .border(1.5.dp, palette.cardBorder, CircleShape)
            )
          }

          // Background Color Row
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { activeColorPickerTarget = ColorPickerTarget.BACKGROUND }
                .padding(vertical = 4.dp)
                .testTag("customize_background_color_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.iconBoxBg,
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.FormatColorFill, contentDescription = null, tint = palette.accentCyan)
              }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Background Color", color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
              Text(
                text = prefs.customBackgroundColorArgb?.let { formatHexColor(it) } ?: "Theme Default (${formatHexColor(palette.bgMid.toArgb().toLong())})",
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
            if (prefs.customBackgroundColorArgb != null) {
              TextButton(onClick = { onSelectCustomBackgroundColor(null) }) {
                Text("Reset", fontSize = 12.sp)
              }
            }
            Box(
              modifier =
                Modifier.size(28.dp)
                  .clip(CircleShape)
                  .background(palette.bgMid)
                  .border(1.5.dp, palette.cardBorder, CircleShape)
            )
          }
        }
      }
    }

    // Startup / Home Directory Selector Card
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = palette.accentCyan)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Startup Directory",
                color = palette.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = when (prefs.startupDirectory) {
                  StartupDirectory.HOME -> "Opens Home Dashboard on app launch"
                  StartupDirectory.INTERNAL -> "Opens Internal Storage directly on launch"
                  StartupDirectory.EXTERNAL -> "Opens External Storage (SD Card) directly on launch"
                },
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
          }
          Spacer(Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StartupDirectory.entries.forEach { dir ->
              val selected = prefs.startupDirectory == dir
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) palette.accentCyan else palette.iconBoxBg,
                border = BorderStroke(1.dp, if (selected) palette.accentCyan else palette.cardBorder),
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectStartupDirectory(dir) }
                    .testTag("startup_dir_${dir.name.lowercase()}"),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                ) {
                  Text(
                    text = dir.title,
                    color = if (selected) onAccentText else palette.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = dir.subtitle,
                    color = if (selected) onAccentText.copy(alpha = 0.78f) else palette.textSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Built-in Media Viewers Toggles
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Image, contentDescription = null, tint = palette.accentCyan)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Built-in Picture Viewer", color = palette.textPrimary, fontWeight = FontWeight.Medium)
              Text(
                text = if (prefs.useBuiltInImageViewer) "Opens photos in built-in viewer" else "Opens photos with external app",
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
            Switch(
              checked = prefs.useBuiltInImageViewer,
              onCheckedChange = { onToggleBuiltInImageViewer() },
              modifier = Modifier.testTag("toggle_builtin_image_viewer"),
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = palette.accentCyan)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Built-in Audio Player", color = palette.textPrimary, fontWeight = FontWeight.Medium)
              Text(
                text = if (prefs.useBuiltInAudioPlayer) "Plays music in built-in player" else "Opens audio with external app",
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
            Switch(
              checked = prefs.useBuiltInAudioPlayer,
              onCheckedChange = { onToggleBuiltInAudioPlayer() },
              modifier = Modifier.testTag("toggle_builtin_audio_player"),
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = palette.accentCyan)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Recycle Bin", color = palette.textPrimary, fontWeight = FontWeight.Medium)
              Text(
                text = if (prefs.recycleBinEnabled) "Deleted items move to Recycle Bin first" else "Items are deleted permanently right away",
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
            Switch(
              checked = prefs.recycleBinEnabled,
              onCheckedChange = { onToggleRecycleBin() },
              modifier = Modifier.testTag("toggle_recycle_bin"),
            )
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Outlined.Visibility, contentDescription = null, tint = palette.accentCyan)
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("Show Hidden Files", color = palette.textPrimary, fontWeight = FontWeight.Medium)
            Text("Display files and folders starting with a dot (.)", color = palette.textSecondary, fontSize = 12.sp)
          }
          Switch(checked = prefs.showHiddenFiles, onCheckedChange = { onToggleHiddenFiles() })
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.GridView, contentDescription = null, tint = palette.accentCyan)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("View Layout", color = palette.textPrimary, fontWeight = FontWeight.Medium)
              Text("Applied system-wide across folders, categories, and search", color = palette.textSecondary, fontSize = 12.sp)
            }
          }

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (!prefs.isGridView) palette.accentCyan.copy(alpha = 0.14f) else palette.iconBoxBg,
              border = BorderStroke(1.dp, if (!prefs.isGridView) palette.accentCyan else palette.cardBorder),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSetGridView(false) }
                  .testTag("settings_view_list_checkbox"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              ) {
                Checkbox(
                  checked = !prefs.isGridView,
                  onCheckedChange = null,
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.ViewList, contentDescription = null, tint = palette.accentCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("List", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
              }
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (prefs.isGridView) palette.accentCyan.copy(alpha = 0.14f) else palette.iconBoxBg,
              border = BorderStroke(1.dp, if (prefs.isGridView) palette.accentCyan else palette.cardBorder),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSetGridView(true) }
                  .testTag("settings_view_grid_checkbox"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              ) {
                Checkbox(
                  checked = prefs.isGridView,
                  onCheckedChange = null,
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Outlined.GridView, contentDescription = null, tint = palette.accentCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Grid", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
              }
            }
          }

          Spacer(Modifier.height(14.dp))

          Text(
            text = "Grid Columns (${prefs.gridColumns})",
            color = palette.textPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "Choose how many columns appear per row in Grid View",
            color = palette.textSecondary,
            fontSize = 11.5.sp,
          )
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(2, 3, 4, 5, 6).forEach { count ->
              val selected = prefs.gridColumns == count
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) palette.accentCyan else palette.iconBoxBg,
                border = BorderStroke(1.dp, if (selected) palette.accentCyan else palette.cardBorder),
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectGridColumns(count) }
                    .testTag("grid_columns_$count"),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(vertical = 8.dp),
                ) {
                  Text(
                    text = "$count",
                    color = if (selected) onAccentText else palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Box {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = palette.cardSurface,
          border = BorderStroke(1.dp, palette.cardBorder),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { sortMenuOpen = true },
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = null, tint = palette.accentCyan)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Sort Order", color = palette.textPrimary, fontWeight = FontWeight.Medium)
              Text(prefs.sortOption.label, color = palette.accentCyan, fontSize = 12.5.sp)
            }
          }
        }
        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
          SortOption.entries.forEach { opt ->
            val selected = opt == prefs.sortOption
            DropdownMenuItem(
              text = {
                Text(
                  opt.label,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                )
              },
              leadingIcon = {
                Checkbox(
                  checked = selected,
                  onCheckedChange = null,
                )
              },
              onClick = {
                sortMenuOpen = false
                onSelectSort(opt)
              },
            )
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onRequestAllFilesAccess),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Outlined.Security, contentDescription = null, tint = palette.accentCyan)
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("All Files Access", color = palette.textPrimary, fontWeight = FontWeight.Medium)
            Text(
              text = if (hasAllFilesAccess) "Permission granted" else "Tap to grant full storage access",
              color = if (hasAllFilesAccess) palette.accentCyan else palette.textSecondary,
              fontSize = 12.5.sp,
            )
          }
        }
      }
    }

    // About & Version (Open Source GPLv3)
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth().testTag("settings_about_card"),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = palette.iconBoxBg,
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Info, contentDescription = "About", tint = palette.accentCyan)
              }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "About Nest",
                color = palette.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Lightweight & Open-Source File Manager",
                color = palette.textSecondary,
                fontSize = 12.sp,
              )
            }
          }

          HorizontalDivider(color = palette.divider)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Version",
              color = palette.textSecondary,
              fontSize = 13.sp,
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = palette.iconBoxBg,
              border = BorderStroke(1.dp, palette.cardBorder),
            ) {
              Text(
                text = com.example.BuildConfig.VERSION_NAME,
                color = palette.accentCyan,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "License",
              color = palette.textSecondary,
              fontSize = 13.sp,
            )
            Text(
              text = "GNU GPL v3.0 (GPLv3)",
              color = palette.textPrimary,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Text(
            text = "This application is free, open-source software licensed under the GNU General Public License v3.0. You are free to use, inspect, share, and modify it under the terms of GPLv3.",
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
          )
        }
      }
    }
    }
  }

  activeColorPickerTarget?.let { target ->
    val initialColor = when (target) {
      ColorPickerTarget.THEME -> palette.accentCyan
      ColorPickerTarget.FOLDER -> palette.folderColor
      ColorPickerTarget.BACKGROUND -> palette.bgMid
    }
    val dialogTitle = when (target) {
      ColorPickerTarget.THEME -> "Pick Theme Color"
      ColorPickerTarget.FOLDER -> "Pick Folder Color"
      ColorPickerTarget.BACKGROUND -> "Pick Background Color"
    }
    AnyColorPickerDialog(
      title = dialogTitle,
      isFolderPreview = target == ColorPickerTarget.FOLDER,
      initialColor = initialColor,
      onApply = { argb ->
        activeColorPickerTarget = null
        when (target) {
          ColorPickerTarget.THEME -> onSelectCustomThemeColor(argb)
          ColorPickerTarget.FOLDER -> onSelectCustomFolderColor(argb)
          ColorPickerTarget.BACKGROUND -> onSelectCustomBackgroundColor(argb)
        }
      },
      onReset = {
        activeColorPickerTarget = null
        when (target) {
          ColorPickerTarget.THEME -> onSelectCustomThemeColor(null)
          ColorPickerTarget.FOLDER -> onSelectCustomFolderColor(null)
          ColorPickerTarget.BACKGROUND -> onSelectCustomBackgroundColor(null)
        }
      },
      onDismiss = { activeColorPickerTarget = null },
    )
  }
}

private enum class ColorPickerTarget {
  THEME,
  FOLDER,
  BACKGROUND,
}

private fun formatHexColor(argb: Long): String =
  String.format("#%06X", (argb.toInt() and 0xFFFFFF))

@Composable
private fun AnyColorPickerDialog(
  title: String,
  isFolderPreview: Boolean,
  initialColor: Color,
  onApply: (Long) -> Unit,
  onReset: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalAppPalette.current
  val initialArgb = initialColor.toArgb()
  val initialHsv = remember(initialColor) {
    FloatArray(3).also { android.graphics.Color.colorToHSV(initialArgb, it) }
  }
  var hue by remember(initialColor) { mutableFloatStateOf(initialHsv[0]) }
  var sat by remember(initialColor) { mutableFloatStateOf(initialHsv[1]) }
  var value by remember(initialColor) { mutableFloatStateOf(initialHsv[2]) }
  var hexText by remember(initialColor) { mutableStateOf(formatHexColor(initialArgb.toLong())) }
  var redText by remember(initialColor) { mutableStateOf(android.graphics.Color.red(initialArgb).toString()) }
  var greenText by remember(initialColor) { mutableStateOf(android.graphics.Color.green(initialArgb).toString()) }
  var blueText by remember(initialColor) { mutableStateOf(android.graphics.Color.blue(initialArgb).toString()) }

  val currentArgbInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
  val currentColor = Color(currentArgbInt)

  fun syncTextFieldsFromArgb(argb: Int) {
    hexText = formatHexColor(argb.toLong())
    redText = android.graphics.Color.red(argb).toString()
    greenText = android.graphics.Color.green(argb).toString()
    blueText = android.graphics.Color.blue(argb).toString()
  }

  fun syncFromHsv(newH: Float, newS: Float, newV: Float) {
    hue = newH.coerceIn(0f, 360f)
    sat = newS.coerceIn(0f, 1f)
    value = newV.coerceIn(0f, 1f)
    val c = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    syncTextFieldsFromArgb(c)
  }

  fun trySyncFromRgb(rStr: String, gStr: String, bStr: String) {
    val r = rStr.toIntOrNull()?.coerceIn(0, 255) ?: return
    val g = gStr.toIntOrNull()?.coerceIn(0, 255) ?: return
    val b = bStr.toIntOrNull()?.coerceIn(0, 255) ?: return
    val argb = android.graphics.Color.rgb(r, g, b)
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, hsv)
    hue = hsv[0]
    sat = hsv[1]
    value = hsv[2]
    hexText = formatHexColor(argb.toLong())
  }

  val quickPresets = remember {
    listOf(
      Color(0xFF00D8FF),
      Color(0xFF3B82F6),
      Color(0xFF6366F1),
      Color(0xFFA855F7),
      Color(0xFF10B981),
      Color(0xFFF59E0B),
      Color(0xFFEF4444),
      Color(0xFF3C424A),
      Color(0xFF091217),
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isFolderPreview) {
          Icon(
            imageVector = Icons.Default.Folder,
            contentDescription = null,
            tint = currentColor,
            modifier = Modifier.size(28.dp),
          )
        } else {
          Box(
            modifier =
              Modifier.size(24.dp)
                .clip(CircleShape)
                .background(currentColor)
                .border(1.5.dp, palette.cardBorder, CircleShape)
          )
        }
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // 2D Saturation x Value Color Canvas
        val pureHueColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(148.dp)
              .clip(RoundedCornerShape(12.dp))
              .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
              .pointerInput(hue) {
                detectTapGestures { offset ->
                  val newS = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                  val newV = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                  syncFromHsv(hue, newS, newV)
                }
              }
              .pointerInput(hue) {
                detectDragGestures { change, _ ->
                  change.consume()
                  val newS = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                  val newV = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                  syncFromHsv(hue, newS, newV)
                }
              }
              .testTag("color_picker_sv_canvas"),
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
              brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)),
            )
            drawRect(
              brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)),
            )
            val cx = sat * size.width
            val cy = (1f - value) * size.height
            drawCircle(
              color = Color.White,
              radius = 9.dp.toPx(),
              center = Offset(cx, cy),
              style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx()),
            )
            drawCircle(
              color = Color.Black.copy(alpha = 0.45f),
              radius = 10.5.dp.toPx(),
              center = Offset(cx, cy),
              style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
            )
          }
        }

        // Full 360-degree Rainbow Hue Slider Canvas
        val rainbowColors = remember {
          listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
          )
        }
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(24.dp)
              .clip(RoundedCornerShape(12.dp))
              .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
              .pointerInput(Unit) {
                detectTapGestures { offset ->
                  val newH = (offset.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                  syncFromHsv(newH, sat, value)
                }
              }
              .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                  change.consume()
                  val newH = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                  syncFromHsv(newH, sat, value)
                }
              }
              .testTag("color_picker_hue_bar"),
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.horizontalGradient(rainbowColors))
            val hx = (hue / 360f) * size.width
            drawCircle(
              color = Color.White,
              radius = 9.dp.toPx(),
              center = Offset(hx, size.height / 2f),
              style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx()),
            )
          }
        }

        // Quick Preset Swatches
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          quickPresets.forEach { preset ->
            val isSame = (preset.toArgb() and 0xFFFFFF) == (currentArgbInt and 0xFFFFFF)
            Box(
              modifier =
                Modifier.size(24.dp)
                  .clip(CircleShape)
                  .background(preset)
                  .border(
                    width = if (isSame) 2.5.dp else 1.dp,
                    color = if (isSame) Color.White else palette.cardBorder,
                    shape = CircleShape,
                  )
                  .clickable {
                    val hsv = FloatArray(3)
                    android.graphics.Color.colorToHSV(preset.toArgb(), hsv)
                    syncFromHsv(hsv[0], hsv[1], hsv[2])
                  },
            )
          }
        }

        // RGB Code Inputs (R, G, B 0-255)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = redText,
            onValueChange = { input ->
              val digits = input.filter { it.isDigit() }.take(3)
              redText = digits
              trySyncFromRgb(digits, greenText, blueText)
            },
            singleLine = true,
            label = { Text("R") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("color_picker_r_input"),
          )
          OutlinedTextField(
            value = greenText,
            onValueChange = { input ->
              val digits = input.filter { it.isDigit() }.take(3)
              greenText = digits
              trySyncFromRgb(redText, digits, blueText)
            },
            singleLine = true,
            label = { Text("G") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("color_picker_g_input"),
          )
          OutlinedTextField(
            value = blueText,
            onValueChange = { input ->
              val digits = input.filter { it.isDigit() }.take(3)
              blueText = digits
              trySyncFromRgb(redText, greenText, digits)
            },
            singleLine = true,
            label = { Text("B") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("color_picker_b_input"),
          )
        }

        // Hex Input Row + Swatch Preview
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(currentColor)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp)),
          )
          OutlinedTextField(
            value = hexText,
            onValueChange = { input ->
              val cleaned = input.uppercase().take(7)
              hexText = cleaned
              val raw = cleaned.removePrefix("#")
              if (raw.length == 6) {
                raw.toLongOrNull(16)?.let { rgb ->
                  val argb = (0xFF000000L or rgb).toInt()
                  val hsv = FloatArray(3)
                  android.graphics.Color.colorToHSV(argb, hsv)
                  hue = hsv[0]
                  sat = hsv[1]
                  value = hsv[2]
                  redText = android.graphics.Color.red(argb).toString()
                  greenText = android.graphics.Color.green(argb).toString()
                  blueText = android.graphics.Color.blue(argb).toString()
                }
              }
            },
            singleLine = true,
            label = { Text("Hex (#RRGGBB)") },
            modifier = Modifier.weight(1f).testTag("color_picker_hex_input"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onApply(currentArgbInt.toLong() or 0xFF000000L) },
        modifier = Modifier.testTag("color_picker_apply_button"),
      ) {
        Text("Apply")
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onReset) {
          Text("Reset")
        }
        TextButton(onClick = onDismiss) {
          Text("Cancel")
        }
      }
    },
  )
}
