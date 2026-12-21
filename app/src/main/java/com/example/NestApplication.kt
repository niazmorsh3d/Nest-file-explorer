package com.example

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.ApkIconFetcher
import com.example.data.PdfThumbnailFetcher
import com.example.data.VideoThumbnailFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi

class NestApplication : Application(), ImageLoaderFactory {
  @OptIn(ExperimentalCoroutinesApi::class)
  override fun newImageLoader(): ImageLoader {
    val thumbDispatcher = Dispatchers.IO.limitedParallelism(2)
    return ImageLoader.Builder(this)
      .components {
        add(VideoThumbnailFetcher.Factory())
        add(ApkIconFetcher.Factory())
        add(PdfThumbnailFetcher.Factory())
      }
      .fetcherDispatcher(thumbDispatcher)
      .decoderDispatcher(thumbDispatcher)
      .allowRgb565(true)
      .bitmapConfig(Bitmap.Config.RGB_565)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(0.25)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(cacheDir.resolve("coil_media_cache"))
          .maxSizePercent(0.03)
          .build()
      }
      .crossfade(false)
      .build()
  }
}
