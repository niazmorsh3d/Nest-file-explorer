package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FileItem
import com.example.data.FileRepository
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PictureViewerScreen(
  images: List<FileItem>,
  initialIndex: Int,
  onClose: () -> Unit,
  onShare: (File) -> Unit,
  onDelete: (FileItem) -> Unit,
) {
  BackHandler { onClose() }

  val safeInitial = initialIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0))
  val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { images.size })
  val thumbListState = rememberLazyListState()
  val scope = rememberCoroutineScope()

  var showControls by remember { mutableStateOf(true) }
  var rotationDegrees by remember(pagerState.currentPage) { mutableFloatStateOf(0f) }
  var showInfoDialog by remember { mutableStateOf(false) }

  // Keep the active thumbnail visible in the bottom strip when swiping left/right
  LaunchedEffect(pagerState.currentPage, images.size) {
    if (images.isNotEmpty() && pagerState.currentPage in images.indices) {
      thumbListState.animateScrollToItem(pagerState.currentPage)
    }
  }

  val currentItem = images.getOrNull(pagerState.currentPage)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black)
        .testTag("picture_viewer_screen"),
  ) {
    HorizontalPager(
      state = pagerState,
      beyondViewportPageCount = 1,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      val img = images[page]
      var scale by remember(page) { mutableFloatStateOf(1f) }
      var offset by remember(page) { mutableStateOf(Offset.Zero) }

      Box(
        modifier =
          Modifier.fillMaxSize()
            .pointerInput(page) {
              detectTapGestures(
                onDoubleTap = {
                  if (scale > 1.05f) {
                    scale = 1f
                    offset = Offset.Zero
                  } else {
                    scale = 2.5f
                  }
                },
                onTap = {
                  showControls = !showControls
                },
              )
            }
            .pointerInput(page) {
              // Only consume drag/zoom when pinching (>= 2 fingers) or already zoomed in.
              // When at 1x scale with 1 finger, let HorizontalPager handle left/right swipes!
              awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                  val event = awaitPointerEvent()
                  val pressedCount = event.changes.count { it.pressed }
                  val zoom = event.calculateZoom()
                  val pan = event.calculatePan()

                  if (pressedCount >= 2 || scale > 1.02f) {
                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = newScale
                    offset = if (newScale > 1.02f) {
                      Offset(
                        x = (offset.x + pan.x).coerceIn(-800f, 800f),
                        y = (offset.y + pan.y).coerceIn(-800f, 800f),
                      )
                    } else {
                      Offset.Zero
                    }
                    event.changes.forEach { change ->
                      if (change.positionChanged()) change.consume()
                    }
                  }
                } while (event.changes.any { it.pressed })
              }
            },
        contentAlignment = Alignment.Center,
      ) {
        AsyncImage(
          model = img.contentUri ?: img.file,
          contentDescription = img.name,
          contentScale = ContentScale.Fit,
          modifier =
            Modifier.fillMaxSize()
              .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
                rotationZ = if (page == pagerState.currentPage) rotationDegrees else 0f
              },
        )
      }
    }

    // Top HUD
    AnimatedVisibility(
      visible = showControls,
      enter = fadeIn() + slideInVertically { -it },
      exit = fadeOut() + slideOutVertically { -it },
      modifier = Modifier.align(Alignment.TopCenter),
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.65f))
            .statusBarsPadding()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onClose, modifier = Modifier.testTag("close_picture_viewer")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close viewer", tint = Color.White)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = currentItem?.name ?: "",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${pagerState.currentPage + 1} of ${images.size}",
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.labelSmall,
          )
        }
        IconButton(onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f }) {
          Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate 90°", tint = Color.White)
        }
        IconButton(onClick = { showInfoDialog = true }) {
          Icon(Icons.Default.Info, contentDescription = "Image details", tint = Color.White)
        }
        currentItem?.let { item ->
          IconButton(onClick = { onShare(item.file) }) {
            Icon(Icons.Default.Share, contentDescription = "Share image", tint = Color.White)
          }
          IconButton(onClick = { onDelete(item) }) {
            Icon(Icons.Default.Delete, contentDescription = "Delete image", tint = Color.White)
          }
        }
      }
    }

    // Bottom Thumbnail Strip (previous / next images — hides & shows on single tap)
    AnimatedVisibility(
      visible = showControls && images.size > 1,
      enter = fadeIn() + slideInVertically { it },
      exit = fadeOut() + slideOutVertically { it },
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      LazyRow(
        state = thumbListState,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
          Modifier.fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.65f))
            .navigationBarsPadding()
            .testTag("picture_thumbnail_strip"),
      ) {
        itemsIndexed(images) { idx, img ->
          val active = idx == pagerState.currentPage
          AsyncImage(
            model = img.contentUri ?: img.file,
            contentDescription = img.name,
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(if (active) 58.dp else 50.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(
                  width = if (active) 2.dp else 0.dp,
                  color = if (active) Color(0xFF00D8FF) else Color.Transparent,
                  shape = RoundedCornerShape(8.dp),
                )
                .clickable {
                  scope.launch { pagerState.animateScrollToPage(idx) }
                },
          )
        }
      }
    }
  }

  if (showInfoDialog && currentItem != null) {
    val dimensions = remember(currentItem.path) {
      val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(currentItem.path, opts)
      if (opts.outWidth > 0 && opts.outHeight > 0) "${opts.outWidth} × ${opts.outHeight} px" else "Unknown"
    }
    AlertDialog(
      onDismissRequest = { showInfoDialog = false },
      title = { Text(currentItem.name, fontWeight = FontWeight.SemiBold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Resolution: $dimensions")
          Text("Size: ${FileRepository.formatBytes(currentItem.sizeBytes)}")
          Text("Modified: ${formatDate(currentItem.lastModified)}")
          Text("Path: ${currentItem.path}", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {
        TextButton(onClick = { showInfoDialog = false }) { Text("Close") }
      },
    )
  }
}
