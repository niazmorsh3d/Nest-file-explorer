package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

class SafHelper(private val context: Context) {

  private val resolver get() = context.contentResolver

  private data class TreeMatch(
    val treeUri: Uri,
    val treeDocId: String,
    val targetDocId: String,
    val isExactRootMatch: Boolean,
  )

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
   * Uses StorageManager UUIDs when available so casing matches the system DocumentsProvider.
   */
  fun getVolumeIdForFile(file: File): String? {
    val abs = normalizePath(file.absolutePath)
    val primaryRoot = Environment.getExternalStorageDirectory()?.let { normalizePath(it.absolutePath) }
    if (primaryRoot != null && (abs == primaryRoot || abs.startsWith("$primaryRoot/"))) {
      return "primary"
    }
    val rawVol = extractRawVolumeId(abs) ?: return null
    if (rawVol == "primary") return "primary"

    val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
    if (sm != null) {
      for (volume in sm.storageVolumes) {
        val uuid = volume.uuid ?: continue
        if (uuid.equals(rawVol, ignoreCase = true)) {
          return uuid
        }
      }
    }
    return rawVol
  }

  private fun extractRawVolumeId(abs: String): String? {
    val prefixes = listOf("/storage/", "/mnt/media_rw/")
    for (prefix in prefixes) {
      if (abs.startsWith(prefix)) {
        val rest = abs.removePrefix(prefix)
        val vol = rest.substringBefore('/')
        if (vol.isBlank() || vol == "self") return null
        if (vol == "emulated") {
          val afterEmulated = rest.removePrefix("emulated/")
          val userDir = afterEmulated.substringBefore('/')
          return if (userDir.isNotBlank()) "primary" else null
        }
        return vol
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
    val prefixes = listOf("/storage/", "/mnt/media_rw/")
    for (prefix in prefixes) {
      if (abs.startsWith(prefix)) {
        val rest = abs.removePrefix(prefix)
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
    }
    return null
  }

  /**
   * Reconstructs the volume root directory for a volume ID ("primary" or SD UUID).
   */
  fun getVolumeRootForId(volumeId: String): File? {
    if (volumeId.equals("primary", ignoreCase = true)) {
      return Environment.getExternalStorageDirectory()
    }
    val direct = File("/storage/$volumeId")
    if (direct.exists()) return direct

    val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && sm != null) {
      for (volume in sm.storageVolumes) {
        val uuid = volume.uuid ?: continue
        if (uuid.equals(volumeId, ignoreCase = true)) {
          val dir = volume.directory
          if (dir != null && dir.exists()) return dir
        }
      }
    }
    // Case-insensitive lookup under /storage/
    val storageDir = File("/storage")
    val match = storageDir.listFiles()?.firstOrNull { it.name.equals(volumeId, ignoreCase = true) }
    if (match != null && match.exists()) return match
    return null
  }

  /**
   * Reconstructs a [File] corresponding to an externalstorage document ID like `"primary:Android/data/pkg"`.
   */
  fun docIdToFile(docId: String): File? {
    val decoded = Uri.decode(docId)
    val colonIdx = decoded.indexOf(':')
    if (colonIdx <= 0) return null
    val vol = decoded.substring(0, colonIdx)
    val rel = decoded.substring(colonIdx + 1).trim('/')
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

  private fun allGrantedTreeUris(): List<Uri> {
    val uris = LinkedHashSet<Uri>()
    try {
      for (perm in resolver.persistedUriPermissions) {
        if (perm.isReadPermission && perm.uri.authority == EXTERNAL_STORAGE_AUTHORITY) {
          uris.add(perm.uri)
        }
      }
    } catch (_: Exception) {
    }
    for (uri in sessionGrantedTrees.values) {
      if (uri.authority == EXTERNAL_STORAGE_AUTHORITY) {
        uris.add(uri)
      }
    }
    return uris.toList()
  }

  private fun resolveTreeMatch(directory: File): TreeMatch? {
    val vol = getVolumeIdForFile(directory) ?: return null
    val rel = getRelativePathForFile(directory)?.trim('/') ?: return null

    var bestMatch: Pair<TreeMatch, Int>? = null

    for (uri in allGrantedTreeUris()) {
      val rawTreeDocId = try {
        DocumentsContract.getTreeDocumentId(uri)
      } catch (_: Exception) {
        continue
      }
      val normalizedGranted = Uri.decode(rawTreeDocId).trimEnd('/')
      val colonIdx = normalizedGranted.indexOf(':')
      if (colonIdx <= 0) continue

      val grantedVol = normalizedGranted.substring(0, colonIdx)
      if (!grantedVol.equals(vol, ignoreCase = true)) continue

      val grantedRel = normalizedGranted.substring(colonIdx + 1).trim('/')
      val isExact = rel.equals(grantedRel, ignoreCase = true)
      val isDescendant = grantedRel.isEmpty() ||
        isExact ||
        rel.startsWith("$grantedRel/", ignoreCase = true)

      if (!isDescendant) continue

      // Preserve the exact volume ID and granted prefix casing expected by the DocumentsProvider.
      val targetRel = when {
        grantedRel.isEmpty() -> rel
        isExact -> grantedRel
        else -> {
          val suffix = rel.substring(grantedRel.length).trimStart('/')
          if (suffix.isEmpty()) grantedRel else "$grantedRel/$suffix"
        }
      }
      val targetDocId = if (targetRel.isEmpty()) "$grantedVol:" else "$grantedVol:$targetRel"
      val specificity = grantedRel.length
      if (bestMatch == null || specificity > bestMatch.second) {
        bestMatch = TreeMatch(
          treeUri = uri,
          treeDocId = rawTreeDocId,
          targetDocId = targetDocId,
          isExactRootMatch = isExact,
        ) to specificity
      }
    }

    return bestMatch?.first
  }

  /**
   * Returns a matching `(treeUri, targetDocId)` pair if a persisted or session SAF tree permission covers [directory].
   */
  fun findPersistedTreeFor(directory: File): Pair<Uri, String>? {
    val match = resolveTreeMatch(directory) ?: return null
    return match.treeUri to match.targetDocId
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

    for (uri in allGrantedTreeUris()) {
      val docId = try {
        Uri.decode(DocumentsContract.getTreeDocumentId(uri))
      } catch (_: Exception) {
        continue
      }
      val colonIdx = docId.indexOf(':')
      if (colonIdx <= 0) continue
      val gVol = docId.substring(0, colonIdx)
      if (!gVol.equals(vol, ignoreCase = true)) continue
      val gRel = docId.substring(colonIdx + 1).trim('/')
      if (prefix.isNotEmpty() && !gRel.startsWith(prefix, ignoreCase = true)) continue
      val remainder = if (prefix.isEmpty()) gRel else gRel.substring(prefix.length)
      if (remainder.isEmpty()) continue
      val childName = remainder.substringBefore('/')
      if (childName.isBlank() || !seen.add(childName.lowercase())) continue

      val childFile = File(parentDir, childName)
      val childDocId = if (parentRel.isEmpty()) "$gVol:$childName" else "$gVol:$parentRel/$childName"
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
   * Lists child documents inside [directory] using a persisted or session SAF tree URI.
   * Returns null if no permission covers [directory] or if querying fails.
   */
  fun listDirectoryViaSaf(directory: File, showHidden: Boolean): List<FileItem>? {
    val match = resolveTreeMatch(directory) ?: return null
    val docIdCandidates = buildList {
      add(match.targetDocId)
      if (match.isExactRootMatch && match.treeDocId != match.targetDocId) {
        add(match.treeDocId)
      }
    }

    val projection = arrayOf(
      DocumentsContract.Document.COLUMN_DOCUMENT_ID,
      DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      DocumentsContract.Document.COLUMN_MIME_TYPE,
      DocumentsContract.Document.COLUMN_SIZE,
      DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )

    for (docId in docIdCandidates) {
      val childrenUri = try {
        DocumentsContract.buildChildDocumentsUriUsingTree(match.treeUri, docId)
      } catch (_: Exception) {
        continue
      }

      val items = mutableListOf<FileItem>()
      val succeeded = try {
        val cursor = resolver.query(childrenUri, projection, null, null, null)
        if (cursor == null) {
          false
        } else {
          cursor.use { c ->
            val idCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val modCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

            while (c.moveToNext()) {
              val childDocId = if (idCol >= 0) c.getString(idCol) else continue
              val name = if (nameCol >= 0) c.getString(nameCol) else continue
              if (name.isNullOrBlank()) continue
              if (!showHidden && name.startsWith(".")) continue

              val mime = if (mimeCol >= 0) c.getString(mimeCol) else null
              val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
              val size = if (!isDir && sizeCol >= 0 && !c.isNull(sizeCol)) c.getLong(sizeCol) else 0L
              val mod = if (modCol >= 0 && !c.isNull(modCol)) c.getLong(modCol) else 0L
              val childFile = File(directory, name)
              val childUri = DocumentsContract.buildDocumentUriUsingTree(match.treeUri, childDocId)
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
          }
          true
        }
      } catch (_: Exception) {
        false
      }

      if (succeeded) return items
    }

    return null
  }

  /**
   * Resolves a document URI for a [File] if a persisted or session SAF tree covers it.
   */
  fun getDocumentUriForFile(file: File): Uri? {
    val match = resolveTreeMatch(file) ?: return null
    val docId = if (match.isExactRootMatch) match.treeDocId else match.targetDocId
    return try {
      DocumentsContract.buildDocumentUriUsingTree(match.treeUri, docId)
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
   * Persists read/write URI permission (plus caches in session as fallback) and returns the matching local [File].
   */
  fun takePersistablePermission(uri: Uri): File? {
    if (uri.authority == EXTERNAL_STORAGE_AUTHORITY) {
      runCatching {
        val docId = Uri.decode(DocumentsContract.getTreeDocumentId(uri)).lowercase()
        sessionGrantedTrees[docId] = uri
      }
    }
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
      val all = LinkedHashMap<String, Uri>()
      for (perm in resolver.persistedUriPermissions) {
        if (perm.isReadPermission) {
          all[perm.uri.toString()] = perm.uri
        }
      }
      for (uri in sessionGrantedTrees.values) {
        all.putIfAbsent(uri.toString(), uri)
      }
      all.values.map { uri ->
        val name = if (uri.authority == EXTERNAL_STORAGE_AUTHORITY) {
          runCatching {
            val docId = Uri.decode(DocumentsContract.getTreeDocumentId(uri))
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
    private val sessionGrantedTrees = ConcurrentHashMap<String, Uri>()
  }
}
