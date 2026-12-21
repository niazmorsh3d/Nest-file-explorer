package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File
import java.io.InputStream
import java.io.OutputStream

class SafHelper(private val context: Context) {

  private val resolver get() = context.contentResolver

  /**
   * Returns true if [file] is `<volume>/Android/data`, `<volume>/Android/obb`,
   * or any descendant inside them on internal storage or an SD card.
   */
  fun isAndroidRestrictedPath(file: File): Boolean {
    val rel = getRelativePathForFile(file)?.trim('/') ?: return false
    return rel.equals("Android/data", ignoreCase = true) ||
      rel.equals("Android/obb", ignoreCase = true) ||
      rel.startsWith("Android/data/", ignoreCase = true) ||
      rel.startsWith("Android/obb/", ignoreCase = true)
  }

  /**
   * Returns true if [file] is directly `<volume>/Android/data` or `<volume>/Android/obb`.
   */
  fun isAndroidDataOrObbRoot(file: File): Boolean {
    val rel = getRelativePathForFile(file)?.trim('/') ?: return false
    return rel.equals("Android/data", ignoreCase = true) ||
      rel.equals("Android/obb", ignoreCase = true)
  }

  /**
   * Resolves the DocumentsUI external storage volume ID ("primary" or SD UUID) for [file].
   */
  fun getVolumeIdForFile(file: File): String? {
    val abs = normalizePath(file.absolutePath)
    val primaryRoot = Environment.getExternalStorageDirectory()?.let { normalizePath(it.absolutePath) }
    if (primaryRoot != null && (abs == primaryRoot || abs.startsWith("$primaryRoot/"))) {
      return "primary"
    }
    if (abs.startsWith("/storage/")) {
      val rest = abs.removePrefix("/storage/")
      val vol = rest.substringBefore('/')
      if (vol.isNotBlank() && vol != "self" && vol != "emulated") {
        return vol
      }
      if (vol == "emulated") {
        val afterEmulated = rest.removePrefix("emulated/")
        val userDir = afterEmulated.substringBefore('/')
        if (userDir.isNotBlank()) return "primary"
      }
    }
    return null
  }

  /**
   * Returns the path relative to its storage volume root, e.g. `"Android/data/com.foo"`.
   */
  fun getRelativePathForFile(file: File): String? {
    val abs = normalizePath(file.absolutePath)
    val primaryRoot = Environment.getExternalStorageDirectory()?.let { normalizePath(it.absolutePath) }
    if (primaryRoot != null) {
      if (abs == primaryRoot) return ""
      if (abs.startsWith("$primaryRoot/")) {
        return abs.removePrefix("$primaryRoot/")
      }
    }
    if (abs.startsWith("/storage/")) {
      val rest = abs.removePrefix("/storage/")
      val slashIdx = rest.indexOf('/')
      if (slashIdx < 0) return ""
      val vol = rest.substring(0, slashIdx)
      if (vol == "emulated") {
        val afterEmulated = rest.substring(slashIdx + 1)
        val userSlash = afterEmulated.indexOf('/')
        return if (userSlash < 0) "" else afterEmulated.substring(userSlash + 1)
      }
      if (vol != "self") {
        return rest.substring(slashIdx + 1)
      }
    }
    return null
  }

  /**
   * Reconstructs the volume root directory for a volume ID ("primary" or SD UUID).
   */
  fun getVolumeRootForId(volumeId: String): File? {
    return if (volumeId == "primary") {
      Environment.getExternalStorageDirectory()
    } else {
      val candidate = File("/storage/$volumeId")
      if (candidate.exists()) candidate else null
    }
  }

  /**
   * Reconstructs a [File] corresponding to an externalstorage document ID like `"primary:Android/data/pkg"`.
   */
  fun docIdToFile(docId: String): File? {
    val colonIdx = docId.indexOf(':')
    if (colonIdx <= 0) return null
    val vol = docId.substring(0, colonIdx)
    val rel = docId.substring(colonIdx + 1).trim('/')
    val root = getVolumeRootForId(vol) ?: return null
    return if (rel.isEmpty()) root else File(root, rel)
  }

