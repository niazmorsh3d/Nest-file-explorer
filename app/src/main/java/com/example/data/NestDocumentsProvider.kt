package com.example.data

import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Point
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import com.example.R
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream

/**
 * Exposes Nest File Explorer storage roots inside Android's system Files / DocumentsUI
 * upload picker (used by Chrome and other apps).
 */
class NestDocumentsProvider : DocumentsProvider() {

  private lateinit var repository: FileRepository

  override fun onCreate(): Boolean {
    val ctx = context ?: return false
    repository = FileRepository(ctx.applicationContext)
    return true
  }

  private fun allowedRoots(): List<Pair<String, File>> {
    val roots = mutableListOf<Pair<String, File>>()
    val main = repository.getMainStorageRoot()
    if (main.exists() && main.canRead()) {
      roots += ROOT_INTERNAL to main
    }
    val sd = repository.getSdCardRoot()
    if (sd != null && sd.exists() && sd.canRead() && sd.canonicalPath != main.canonicalPath) {
      roots += ROOT_SD to sd
    }
    return roots
  }

  private fun resolveSafeFile(documentId: String): File {
    val rootMatch = allowedRoots().firstOrNull { (rootId, _) -> rootId == documentId }
    if (rootMatch != null) return rootMatch.second.canonicalFile

    val candidate = File(documentId)
    val canonical = runCatching { candidate.canonicalFile }.getOrNull()
      ?: throw FileNotFoundException("Invalid path: $documentId")
    val allowed = allowedRoots().any { (_, root) ->
      val rootCanonical = runCatching { root.canonicalPath }.getOrNull() ?: return@any false
      canonical.path == rootCanonical || canonical.path.startsWith(rootCanonical + File.separator)
    }
    if (!allowed || !canonical.exists()) {
      throw FileNotFoundException("Document not found: $documentId")
    }
    return canonical
  }

  override fun queryRoots(projection: Array<out String>?): Cursor {
    val result = MatrixCursor(projection ?: DEFAULT_ROOT_PROJECTION)
    val ctx = context ?: return result
    val appTitle = ctx.getString(R.string.app_name)
    for ((rootId, rootDir) in allowedRoots()) {
      val summary = if (rootId == ROOT_INTERNAL) "Internal Storage" else "SD Card"
      result.newRow().apply {
        add(Root.COLUMN_ROOT_ID, rootId)
        add(Root.COLUMN_DOCUMENT_ID, rootDir.canonicalPath)
        add(Root.COLUMN_TITLE, appTitle)
        add(Root.COLUMN_SUMMARY, summary)
        add(Root.COLUMN_ICON, R.mipmap.ic_launcher)
        add(Root.COLUMN_FLAGS, Root.FLAG_LOCAL_ONLY or Root.FLAG_SUPPORTS_IS_CHILD)
        add(Root.COLUMN_AVAILABLE_BYTES, rootDir.freeSpace)
        add(Root.COLUMN_MIME_TYPES, "*/*")
      }
    }
    return result
  }

