package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.example.data.OpenWithCandidate
import com.example.data.OpenWithRequest
import com.example.ui.theme.LocalAppPalette

@Composable
fun OpenWithDialog(
  request: OpenWithRequest,
  typeLabel: String,
  onOpen: (candidate: OpenWithCandidate, always: Boolean) -> Unit,
  onClearDefault: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalAppPalette.current
  var selectedKey by remember(request) {
    mutableStateOf(
      request.candidates.firstOrNull { it.isDefault }?.componentKey
        ?: request.candidates.firstOrNull()?.componentKey
    )
  }
  val selectedCandidate = remember(request, selectedKey) {
    request.candidates.firstOrNull { it.componentKey == selectedKey }
  }

  val duplicateLabels = remember(request.candidates) {
    request.candidates.groupingBy { it.label }.eachCount().filter { it.value > 1 }.keys
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = palette.cardSurface,
      border = BorderStroke(1.dp, palette.cardBorder),
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .widthIn(max = 460.dp)
        .testTag("open_with_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Open with",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.SemiBold,
              color = palette.textPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = request.file.name,
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("open_with_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close",
              tint = palette.textSecondary,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        if (request.savedDefault != null) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 20.dp, end = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Default saved for $typeLabel",
              fontSize = 12.sp,
              color = palette.textSecondary,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            TextButton(
              onClick = onClearDefault,
              modifier = Modifier.testTag("open_with_clear_default_button"),
            ) {
              Text(
                text = "Clear default",
                fontSize = 12.5.sp,
                color = palette.accentCyan,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }

        HorizontalDivider(color = palette.divider, thickness = 1.dp)

        if (request.candidates.isEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.Apps,
              contentDescription = null,
              tint = palette.textSecondary,
              modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
              text = "No installed app found to open this file.",
              style = MaterialTheme.typography.bodyMedium,
              color = palette.textSecondary,
            )
          }
          HorizontalDivider(color = palette.divider, thickness = 1.dp)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(
              onClick = onDismiss,
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text("Close")
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 360.dp),
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            items(
              items = request.candidates,
              key = { it.componentKey },
            ) { candidate ->
              val isSelected = candidate.componentKey == selectedKey
              val iconBitmap = remember(candidate.componentKey, candidate.icon) {
                runCatching { candidate.icon?.toBitmap(width = 96, height = 96)?.asImageBitmap() }.getOrNull()
              }
              val subtitle = when {
                candidate.isDefault -> "Default app"
                candidate.label in duplicateLabels -> candidate.packageName
                else -> null
              }

              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) palette.accentCyan.copy(alpha = 0.14f) else palette.cardSurface,
                border = if (isSelected) {
                  BorderStroke(1.dp, palette.accentCyan.copy(alpha = 0.55f))
                } else {
                  null
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { selectedKey = candidate.componentKey }
                  .testTag("open_with_item_${candidate.packageName}"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(palette.iconBoxBg),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (iconBitmap != null) {
                      Image(
                        bitmap = iconBitmap,
                        contentDescription = candidate.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(34.dp),
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = palette.accentCyan,
                        modifier = Modifier.size(24.dp),
                      )
                    }
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = candidate.label,
                      fontSize = 15.sp,
                      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                      color = palette.textPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                      Spacer(Modifier.height(1.dp))
                      Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = if (candidate.isDefault) palette.accentCyan else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  RadioButton(
                    selected = isSelected,
                    onClick = { selectedKey = candidate.componentKey },
                    colors = RadioButtonDefaults.colors(
                      selectedColor = palette.accentCyan,
                      unselectedColor = palette.textSecondary.copy(alpha = 0.65f),
                    ),
                  )
                }
              }
            }
          }

          HorizontalDivider(color = palette.divider, thickness = 1.dp)

          // Just once & Always action bar
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { selectedCandidate?.let { onOpen(it, false) } },
              enabled = selectedCandidate != null,
              border = BorderStroke(1.dp, palette.accentCyan.copy(alpha = 0.65f)),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.outlinedButtonColors(
                contentColor = palette.accentCyan,
              ),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("open_with_just_once_button"),
            ) {
              Text(
                text = "Just once",
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }

            Button(
              onClick = { selectedCandidate?.let { onOpen(it, true) } },
              enabled = selectedCandidate != null,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = palette.accentCyan,
                contentColor = palette.cardSurface,
              ),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("open_with_always_button"),
            ) {
              Text(
                text = "Always",
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}
