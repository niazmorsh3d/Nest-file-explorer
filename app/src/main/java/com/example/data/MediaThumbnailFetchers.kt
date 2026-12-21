package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.util.Size
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import coil.size.Dimension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "m4v", "ts", "wmv")
private val videoDecodeSemaphore = Semaphore(permits = 2)
private val pdfRenderSemaphore = Semaphore(permits = 2)

private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
  val w = src.width
  val h = src.height
  if (w <= maxDim && h <= maxDim) return src
  val scale = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
  val targetW = (w * scale).toInt().coerceAtLeast(1)
  val targetH = (h * scale).toInt().coerceAtLeast(1)
  val scaled = Bitmap.createScaledBitmap(src, targetW, targetH, true)
  if (scaled !== src) src.recycle()
  return scaled
}

private fun getCachedOrGenerateThumb(
  context: Context,
  file: File,
  tag: String,
  usePng: Boolean,
  maxDim: Int,
  generate: () -> Bitmap?,
): Pair<Bitmap, DataSource>? {
  val thumbDir = File(context.cacheDir, "nest_thumbs")
  if (!thumbDir.exists()) thumbDir.mkdirs()
  val ext = if (usePng) "png" else "jpg"
  val key = "${tag}_${file.absolutePath.hashCode()}_${file.length()}_${file.lastModified()}.$ext"
  val cacheFile = File(thumbDir, key)

  if (cacheFile.exists() && cacheFile.length() > 0L) {
    val opts = BitmapFactory.Options().apply {
      inPreferredConfig = if (usePng) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
    }
    val decoded = BitmapFactory.decodeFile(cacheFile.absolutePath, opts)
    if (decoded != null) return decoded to DataSource.DISK
  }

  val generated = generate() ?: return null
  val compact = scaleDownIfNeeded(generated, maxDim)
  runCatching {
    FileOutputStream(cacheFile).use { out ->
      compact.compress(
        if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
        if (usePng) 100 else 82,
        out,
      )
    }
  }
  return compact to DataSource.DISK
}

class VideoThumbnailFetcher(
  private val file: File,
  private val options: Options,
) : Fetcher {

  override suspend fun fetch(): FetchResult? {
    val reqW = ((options.size.width as? Dimension.Pixels)?.px ?: 160).coerceIn(64, 180)
    val reqH = ((options.size.height as? Dimension.Pixels)?.px ?: 160).coerceIn(64, 180)
    val maxDim = maxOf(reqW, reqH)

    val result = videoDecodeSemaphore.withPermit {
      withContext(Dispatchers.IO) {
        if (!file.exists() || !file.canRead()) return@withContext null
        getCachedOrGenerateThumb(
          context = options.context,
          file = file,
          tag = "vid",
          usePng = false,
          maxDim = maxDim,
        ) {
          val fromThumbnailUtils = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              ThumbnailUtils.createVideoThumbnail(file, Size(reqW, reqH), CancellationSignal())
            } else {
              @Suppress("DEPRECATION")
              ThumbnailUtils.createVideoThumbnail(
                file.absolutePath,
                android.provider.MediaStore.Images.Thumbnails.MINI_KIND,
              )
            }
          } catch (_: Exception) {
            null
          }
          if (fromThumbnailUtils != null) return@getCachedOrGenerateThumb fromThumbnailUtils

          val retriever = MediaMetadataRetriever()
          try {
            retriever.setDataSource(file.absolutePath)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
              retriever.getScaledFrameAtTime(
                -1L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                reqW,
                reqH,
              ) ?: retriever.getFrameAtTime(-1L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } else {
              retriever.getFrameAtTime(-1L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
          } catch (_: Exception) {
            null
          } finally {
            runCatching { retriever.release() }
          }
        }
      }
    } ?: return null

    return DrawableResult(
      drawable = BitmapDrawable(options.context.resources, result.first),
      isSampled = true,
      dataSource = result.second,
    )
  }

  class Factory : Fetcher.Factory<File> {
    override fun create(data: File, options: Options, imageLoader: ImageLoader): Fetcher? {
      if (data.isDirectory) return null
      return if (data.extension.lowercase() in VIDEO_EXTENSIONS) {
        VideoThumbnailFetcher(data, options)
      } else {
        null
      }
    }
  }
}

