package com.lucianross.emojiwallpaper.data

import android.content.Context
import android.content.SharedPreferences
import com.lucianross.emojiwallpaper.model.WallpaperConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Persists WallpaperConfig (v2) in SharedPreferences and broadcasts live updates
 * so EmojiWallpaperService syncs scale, viewportOffset, styles, speed & direction immediately.
 */
class WallpaperConfigStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _configFlow = MutableStateFlow(loadConfig())
    val configFlow: StateFlow<WallpaperConfig> = _configFlow.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_CONFIG_JSON) {
            _configFlow.value = loadConfig()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun loadConfig(): WallpaperConfig {
        val raw = prefs.getString(KEY_CONFIG_JSON, null) ?: return WallpaperConfig()
        return try {
            json.decodeFromString<WallpaperConfig>(raw)
        } catch (_: Exception) {
            // Safe fallback if upgrading from v1 schema
            WallpaperConfig()
        }
    }

    fun saveConfig(config: WallpaperConfig) {
        val encoded = json.encodeToString(config)
        prefs.edit().putString(KEY_CONFIG_JSON, encoded).apply()
        _configFlow.value = config
    }

    fun release() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "emoji_wallpaper_prefs"
        private const val KEY_CONFIG_JSON = "wallpaper_config_v2_json"
    }
}
