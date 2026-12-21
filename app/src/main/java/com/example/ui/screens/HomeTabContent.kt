package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FileItem
import com.example.data.FileRepository
import com.example.data.LibraryCategory
import com.example.ui.MainUiState
import com.example.ui.theme.LocalAppPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTabContent(
  uiState: MainUiState,
  recycleBinEnabled: Boolean,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSubmitSearch: () -> Unit,
  onOpenSettingsTab: () -> Unit,
  onOpenInternalStorage: () -> Unit,
  onOpenSdCard: () -> Unit,
  onOpenRecycleBin: () -> Unit,
  onOpenCategory: (LibraryCategory) -> Unit,
  onOpenDownloads: () -> Unit,
  onOpenApps: () -> Unit,
  onOpenSearchResult: (FileItem, List<FileItem>) -> Unit,
) {
  val palette = LocalAppPalette.current
  val stats = uiState.storageStats

  Column(
    modifier = Modifier.fillMaxSize()
  ) {
    // Top Header Bar: "Nest" + Search pill + Tune icon
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = buildAnnotatedString {
          withStyle(SpanStyle(color = palette.accentCyan, fontWeight = FontWeight.Bold)) {
            append("N")
          }
          withStyle(SpanStyle(color = palette.textPrimary, fontWeight = FontWeight.Bold)) {
            append("est")
          }
        },
        fontSize = 22.sp,
        maxLines = 1,
      )

      Spacer(Modifier.width(12.dp))

      // Pill Search Box
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.searchSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.weight(1f).height(40.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Search",
            tint = palette.textSecondary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (uiState.searchQuery.isEmpty()) {
              Text(
                text = "Search",
                color = palette.textSecondary,
                fontSize = 14.sp,
              )
            }
            BasicTextField(
              value = uiState.searchQuery,
              onValueChange = onSearchQueryChange,
              singleLine = true,
              textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
              cursorBrush = SolidColor(palette.accentCyan),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
              modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
            )
          }
          if (uiState.searchQuery.isNotEmpty()) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Clear search",
              tint = palette.textSecondary,
              modifier =
                Modifier.size(16.dp)
                  .clickable { onSearchQueryChange("") },
            )
          }
        }
      }

      Spacer(Modifier.width(2.dp))

      IconButton(
        onClick = onOpenSettingsTab,
        modifier = Modifier.testTag("home_tune_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Settings,
          contentDescription = "Settings",
          tint = palette.textSecondary,
        )
      }
    }

    if (uiState.searchQuery.isNotBlank()) {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          Text(
            text = "Search Results (${uiState.searchResults.size})",
            color = palette.textPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
        if (uiState.searchResults.isEmpty()) {
          item {
            Text(
              text = "No matching files found.",
              color = palette.textSecondary,
              modifier = Modifier.padding(vertical = 20.dp),
            )
          }
        } else {
          items(uiState.searchResults, key = { it.path }) { item ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = palette.cardSurface,
              border = BorderStroke(1.dp, palette.cardBorder),
              modifier = Modifier.fillMaxWidth().clickable { onOpenSearchResult(item, uiState.searchResults) },
            ) {
              Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                FileIconBadge(item = item, sizeDp = 40)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.name, color = palette.textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    if (item.isDirectory) "Folder" else FileRepository.formatBytes(item.sizeBytes),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }
        }
      }
    } else {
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
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        // 1. Top: File Type Count Cards (Images, Videos, Audio, Documents, Downloads, App Manager)
        item {
          val imgCount = uiState.libraryCounts[LibraryCategory.IMAGES] ?: 0
          val vidCount = uiState.libraryCounts[LibraryCategory.VIDEOS] ?: 0
          val audCount = uiState.libraryCounts[LibraryCategory.AUDIO] ?: 0
          val docCount = uiState.libraryCounts[LibraryCategory.DOCUMENTS] ?: 0

          Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HomeCategoryCard(
                title = "Images",
                subtitle = "$imgCount files",
                icon = Icons.Outlined.Image,
                modifier = Modifier.weight(1f).testTag("home_cat_images"),
                onClick = { onOpenCategory(LibraryCategory.IMAGES) },
              )
              HomeCategoryCard(
                title = "Videos",
                subtitle = "$vidCount files",
                icon = Icons.Outlined.PlayCircleOutline,
                modifier = Modifier.weight(1f).testTag("home_cat_videos"),
                onClick = { onOpenCategory(LibraryCategory.VIDEOS) },
              )
              HomeCategoryCard(
                title = "Audio",
                subtitle = "$audCount tracks",
                icon = Icons.Default.GraphicEq,
                modifier = Modifier.weight(1f).testTag("home_cat_audio"),
                onClick = { onOpenCategory(LibraryCategory.AUDIO) },
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HomeCategoryCard(
                title = "Documents",
                subtitle = "$docCount files",
                icon = Icons.Outlined.PictureAsPdf,
                modifier = Modifier.weight(1f).testTag("home_cat_documents"),
                onClick = { onOpenCategory(LibraryCategory.DOCUMENTS) },
              )
              HomeCategoryCard(
                title = "Downloads",
                subtitle = "${stats.downloadsCount} items",
                icon = Icons.Default.Download,
                modifier = Modifier.weight(1f).testTag("home_cat_downloads"),
                onClick = onOpenDownloads,
              )
              HomeCategoryCard(
                title = "App Manager",
                subtitle = "${stats.appsCount} apps",
                icon = Icons.Default.Android,
                modifier = Modifier.weight(1f).testTag("home_cat_apps"),
                onClick = onOpenApps,
              )
            }
          }
        }

        // 2. Second Row (Thumb-Reach): Internal Storage, SD Card & optional Recycle Bin (without progress ring)
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularStorageCard(
              title = "Internal",
              badgeText = "${stats.usedPercent}%",
              progress = stats.usedPercent / 100f,
              primarySubtitle = "${FileRepository.formatCompactGb(stats.usedBytes)} / ${FileRepository.formatCompactGb(stats.totalBytes)}",
              secondarySubtitle = "Free ${FileRepository.formatCompactGb(stats.freeBytes)}",
              icon = Icons.Default.Smartphone,
              showProgressRing = true,
              modifier = Modifier.weight(1f).testTag("home_internal_storage_tile"),
              onClick = onOpenInternalStorage,
            )

            CircularStorageCard(
              title = "SD Card",
              badgeText = "${stats.sdUsedPercent}%",
              progress = if (stats.hasSdCard) stats.sdUsedPercent / 100f else 0.06f,
              primarySubtitle = if (stats.hasSdCard) {
                "${FileRepository.formatCompactGb(stats.sdUsedBytes)} / ${FileRepository.formatCompactGb(stats.sdTotalBytes)}"
              } else {
                "No card"
              },
              secondarySubtitle = if (stats.hasSdCard) {
                "Free ${FileRepository.formatCompactGb(stats.sdFreeBytes)}"
              } else {
                "Tap to check"
              },
              icon = Icons.Default.SdCard,
              showProgressRing = true,
              modifier = Modifier.weight(1f).testTag("home_sd_card_tile"),
              onClick = onOpenSdCard,
            )

            if (recycleBinEnabled) {
              CircularStorageCard(
                title = "Recycle Bin",
                badgeText = "${stats.recycleBinCount}",
                progress = 0f,
                primarySubtitle = "${stats.recycleBinCount} item(s)",
                secondarySubtitle = FileRepository.formatBytes(stats.recycleBinBytes),
                icon = Icons.Default.DeleteOutline,
                showProgressRing = false,
                modifier = Modifier.weight(1f).testTag("home_recycle_bin_tile"),
                onClick = onOpenRecycleBin,
              )
            }
          }
        }
      }
      }
    }
  }
}

