package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FileRepository
import com.example.data.LibraryCategory
import com.example.data.WifiServerState
import com.example.ui.MainUiState
import com.example.ui.MountedSafFolder
import com.example.ui.theme.LocalAppPalette

private data class ToolCardSpec(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val tag: String,
  val onClick: () -> Unit,
)

@Composable
fun ToolsTabContent(
  uiState: MainUiState,
  wifiState: WifiServerState,
  recycleBinEnabled: Boolean,
  onOpenApps: () -> Unit,
  onOpenRecycleBin: () -> Unit,
  onOpenLocker: () -> Unit,
  onOpenCleaner: () -> Unit,
  onOpenCategory: (LibraryCategory) -> Unit,
  onCreateNewTextFile: () -> Unit,
  onToggleWifiServer: (workspaceOnly: Boolean) -> Unit,
  onCopyUrl: (String) -> Unit,
  onMountSafFolder: (Uri) -> Unit,
  onOpenSafFolder: (MountedSafFolder) -> Unit = {},
) {
  val palette = LocalAppPalette.current
  val stats = uiState.storageStats
  val clipboardManager = LocalClipboardManager.current
  val safLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocumentTree()
  ) { uri ->
    if (uri != null) onMountSafFolder(uri)
  }

  val toolItems = buildList {
    add(ToolCardSpec("App Manager", "${stats.appsCount} installed apps", Icons.Default.Android, "tool_app_manager", onOpenApps))
    if (recycleBinEnabled) {
      add(ToolCardSpec("Recycle Bin", "${stats.recycleBinCount} items • ${FileRepository.formatBytes(stats.recycleBinBytes)}", Icons.Default.DeleteOutline, "tool_recycle_bin", onOpenRecycleBin))
    }
    add(ToolCardSpec("Private Locker", "${stats.lockerCount} locked items", Icons.Default.Lock, "tool_locker", onOpenLocker))
    add(ToolCardSpec("Junk Cleaner", "Clean cache & temp", Icons.Outlined.CleaningServices, "tool_cleaner", onOpenCleaner))
    add(ToolCardSpec("Music Player", "Built-in audio player", Icons.Outlined.MusicNote, "tool_music_player") { onOpenCategory(LibraryCategory.AUDIO) })
    add(ToolCardSpec("Picture Viewer", "Built-in photo viewer", Icons.Outlined.Image, "tool_picture_viewer") { onOpenCategory(LibraryCategory.IMAGES) })
    add(ToolCardSpec("Text Editor", "New note or code file", Icons.Outlined.Description, "tool_text_editor", onCreateNewTextFile))
    add(ToolCardSpec("External Drive", "Mount USB OTG / SAF", Icons.Outlined.FolderSpecial, "tool_saf_mount") { safLauncher.launch(null) })
  }

  Column(
    modifier = Modifier.fillMaxSize()
  ) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
      Text(
        text = "Tools & Utilities",
        color = palette.textPrimary,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Built-in managers, media viewers, cleaner & Wi-Fi share",
        color = palette.textSecondary,
        fontSize = 12.5.sp,
      )
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          toolItems.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              pair.forEach { tool ->
                ToolGridCard(
                  title = tool.title,
                  subtitle = tool.subtitle,
                  icon = tool.icon,
                  modifier = Modifier.weight(1f).testTag(tool.tag),
                  onClick = tool.onClick,
                )
              }
              if (pair.size == 1) {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }

      // Wi-Fi File Share Card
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
                  Icon(Icons.Default.Wifi, contentDescription = null, tint = palette.accentCyan)
                }
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Wi-Fi File Share (HTTP)", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                Text(
                  text = if (wifiState.isRunning) "Active on port ${wifiState.port}" else "Access files from any browser on your Wi-Fi",
                  color = palette.textSecondary,
                  fontSize = 12.sp,
                )
              }
            }

            if (wifiState.isRunning && wifiState.url.isNotBlank()) {
              Spacer(Modifier.height(10.dp))
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.iconBoxBg,
                border = BorderStroke(1.dp, palette.cardBorder),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = wifiState.url,
                    color = palette.accentCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(onClick = {
                    clipboardManager.setText(AnnotatedString(wifiState.url))
                    onCopyUrl("Copied ${wifiState.url}")
                  }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy URL", tint = palette.accentCyan)
                  }
                }
              }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (wifiState.isRunning) {
                Button(
                  onClick = { onToggleWifiServer(false) },
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                  modifier = Modifier.weight(1f).testTag("stop_wifi_server_button"),
                ) {
                  Icon(Icons.Default.Stop, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Stop Server")
                }
              } else {
                Button(
                  onClick = { onToggleWifiServer(false) },
                  modifier = Modifier.weight(1f).testTag("start_wifi_server_button"),
                ) {
                  Icon(Icons.Default.PlayArrow, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Share Storage")
                }
                FilledTonalButton(
                  onClick = { onToggleWifiServer(true) },
                  modifier = Modifier.weight(1f),
                ) {
                  Text("Workspace")
                }
              }
            }
          }
        }
      }

      if (uiState.mountedSafFolders.isNotEmpty()) {
        items(uiState.mountedSafFolders) { folder: MountedSafFolder ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.cardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onOpenSafFolder(folder) },
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.FolderSpecial, contentDescription = null, tint = palette.folderColor)
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(folder.name, color = palette.textPrimary, fontWeight = FontWeight.Medium)
                Text(folder.uri.toString(), color = palette.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ToolGridCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val palette = LocalAppPalette.current
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = palette.cardSurface,
    border = BorderStroke(1.dp, palette.cardBorder),
    modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(11.dp),
        color = palette.iconBoxBg,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = title, tint = palette.accentCyan, modifier = Modifier.size(21.dp))
        }
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = palette.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}
