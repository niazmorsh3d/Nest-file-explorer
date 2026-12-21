package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CleanReport
import com.example.data.FileRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageCleanerSheet(
  report: CleanReport?,
  isAnalyzing: Boolean,
  recycleBinEnabled: Boolean,
  onClean: (cache: Boolean, temp: Boolean, emptyFolders: Boolean, recycleBin: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var cleanCache by remember { mutableStateOf(true) }
  var cleanTemp by remember { mutableStateOf(true) }
  var cleanEmpty by remember { mutableStateOf(true) }
  var cleanTrash by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Outlined.CleaningServices,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text = "Storage Cleaner",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }
      Spacer(Modifier.height(12.dp))

      if (isAnalyzing || report == null) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularProgressIndicator()
          Spacer(Modifier.width(14.dp))
          Text("Scanning cache and temporary files...")
        }
      } else {
        CleanerOptionRow(
          title = "App Cache Files",
          subtitle = "${report.cacheFiles.size} file(s) • ${FileRepository.formatBytes(report.cacheBytes)}",
          checked = cleanCache,
          onCheckedChange = { cleanCache = it },
        )
        CleanerOptionRow(
          title = "Temporary & Log Files (.tmp, .bak, .log)",
          subtitle = "${report.tempFiles.size} file(s) • ${FileRepository.formatBytes(report.tempBytes)}",
          checked = cleanTemp,
          onCheckedChange = { cleanTemp = it },
        )
        CleanerOptionRow(
          title = "Empty Folders",
          subtitle = "${report.emptyFolders.size} empty folder(s)",
          checked = cleanEmpty,
          onCheckedChange = { cleanEmpty = it },
        )
        if (recycleBinEnabled || report.recycleBinCount > 0) {
          CleanerOptionRow(
            title = "Empty Recycle Bin",
            subtitle = "${report.recycleBinCount} item(s) • ${FileRepository.formatBytes(report.recycleBinBytes)}",
            checked = cleanTrash,
            onCheckedChange = { cleanTrash = it },
          )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Cancel")
          }
          Button(
            onClick = { onClean(cleanCache, cleanTemp, cleanEmpty, cleanTrash) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("confirm_clean_button"),
          ) {
            Text("Clean Now")
          }
        }
      }
      Spacer(Modifier.height(20.dp))
    }
  }
}

@Composable
private fun CleanerOptionRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    Spacer(Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
