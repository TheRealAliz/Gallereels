package com.tamadon.gallereels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val store = SettingsStore(app)
    private val repo = MediaRepository(app.contentResolver)

    var allMedia by mutableStateOf<List<MediaEntry>>(emptyList())
        private set
    var folders by mutableStateOf<List<FolderInfo>>(emptyList())
        private set
    var feed by mutableStateOf<List<MediaEntry>>(emptyList())
        private set
    var feedVersion by mutableIntStateOf(0)
        private set
    var startIndex by mutableIntStateOf(0)
        private set
    var loading by mutableStateOf(false)
        private set
    var loaded by mutableStateOf(false)
        private set

    var muted by mutableStateOf(store.settings.value.startMuted)

    private var currentKey: String? = null
    private var lastSignature: List<Any?>? = null
    private var forceStart = false

    init {
        val s = store.settings.value
        if (s.reshuffleOnLaunch) {
            store.update { it.copy(seed = Random.nextLong()) }
        }
        if (s.resumeLast) {
            currentKey = store.lastKey
        }
    }

    fun scan() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { repo.loadAll() }
            allMedia = list
            folders = list
                .groupBy { it.folderId }
                .map { (id, items) ->
                    FolderInfo(
                        id = id,
                        name = items.first().folderName,
                        videos = items.count { it.kind == MediaKind.VIDEO },
                        images = items.count { it.kind == MediaKind.IMAGE },
                    )
                }
                .sortedBy { it.name.lowercase() }
            loading = false
            loaded = true
            rebuildFeed(keepCurrent = true)
        }
    }

    fun filter(s: AppSettings, favs: Set<String>): List<MediaEntry> =
        allMedia.filter { e ->
            val typeOk = when (s.contentType) {
                ContentType.VIDEO_ONLY -> e.kind == MediaKind.VIDEO
                ContentType.IMAGE_ONLY -> e.kind == MediaKind.IMAGE
                ContentType.VIDEO_AND_IMAGE -> true
            }
            val folderOk = s.folders.isEmpty() || ((e.folderId in s.folders) != s.excludeFolders)
            val durOk = e.kind == MediaKind.IMAGE || e.durationMs >= s.minVideoSec * 1000L
            val favOk = !s.onlyFavorites || e.key in favs
            typeOk && folderOk && durOk && favOk
        }

    private fun sorted(list: List<MediaEntry>, s: AppSettings): List<MediaEntry> =
        when (s.sort) {
            SortMode.RANDOM -> list.shuffled(Random(s.seed))
            SortMode.NEWEST -> list.sortedByDescending { it.dateAdded }
            SortMode.OLDEST -> list.sortedBy { it.dateAdded }
            SortMode.NAME -> list.sortedBy { it.name.lowercase() }
            SortMode.SIZE -> list.sortedByDescending { it.size }
        }

    private fun signature(s: AppSettings): List<Any?> =
        listOf(s.contentType, s.sort, s.seed, s.folders, s.excludeFolders, s.minVideoSec, s.onlyFavorites)

    private fun rebuildFeed(keepCurrent: Boolean) {
        val s = store.settings.value
        val list = sorted(filter(s, store.favorites.value), s)
        feed = list
        startIndex = if (keepCurrent && !forceStart) {
            list.indexOfFirst { it.key == currentKey }.coerceAtLeast(0)
        } else {
            0
        }
        forceStart = false
        lastSignature = signature(s)
        feedVersion++
    }

    fun onSettingsClosed() {
        if (loaded && signature(store.settings.value) != lastSignature) {
            rebuildFeed(keepCurrent = true)
        }
    }

    fun reshuffle() {
        forceStart = true
        store.update { it.copy(seed = Random.nextLong()) }
    }

    fun onPageSettled(index: Int) {
        val e = feed.getOrNull(index) ?: return
        currentKey = e.key
        if (store.settings.value.resumeLast) store.lastKey = e.key
    }

    fun like(e: MediaEntry) = store.addFavorite(e.key)

    fun toggleFavorite(e: MediaEntry) = store.toggleFavorite(e.key)
}