@Composable
private fun CircularStorageCard(
  title: String,
  badgeText: String,
  progress: Float,
  primarySubtitle: String,
  secondarySubtitle: String,
  icon: ImageVector,
  showProgressRing: Boolean = true,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val palette = LocalAppPalette.current
  val animatedProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0.05f, 1f),
    animationSpec = tween(durationMillis = 700),
    label = "circularStorageProgress",
  )

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.fillMaxWidth()
          .aspectRatio(1f)
          .clip(CircleShape)
          .clickable(onClick = onClick),
    ) {
      Surface(
        shape = CircleShape,
        color = palette.cardSurface,
        border = if (!showProgressRing) BorderStroke(1.dp, palette.cardBorder) else null,
        modifier = Modifier.fillMaxSize().padding(4.dp),
      ) {}

      if (showProgressRing) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val strokePx = 4.5.dp.toPx()
          val glowStrokePx = 8.dp.toPx()
          val inset = glowStrokePx / 2f
          val arcSize = Size(size.width - glowStrokePx, size.height - glowStrokePx)
          val topLeft = Offset(inset, inset)
          val sweep = 360f * animatedProgress

          drawArc(
            color = palette.progressTrack,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
          )

          drawArc(
            color = palette.accentGlow.copy(alpha = 0.22f),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = glowStrokePx, cap = StrokeCap.Round),
          )

          drawArc(
            brush = Brush.sweepGradient(
              colors = listOf(palette.accentCyan, palette.accentGlow, palette.accentCyan)
            ),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 10.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = palette.accentCyan,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
          text = badgeText,
          color = palette.accentCyan,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        Text(
          text = title,
          color = palette.textPrimary,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    Text(
      text = primarySubtitle,
      color = palette.textPrimary.copy(alpha = 0.9f),
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = secondarySubtitle,
      color = palette.textSecondary,
      fontSize = 10.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun HomeCategoryCard(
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
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = palette.accentCyan,
        modifier = Modifier.size(26.dp),
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = title,
        color = palette.textPrimary,
        fontSize = 14.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        color = palette.textSecondary,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