  /**
   * Builds the `EXTRA_INITIAL_URI` for `ACTION_OPEN_DOCUMENT_TREE` targeting [directory].
   */
  fun buildInitialTreeUri(directory: File): Uri? {
    val vol = getVolumeIdForFile(directory) ?: return null
    val rel = getRelativePathForFile(directory)?.trim('/') ?: return null
    val docId = if (rel.isEmpty()) "$vol:" else "$vol:$rel"
    return DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, docId)
  }

  /**
   * Creates an `ACTION_OPEN_DOCUMENT_TREE` intent pre-focused on [directory].
   */
  fun createOpenTreeIntent(directory: File): Intent {
    val initialUri = buildInitialTreeUri(directory)
    return Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
      addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or
          Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
          Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
          Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
      )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && initialUri != null) {
        putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialUri)
      }
    }
  }

  /**
   * Returns a matching `(treeUri, targetDocId)` pair if a persisted SAF tree permission covers [directory].
   */
  fun findPersistedTreeFor(directory: File): Pair<Uri, String>? {
    val vol = getVolumeIdForFile(directory) ?: return null
    val rel = getRelativePathForFile(directory)?.trim('/') ?: return null
    val targetDocId = if (rel.isEmpty()) "$vol:" else "$vol:$rel"

    var bestMatch: Pair<Uri, Int>? = null
    val perms = try {
      resolver.persistedUriPermissions
    } catch (_: Exception) {
      emptyList()
    }

    for (perm in perms) {
      if (!perm.isReadPermission) continue
      val uri = perm.uri
      if (uri.authority != EXTERNAL_STORAGE_AUTHORITY) continue
      val grantedDocId = try {
        DocumentsContract.getTreeDocumentId(uri)
      } catch (_: Exception) {
        continue
      }
      val normalizedGranted = grantedDocId.trimEnd('/')
      val grantedVol = normalizedGranted.substringBefore(':', "")
      if (grantedVol != vol) continue

      val grantedRel = normalizedGranted.substringAfter(':', "").trim('/')
      val matches = grantedRel.isEmpty() ||
        rel.equals(grantedRel, ignoreCase = false) ||
        rel.startsWith("$grantedRel/", ignoreCase = false)
      if (matches) {
        val specificity = grantedRel.length
        if (bestMatch == null || specificity > bestMatch.second) {
          bestMatch = uri to specificity
        }
      }
    }

    return bestMatch?.first?.let { it to targetDocId }
  }

  /**
   * Lists direct persisted child folders granted specifically under [parentDir]
   * (useful on Android 13/14+ where individual `Android/data/<pkg>` folders are granted).
   */
  fun listGrantedChildFolders(parentDir: File): List<FileItem> {
    val vol = getVolumeIdForFile(parentDir) ?: return emptyList()
    val parentRel = getRelativePathForFile(parentDir)?.trim('/') ?: return emptyList()
    val prefix = if (parentRel.isEmpty()) "" else "$parentRel/"

    val result = mutableListOf<FileItem>()
    val seen = HashSet<String>()
    val perms = try {
      resolver.persistedUriPermissions
    } catch (_: Exception) {
      emptyList()
    }

    for (perm in perms) {
      if (!perm.isReadPermission) continue
      val uri = perm.uri
      if (uri.authority != EXTERNAL_STORAGE_AUTHORITY) continue
      val docId = try {
        DocumentsContract.getTreeDocumentId(uri)
      } catch (_: Exception) {
        continue
      }
      val gVol = docId.substringBefore(':', "")
      if (gVol != vol) continue
      val gRel = docId.substringAfter(':', "").trim('/')
      if (prefix.isNotEmpty() && !gRel.startsWith(prefix)) continue
      val remainder = if (prefix.isEmpty()) gRel else gRel.removePrefix(prefix)
      if (remainder.isEmpty()) continue
      val childName = remainder.substringBefore('/')
      if (childName.isBlank() || !seen.add(childName)) continue

      val childFile = File(parentDir, childName)
      val childDocId = if (parentRel.isEmpty()) "$vol:$childName" else "$vol:$parentRel/$childName"
      val childUri = DocumentsContract.buildDocumentUriUsingTree(uri, childDocId)
      result.add(
        FileItem(
          file = childFile,
          name = childName,
          path = childFile.absolutePath,
          isDirectory = true,
          sizeBytes = 0L,
          lastModified = 0L,
          extension = "",
          category = FileCategory.FOLDER,
          childCount = -1,
          contentUri = childUri,
          mimeType = DocumentsContract.Document.MIME_TYPE_DIR,
        )
      )
    }
    return result
  }

  /**
   * Lists child documents inside [directory] using a persisted SAF tree URI.
   * Returns null if no persisted permission covers [directory] or if querying fails.
   */
  fun listDirectoryViaSaf(directory: File, showHidden: Boolean): List<FileItem>? {
    val (treeUri, targetDocId) = findPersistedTreeFor(directory) ?: return null
    val childrenUri = try {
      DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, targetDocId)
    } catch (_: Exception) {
      return null
    }

    val projection = arrayOf(
      DocumentsContract.Document.COLUMN_DOCUMENT_ID,
      DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      DocumentsContract.Document.COLUMN_MIME_TYPE,
      DocumentsContract.Document.COLUMN_SIZE,
      DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )

    val items = mutableListOf<FileItem>()
    try {
      resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
        val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

        while (cursor.moveToNext()) {
          val childDocId = if (idCol >= 0) cursor.getString(idCol) else continue
          val name = if (nameCol >= 0) cursor.getString(nameCol) else continue
          if (name.isNullOrBlank()) continue
          if (!showHidden && name.startsWith(".")) continue

          val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
          val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
          val size = if (!isDir && sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
          val mod = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol) else 0L
          val childFile = File(directory, name)
          val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childDocId)
          val ext = if (isDir) "" else name.substringAfterLast('.', "").lowercase()
          val category = if (isDir) FileCategory.FOLDER else FileRepository.categorizeExtension(ext)

          items.add(
            FileItem(
              file = childFile,
              name = name,
              path = childFile.absolutePath,
              isDirectory = isDir,
              sizeBytes = size,
              lastModified = mod,
              extension = ext,
              category = category,
              childCount = -1,
              contentUri = childUri,
              mimeType = mime,
            )
          )
        }
      } ?: return null
    } catch (_: Exception) {
      return null
    }
    return items
  }

  /**
   * Resolves a document URI for a [File] if a persisted SAF tree covers it.
   */
  fun getDocumentUriForFile(file: File): Uri? {
    val (treeUri, docId) = findPersistedTreeFor(file) ?: return null
    return try {
      DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
    } catch (_: Exception) {
      null
    }
  }

  fun createFolder(parentDir: File, name: String): Result<Uri> = runCatching {
    val parentDocUri = getDocumentUriForFile(parentDir)
      ?: error("No SAF permission for ${parentDir.name}")
    DocumentsContract.createDocument(
      resolver,
      parentDocUri,
      DocumentsContract.Document.MIME_TYPE_DIR,
      name,
    ) ?: error("Unable to create folder in ${parentDir.name}")
  }

  fun createFile(parentDir: File, mimeType: String, name: String): Result<Uri> = runCatching {
    val parentDocUri = getDocumentUriForFile(parentDir)
      ?: error("No SAF permission for ${parentDir.name}")
    DocumentsContract.createDocument(resolver, parentDocUri, mimeType, name)
      ?: error("Unable to create file in ${parentDir.name}")
  }

  fun renameDocument(uri: Uri, newName: String): Result<Uri> = runCatching {
    DocumentsContract.renameDocument(resolver, uri, newName)
      ?: error("Unable to rename item")
  }

  fun deleteDocument(uri: Uri): Result<Boolean> = runCatching {
    DocumentsContract.deleteDocument(resolver, uri)
  }

  fun openInputStream(uri: Uri): InputStream? = try {
    resolver.openInputStream(uri)
  } catch (_: Exception) {
    null
  }

  fun openOutputStream(uri: Uri, mode: String = "w"): OutputStream? = try {
    resolver.openOutputStream(uri, mode)
  } catch (_: Exception) {
    null
  }

  /**
   * Persists read/write URI permission and returns the matching local [File] if it belongs to externalstorage.
   */
  fun takePersistablePermission(uri: Uri): File? {
    try {
      resolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
      )
    } catch (_: Exception) {
      try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      } catch (_: Exception) {
      }
    }
    if (uri.authority != EXTERNAL_STORAGE_AUTHORITY) return null
    return try {
      val docId = DocumentsContract.getTreeDocumentId(uri)
      docIdToFile(docId)
    } catch (_: Exception) {
      null
    }
  }

  fun getPersistedFolderEntries(): List<Pair<String, Uri>> {
    return try {
      resolver.persistedUriPermissions
        .filter { it.isReadPermission }
        .map { perm ->
          val uri = perm.uri
          val name = if (uri.authority == EXTERNAL_STORAGE_AUTHORITY) {
            runCatching {
              val docId = DocumentsContract.getTreeDocumentId(uri)
              docId.substringAfter(':', docId).ifBlank { docId.substringBefore(':') }
            }.getOrDefault(uri.lastPathSegment ?: "External Folder")
          } else {
            uri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "External Folder" } ?: "External Folder"
          }
          name to uri
        }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun normalizePath(path: String): String =
    path.replace('\\', '/').trimEnd('/').ifEmpty { "/" }

  companion object {
    const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
  }
}
