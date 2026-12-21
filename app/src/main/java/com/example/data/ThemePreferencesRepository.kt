package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_files_prefs")

enum class AppThemeMode(val title: String, val subtitle: String) {
  SYSTEM("System", "Auto Light / Dark"),
  GRAY("Gray", "Neutral gray"),
  LIGHT("Light", "Bright daylight");

  companion object {
    fun fromKey(key: String?): AppThemeMode =
      entries.firstOrNull { it.name == key } ?: SYSTEM
  }
}

enum class StartupDirectory(val title: String, val subtitle: String) {
  HOME("Home", "Dashboard"),
  INTERNAL("Internal", "Main storage"),
  EXTERNAL("External", "SD Card");

  companion object {
    fun fromKey(key: String?): StartupDirectory =
      entries.firstOrNull { it.name == key } ?: HOME
  }
}

@Immutable
data class UserPreferences(
  val isGridView: Boolean = false,
  val gridColumns: Int = 4,
  val showHiddenFiles: Boolean = false,
  val sortOption: SortOption = SortOption.NAME_ASC,
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  val customThemeColorArgb: Long? = null,
  val customFolderColorArgb: Long? = null,
  val customBackgroundColorArgb: Long? = null,
  val useBuiltInImageViewer: Boolean = true,
  val useBuiltInAudioPlayer: Boolean = true,
  val recycleBinEnabled: Boolean = true,
  val startupDirectory: StartupDirectory = StartupDirectory.HOME,
)

class ThemePreferencesRepository(private val context: Context) {

  private val fastCache = context.getSharedPreferences("nest_theme_fast_cache", Context.MODE_PRIVATE)

  private object Keys {
    val GRID_VIEW = booleanPreferencesKey("grid_view")
    val GRID_COLUMNS = intPreferencesKey("grid_columns")
    val SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
    val SORT_OPTION = stringPreferencesKey("sort_option")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val CUSTOM_THEME_COLOR = androidx.datastore.preferences.core.longPreferencesKey("custom_theme_color")
    val CUSTOM_FOLDER_COLOR = androidx.datastore.preferences.core.longPreferencesKey("custom_folder_color")
    val CUSTOM_BACKGROUND_COLOR = androidx.datastore.preferences.core.longPreferencesKey("custom_background_color")
    val BUILTIN_IMAGE_VIEWER = booleanPreferencesKey("builtin_image_viewer")
    val BUILTIN_AUDIO_PLAYER = booleanPreferencesKey("builtin_audio_player")
    val RECYCLE_BIN_ENABLED = booleanPreferencesKey("recycle_bin_enabled")
    val STARTUP_DIRECTORY = stringPreferencesKey("startup_directory")
    const val FAST_SEEDED = "cache_seeded"
  }

  private fun Preferences.toUserPreferences(): UserPreferences =
    UserPreferences(
      isGridView = this[Keys.GRID_VIEW] ?: false,
      gridColumns = (this[Keys.GRID_COLUMNS] ?: 4).coerceIn(2, 6),
      showHiddenFiles = this[Keys.SHOW_HIDDEN] ?: false,
      sortOption = SortOption.fromKey(this[Keys.SORT_OPTION]),
      themeMode = AppThemeMode.fromKey(this[Keys.THEME_MODE]),
      customThemeColorArgb = this[Keys.CUSTOM_THEME_COLOR],
      customFolderColorArgb = this[Keys.CUSTOM_FOLDER_COLOR],
      customBackgroundColorArgb = this[Keys.CUSTOM_BACKGROUND_COLOR],
      useBuiltInImageViewer = this[Keys.BUILTIN_IMAGE_VIEWER] ?: true,
      useBuiltInAudioPlayer = this[Keys.BUILTIN_AUDIO_PLAYER] ?: true,
      recycleBinEnabled = this[Keys.RECYCLE_BIN_ENABLED] ?: true,
      startupDirectory = StartupDirectory.fromKey(this[Keys.STARTUP_DIRECTORY]),
    )

  private fun writeFastCache(prefs: UserPreferences) {
    fastCache.edit().apply {
      putBoolean(Keys.FAST_SEEDED, true)
      putBoolean("grid_view", prefs.isGridView)
      putInt("grid_columns", prefs.gridColumns)
      putBoolean("show_hidden", prefs.showHiddenFiles)
      putString("sort_option", prefs.sortOption.name)
      putString("theme_mode", prefs.themeMode.name)
      if (prefs.customThemeColorArgb != null) putLong("custom_theme_color", prefs.customThemeColorArgb)
      else remove("custom_theme_color")
      if (prefs.customFolderColorArgb != null) putLong("custom_folder_color", prefs.customFolderColorArgb)
      else remove("custom_folder_color")
      if (prefs.customBackgroundColorArgb != null) putLong("custom_background_color", prefs.customBackgroundColorArgb)
      else remove("custom_background_color")
      putBoolean("builtin_image_viewer", prefs.useBuiltInImageViewer)
      putBoolean("builtin_audio_player", prefs.useBuiltInAudioPlayer)
      putBoolean("recycle_bin_enabled", prefs.recycleBinEnabled)
      putString("startup_directory", prefs.startupDirectory.name)
    }.apply()
  }

