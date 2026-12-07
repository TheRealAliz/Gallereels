package com.tamadon.gallereels

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("local_reels", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _favorites = MutableStateFlow(
        prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()
    )
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    var lastKey: String?
        get() = prefs.getString("last_key", null)
        set(value) {
            prefs.edit().putString("last_key", value).apply()
        }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        write(next)
    }

    fun toggleFavorite(key: String) {
        val cur = _favorites.value
        setFavorites(if (key in cur) cur - key else cur + key)
    }

    fun addFavorite(key: String) {
        val cur = _favorites.value
        if (key !in cur) setFavorites(cur + key)
    }

    private fun setFavorites(value: Set<String>) {
        _favorites.value = value
        prefs.edit().putStringSet("favorites", HashSet(value)).apply()
    }

    private inline fun <reified E : Enum<E>> readEnum(key: String, def: E): E {
        val s = prefs.getString(key, null) ?: return def
        return runCatching { enumValueOf<E>(s) }.getOrDefault(def)
    }

    private fun read(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            contentType = readEnum("contentType", d.contentType),
            sort = readEnum("sort", d.sort),
            folders = (prefs.getStringSet("folders", emptySet()) ?: emptySet())
                .mapNotNull { it.toLongOrNull() }
                .toSet(),
            excludeFolders = prefs.getBoolean("excludeFolders", d.excludeFolders),
            videoEnd = readEnum("videoEnd", d.videoEnd),
            startMuted = prefs.getBoolean("startMuted", d.startMuted),
            speed = prefs.getFloat("speed", d.speed).coerceIn(0.25f, 4f),
            fillScreen = prefs.getBoolean("fillScreen", d.fillScreen),
            autoAdvanceImages = prefs.getBoolean("autoAdvanceImages", d.autoAdvanceImages),
            imageSeconds = prefs.getInt("imageSeconds", d.imageSeconds).coerceIn(1, 60),
            minVideoSec = prefs.getInt("minVideoSec", d.minVideoSec).coerceIn(0, 600),
            onlyFavorites = prefs.getBoolean("onlyFavorites", d.onlyFavorites),
            resumeLast = prefs.getBoolean("resumeLast", d.resumeLast),
            reshuffleOnLaunch = prefs.getBoolean("reshuffleOnLaunch", d.reshuffleOnLaunch),
            showInfo = prefs.getBoolean("showInfo", d.showInfo),
            keepScreenOn = prefs.getBoolean("keepScreenOn", d.keepScreenOn),
            seed = prefs.getLong("seed", d.seed),
        )
    }

    private fun write(s: AppSettings) {
        prefs.edit()
            .putString("contentType", s.contentType.name)
            .putString("sort", s.sort.name)
            .putStringSet("folders", HashSet(s.folders.map { it.toString() }))
            .putBoolean("excludeFolders", s.excludeFolders)
            .putString("videoEnd", s.videoEnd.name)
            .putBoolean("startMuted", s.startMuted)
            .putFloat("speed", s.speed)
            .putBoolean("fillScreen", s.fillScreen)
            .putBoolean("autoAdvanceImages", s.autoAdvanceImages)
            .putInt("imageSeconds", s.imageSeconds)
            .putInt("minVideoSec", s.minVideoSec)
            .putBoolean("onlyFavorites", s.onlyFavorites)
            .putBoolean("resumeLast", s.resumeLast)
            .putBoolean("reshuffleOnLaunch", s.reshuffleOnLaunch)
            .putBoolean("showInfo", s.showInfo)
            .putBoolean("keepScreenOn", s.keepScreenOn)
            .putLong("seed", s.seed)
            .apply()
    }
}
