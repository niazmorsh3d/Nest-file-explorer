package com.example.data

import android.content.Context
import android.graphics.drawable.Drawable
import android.net.Uri
import java.io.File

data class OpenWithCandidate(
  val packageName: String,
  val activityName: String,
  val label: String,
  val mimeType: String,
  val icon: Drawable?,
  val isDefault: Boolean = false,
) {
  val componentKey: String get() = "$packageName/$activityName"
}

data class OpenWithRequest(
  val file: File,
  val contentUri: Uri?,
  val mimeType: String,
  val defaultKey: String,
  val savedDefault: Pair<String, String>?,
  val candidates: List<OpenWithCandidate>,
)

class OpenWithPreferences(context: Context) {

  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun keyFor(file: File, mimeType: String?): String {
    val ext = file.extension.trim().lowercase()
    return if (ext.isNotEmpty()) {
      "ext:$ext"
    } else {
      val cleanMime = mimeType?.trim()?.lowercase().takeUnless { it.isNullOrEmpty() } ?: "*/*"
      "mime:$cleanMime"
    }
  }

  fun displayLabelForKey(key: String): String {
    return when {
      key.startsWith("ext:") -> ".${key.removePrefix("ext:").uppercase()} files"
      key.startsWith("mime:") -> key.removePrefix("mime:")
      else -> "this file type"
    }
  }

  fun getDefault(key: String): Pair<String, String>? {
    val raw = prefs.getString(key, null) ?: return null
    val slash = raw.indexOf('/')
    if (slash <= 0 || slash >= raw.lastIndex) return null
    return raw.substring(0, slash) to raw.substring(slash + 1)
  }

  fun setDefault(key: String, packageName: String, activityName: String) {
    prefs.edit().putString(key, "$packageName/$activityName").apply()
  }

  fun clearDefault(key: String) {
    prefs.edit().remove(key).apply()
  }

  companion object {
    private const val PREFS_NAME = "nest_open_with_defaults"
  }
}