class ApkIconFetcher(
  private val file: File,
  private val options: Options,
) : Fetcher {

  override suspend fun fetch(): FetchResult? {
    val reqW = ((options.size.width as? Dimension.Pixels)?.px ?: 144).coerceIn(64, 180)
    val reqH = ((options.size.height as? Dimension.Pixels)?.px ?: 144).coerceIn(64, 180)

    val result = withContext(Dispatchers.IO) {
      if (!file.exists() || !file.canRead()) return@withContext null
      getCachedOrGenerateThumb(
        context = options.context,
        file = file,
        tag = "apk",
        usePng = true,
        maxDim = maxOf(reqW, reqH),
      ) {
        val pm = options.context.packageManager
        val pkgInfo = try {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0))
          } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(file.absolutePath, 0)
          }
        } catch (_: Exception) {
          null
        } ?: return@getCachedOrGenerateThumb null

        val appInfo = pkgInfo.applicationInfo ?: return@getCachedOrGenerateThumb null
        appInfo.sourceDir = file.absolutePath
        appInfo.publicSourceDir = file.absolutePath

        try {
          val drawable = appInfo.loadIcon(pm) ?: return@getCachedOrGenerateThumb null
          drawable.toBitmap(width = reqW, height = reqH, config = Bitmap.Config.ARGB_8888)
        } catch (_: Exception) {
          null
        }
      }
    } ?: return null

    return DrawableResult(
      drawable = BitmapDrawable(options.context.resources, result.first),
      isSampled = true,
      dataSource = result.second,
    )
  }

  class Factory : Fetcher.Factory<File> {
    override fun create(data: File, options: Options, imageLoader: ImageLoader): Fetcher? {
      if (data.isDirectory) return null
      return if (data.extension.equals("apk", ignoreCase = true)) {
        ApkIconFetcher(data, options)
      } else {
        null
      }
    }
  }
}

class PdfThumbnailFetcher(
  private val file: File,
  private val options: Options,
) : Fetcher {

  override suspend fun fetch(): FetchResult? {
    val reqW = ((options.size.width as? Dimension.Pixels)?.px ?: 160).coerceIn(64, 180)
    val reqH = ((options.size.height as? Dimension.Pixels)?.px ?: 160).coerceIn(64, 180)
    val maxDim = maxOf(reqW, reqH)

    val result = pdfRenderSemaphore.withPermit {
      withContext(Dispatchers.IO) {
        if (!file.exists() || !file.canRead()) return@withContext null
        getCachedOrGenerateThumb(
          context = options.context,
          file = file,
          tag = "pdf",
          usePng = false,
          maxDim = maxDim,
        ) {
          var pfd: ParcelFileDescriptor? = null
          var renderer: PdfRenderer? = null
          var page: PdfRenderer.Page? = null
          try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            if (renderer.pageCount <= 0) return@getCachedOrGenerateThumb null
            page = renderer.openPage(0)
            val pageW = page.width.coerceAtLeast(1)
            val pageH = page.height.coerceAtLeast(1)
            val scale = minOf(maxDim.toFloat() / pageW, maxDim.toFloat() / pageH)
            val bmpW = (pageW * scale).toInt().coerceAtLeast(64)
            val bmpH = (pageH * scale).toInt().coerceAtLeast(64)
            val out = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            out.eraseColor(Color.WHITE)
            page.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            out
          } catch (_: Exception) {
            null
          } finally {
            runCatching { page?.close() }
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
          }
        }
      }
    } ?: return null

    return DrawableResult(
      drawable = BitmapDrawable(options.context.resources, result.first),
      isSampled = true,
      dataSource = result.second,
    )
  }

  class Factory : Fetcher.Factory<File> {
    override fun create(data: File, options: Options, imageLoader: ImageLoader): Fetcher? {
      if (data.isDirectory) return null
      return if (data.extension.equals("pdf", ignoreCase = true)) {
        PdfThumbnailFetcher(data, options)
      } else {
        null
      }
    }
  }
}
