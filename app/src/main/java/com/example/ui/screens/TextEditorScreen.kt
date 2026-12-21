package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WrapText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun TextEditorScreen(
  file: File,
  initialContent: String,
  onSave: (File, String, onSaved: () -> Unit) -> Unit,
  onClose: () -> Unit,
) {
  var content by remember(file.absolutePath) { mutableStateOf(initialContent) }
  val undoStack = remember(file.absolutePath) { mutableStateListOf<String>() }
  val redoStack = remember(file.absolutePath) { mutableStateListOf<String>() }

  var fontSizeSp by remember { mutableIntStateOf(14) }
  var wordWrap by remember { mutableStateOf(true) }
  var showFindReplace by remember { mutableStateOf(false) }
  var findQuery by remember { mutableStateOf("") }
  var replaceQuery by remember { mutableStateOf("") }
  var showDiscardDialog by remember { mutableStateOf(false) }

  val isDirty = content != initialContent
  val lines = remember(content) { content.split("\n") }
  val wordCount = remember(content) {
    content.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0
  }

  fun updateContent(next: String) {
    if (next == content) return
    if (undoStack.size >= 40) undoStack.removeAt(0)
    undoStack.add(content)
    redoStack.clear()
    content = next
  }

  fun attemptClose() {
    if (isDirty) showDiscardDialog = true else onClose()
  }

  BackHandler { attemptClose() }

  Surface(
    color = MaterialTheme.colorScheme.background,
    modifier = Modifier.fillMaxSize().testTag("text_editor_screen"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .imePadding(),
    ) {
      // Top Editor Toolbar
      Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp) {
        Column {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(onClick = { attemptClose() }, modifier = Modifier.testTag("close_text_editor")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close editor")
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isDirty) "${file.name} •" else file.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${lines.size} lines • $wordCount words • ${content.length} chars",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = {
                if (undoStack.isNotEmpty()) {
                  redoStack.add(content)
                  content = undoStack.removeAt(undoStack.lastIndex)
                }
              },
              enabled = undoStack.isNotEmpty(),
            ) {
              Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
            }
            IconButton(
              onClick = {
                if (redoStack.isNotEmpty()) {
                  undoStack.add(content)
                  content = redoStack.removeAt(redoStack.lastIndex)
                }
              },
              enabled = redoStack.isNotEmpty(),
            ) {
              Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
            }
            IconButton(onClick = { showFindReplace = !showFindReplace }) {
              Icon(
                Icons.Default.FindReplace,
                contentDescription = "Find and replace",
                tint = if (showFindReplace) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(
              onClick = { onSave(file, content) {} },
              modifier = Modifier.testTag("save_text_button"),
            ) {
              Icon(
                Icons.Default.Save,
                contentDescription = "Save file",
                tint = if (isDirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          // Secondary Quick Settings Bar
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = file.extension.uppercase().ifBlank { "TXT" },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.weight(1f))
            IconButton(
              onClick = { fontSizeSp = if (fontSizeSp >= 22) 12 else fontSizeSp + 2 },
              modifier = Modifier.padding(0.dp),
            ) {
              Icon(Icons.Default.FormatSize, contentDescription = "Cycle font size")
            }
            Text("${fontSizeSp}sp", style = MaterialTheme.typography.labelSmall)
            IconButton(onClick = { wordWrap = !wordWrap }) {
              Icon(
                Icons.Default.WrapText,
                contentDescription = "Toggle word wrap",
                tint = if (wordWrap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Find & Replace Bar
      AnimatedVisibility(visible = showFindReplace) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = findQuery,
                onValueChange = { findQuery = it },
                label = { Text("Find") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = replaceQuery,
                onValueChange = { replaceQuery = it },
                label = { Text("Replace") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { showFindReplace = false }) {
                Icon(Icons.Default.Close, contentDescription = "Close find")
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  if (findQuery.isNotEmpty() && content.contains(findQuery)) {
                    updateContent(content.replaceFirst(findQuery, replaceQuery))
                  }
                },
                enabled = findQuery.isNotEmpty(),
              ) {
                Text("Replace Next")
              }
              Button(
                onClick = {
                  if (findQuery.isNotEmpty() && content.contains(findQuery)) {
                    updateContent(content.replace(findQuery, replaceQuery))
                  }
                },
                enabled = findQuery.isNotEmpty(),
              ) {
                Text("Replace All")
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Editor Body
      val verticalScroll = rememberScrollState()
      val horizontalScroll = rememberScrollState()

      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .verticalScroll(verticalScroll)
            .then(if (!wordWrap) Modifier.horizontalScroll(horizontalScroll) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
      ) {
        if (content.isEmpty()) {
          Text(
            text = "Start typing...",
            fontFamily = FontFamily.Monospace,
            fontSize = fontSizeSp.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          )
        }
        BasicTextField(
          value = content,
          onValueChange = { updateContent(it) },
          textStyle =
            TextStyle(
              fontFamily = FontFamily.Monospace,
              fontSize = fontSizeSp.sp,
              lineHeight = (fontSizeSp + 6).sp,
              color = MaterialTheme.colorScheme.onBackground,
            ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier = Modifier.fillMaxWidth().testTag("text_editor_field"),
        )
      }
    }
  }

  if (showDiscardDialog) {
    AlertDialog(
      onDismissRequest = { showDiscardDialog = false },
      title = { Text("Unsaved Changes") },
      text = { Text("Save changes to ${file.name} before closing?") },
      confirmButton = {
        Button(onClick = {
          showDiscardDialog = false
          onSave(file, content) { onClose() }
        }) {
          Text("Save & Close")
        }
      },
      dismissButton = {
        Row {
          TextButton(onClick = {
            showDiscardDialog = false
            onClose()
          }) {
            Text("Discard", color = MaterialTheme.colorScheme.error)
          }
          TextButton(onClick = { showDiscardDialog = false }) {
            Text("Cancel")
          }
        }
      },
    )
  }
}