  fun readInitialPreferences(): UserPreferences {
    if (fastCache.getBoolean(Keys.FAST_SEEDED, false)) {
      return UserPreferences(
        isGridView = fastCache.getBoolean("grid_view", false),
        gridColumns = fastCache.getInt("grid_columns", 4).coerceIn(2, 6),
        showHiddenFiles = fastCache.getBoolean("show_hidden", false),
        sortOption = SortOption.fromKey(fastCache.getString("sort_option", null)),
        themeMode = AppThemeMode.fromKey(fastCache.getString("theme_mode", null)),
        customThemeColorArgb = if (fastCache.contains("custom_theme_color")) fastCache.getLong("custom_theme_color", 0L) else null,
        customFolderColorArgb = if (fastCache.contains("custom_folder_color")) fastCache.getLong("custom_folder_color", 0L) else null,
        customBackgroundColorArgb = if (fastCache.contains("custom_background_color")) fastCache.getLong("custom_background_color", 0L) else null,
        useBuiltInImageViewer = fastCache.getBoolean("builtin_image_viewer", true),
        useBuiltInAudioPlayer = fastCache.getBoolean("builtin_audio_player", true),
        recycleBinEnabled = fastCache.getBoolean("recycle_bin_enabled", true),
        startupDirectory = StartupDirectory.fromKey(fastCache.getString("startup_directory", null)),
      )
    }
    return runCatching {
      val loaded = runBlocking(Dispatchers.IO) { context.dataStore.data.first() }.toUserPreferences()
      writeFastCache(loaded)
      loaded
    }.getOrDefault(UserPreferences())
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.dataStore.data
      .map { it.toUserPreferences() }
      .onEach { writeFastCache(it) }

  suspend fun setGridView(enabled: Boolean) {
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putBoolean("grid_view", enabled).apply()
    context.dataStore.edit { it[Keys.GRID_VIEW] = enabled }
  }

  suspend fun setGridColumns(columns: Int) {
    val clamped = columns.coerceIn(2, 6)
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putInt("grid_columns", clamped).apply()
    context.dataStore.edit { it[Keys.GRID_COLUMNS] = clamped }
  }

  suspend fun setShowHiddenFiles(show: Boolean) {
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putBoolean("show_hidden", show).apply()
    context.dataStore.edit { it[Keys.SHOW_HIDDEN] = show }
  }

  suspend fun setSortOption(sort: SortOption) {
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putString("sort_option", sort.name).apply()
    context.dataStore.edit { it[Keys.SORT_OPTION] = sort.name }
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putString("theme_mode", mode.name).apply()
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setCustomThemeColor(argb: Long?) {
    val normalized = argb?.let { it or 0xFF000000L }
    fastCache.edit().apply {
      putBoolean(Keys.FAST_SEEDED, true)
      if (normalized == null) remove("custom_theme_color") else putLong("custom_theme_color", normalized)
    }.apply()
    context.dataStore.edit { prefs ->
      if (normalized == null) prefs.remove(Keys.CUSTOM_THEME_COLOR)
      else prefs[Keys.CUSTOM_THEME_COLOR] = normalized
    }
  }

  suspend fun setCustomFolderColor(argb: Long?) {
    val normalized = argb?.let { it or 0xFF000000L }
    fastCache.edit().apply {
      putBoolean(Keys.FAST_SEEDED, true)
      if (normalized == null) remove("custom_folder_color") else putLong("custom_folder_color", normalized)
    }.apply()
    context.dataStore.edit { prefs ->
      if (normalized == null) prefs.remove(Keys.CUSTOM_FOLDER_COLOR)
      else prefs[Keys.CUSTOM_FOLDER_COLOR] = normalized
    }
  }

  suspend fun setCustomBackgroundColor(argb: Long?) {
    val normalized = argb?.let { it or 0xFF000000L }
    fastCache.edit().apply {
      putBoolean(Keys.FAST_SEEDED, true)
      if (normalized == null) remove("custom_background_color") else putLong("custom_background_color", normalized)
    }.apply()
    context.dataStore.edit { prefs ->
      if (normalized == null) prefs.remove(Keys.CUSTOM_BACKGROUND_COLOR)
      else prefs[Keys.CUSTOM_BACKGROUND_COLOR] = normalized
    }
  }

  suspend fun setUseBuiltInImageViewer(enabled: Boolean) {
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putBoolean("builtin_image_viewer", enabled).apply()
    context.dataStore.edit { it[Keys.BUILTIN_IMAGE_VIEWER] = enabled }
  }

  suspend fun setUseBuiltInAudioPlayer(enabled: Boolean) {
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putBoolean("builtin_audio_player", enabled).apply()
    context.dataStore.edit { it[Keys.BUILTIN_AUDIO_PLAYER] = enabled }
  }

  suspend fun setRecycleBinEnabled(enabled: Boolean) {
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putBoolean("recycle_bin_enabled", enabled).apply()
    context.dataStore.edit { it[Keys.RECYCLE_BIN_ENABLED] = enabled }
  }

  suspend fun setStartupDirectory(directory: StartupDirectory) {
    fastCache.edit().putBoolean(Keys.FAST_SEEDED, true).putString("startup_directory", directory.name).apply()
    context.dataStore.edit { it[Keys.STARTUP_DIRECTORY] = directory.name }
  }
}