  override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
    val result = MatrixCursor(projection ?: DEFAULT_DOCUMENT_PROJECTION)
    includeFile(result, resolveSafeFile(documentId))
    return result
  }

  override fun queryChildDocuments(
    parentDocumentId: String,
    projection: Array<out String>?,
    sortOrder: String?,
  ): Cursor {
    val result = MatrixCursor(projection ?: DEFAULT_DOCUMENT_PROJECTION)
    val parent = resolveSafeFile(parentDocumentId)
    val children = parent.listFiles()
      ?.filter { !it.name.startsWith(".") }
      ?.sortedWith(
        compareByDescending<File> { it.isDirectory }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      )
      .orEmpty()
    for (child in children) {
      includeFile(result, child)
    }
    return result
  }

  override fun getDocumentType(documentId: String): String {
    val file = resolveSafeFile(documentId)
    return if (file.isDirectory) Document.MIME_TYPE_DIR else FileRepository.getMimeType(file)
  }

  override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean {
    return runCatching {
      val parent = resolveSafeFile(parentDocumentId).path
      val child = resolveSafeFile(documentId).path
      child == parent || child.startsWith(parent + File.separator)
    }.getOrDefault(false)
  }

  override fun openDocument(
    documentId: String,
    mode: String,
    signal: CancellationSignal?,
  ): ParcelFileDescriptor {
    val file = resolveSafeFile(documentId)
    if (file.isDirectory) {
      throw FileNotFoundException("Cannot open directory: $documentId")
    }
    val accessMode = ParcelFileDescriptor.parseMode(mode)
    return ParcelFileDescriptor.open(file, accessMode)
  }

  override fun openDocumentThumbnail(
    documentId: String,
    sizeHint: Point?,
    signal: CancellationSignal?,
  ): AssetFileDescriptor {
    val file = resolveSafeFile(documentId)
    if (file.isDirectory) {
      throw FileNotFoundException("Directory has no thumbnail: $documentId")
    }
    val ctx = context ?: throw FileNotFoundException("Context unavailable")
    val targetSize = (sizeHint?.x ?: 256).coerceIn(128, 512)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    var sample = 1
    while (bounds.outWidth / sample > targetSize * 2 || bounds.outHeight / sample > targetSize * 2) {
      sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = BitmapFactory.decodeFile(file.absolutePath, opts)
      ?: return AssetFileDescriptor(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), 0, AssetFileDescriptor.UNKNOWN_LENGTH)

    val thumbDir = File(ctx.cacheDir, "doc_thumbs").apply { mkdirs() }
    val thumbFile = File(thumbDir, "${file.absolutePath.hashCode()}_${file.lastModified()}.jpg")
    if (!thumbFile.exists()) {
      FileOutputStream(thumbFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
      }
    }
    bitmap.recycle()
    val pfd = ParcelFileDescriptor.open(thumbFile, ParcelFileDescriptor.MODE_READ_ONLY)
    return AssetFileDescriptor(pfd, 0, AssetFileDescriptor.UNKNOWN_LENGTH)
  }

  private fun includeFile(cursor: MatrixCursor, file: File) {
    val mimeType = if (file.isDirectory) Document.MIME_TYPE_DIR else FileRepository.getMimeType(file)
    var flags = 0
    if (!file.isDirectory && mimeType.startsWith("image/")) {
      flags = flags or Document.FLAG_SUPPORTS_THUMBNAIL
    }
    val displayName = when (file.canonicalPath) {
      repository.getMainStorageRoot().canonicalPath -> "Internal Storage"
      repository.getSdCardRoot()?.canonicalPath -> "SD Card"
      else -> file.name
    }
    cursor.newRow().apply {
      add(Document.COLUMN_DOCUMENT_ID, file.canonicalPath)
      add(Document.COLUMN_DISPLAY_NAME, displayName)
      add(Document.COLUMN_MIME_TYPE, mimeType)
      add(Document.COLUMN_SIZE, if (file.isDirectory) null else file.length())
      add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
      add(Document.COLUMN_FLAGS, flags)
    }
  }

  companion object {
    private const val ROOT_INTERNAL = "nest_root_internal"
    private const val ROOT_SD = "nest_root_sd"

    private val DEFAULT_ROOT_PROJECTION = arrayOf(
      Root.COLUMN_ROOT_ID,
      Root.COLUMN_DOCUMENT_ID,
      Root.COLUMN_TITLE,
      Root.COLUMN_SUMMARY,
      Root.COLUMN_ICON,
      Root.COLUMN_FLAGS,
      Root.COLUMN_AVAILABLE_BYTES,
      Root.COLUMN_MIME_TYPES,
    )

    private val DEFAULT_DOCUMENT_PROJECTION = arrayOf(
      Document.COLUMN_DOCUMENT_ID,
      Document.COLUMN_DISPLAY_NAME,
      Document.COLUMN_MIME_TYPE,
      Document.COLUMN_SIZE,
      Document.COLUMN_LAST_MODIFIED,
      Document.COLUMN_FLAGS,
    )
  }
}
