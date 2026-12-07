package com.tamadon.gallereels

import android.net.Uri

enum class MediaKind { VIDEO, IMAGE }

enum class ContentType { VIDEO_ONLY, VIDEO_AND_IMAGE, IMAGE_ONLY }

enum class SortMode { RANDOM, NEWEST, OLDEST, NAME, SIZE }

enum class VideoEnd { LOOP, NEXT }

data class MediaEntry(
    val id: Long,
    val uri: Uri,
    val kind: MediaKind,
    val name: String,
    val folderId: Long,
    val folderName: String,
    val dateAdded: Long,
    val durationMs: Long,
    val size: Long,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String? = null,
    val path: String? = null,
) {
    val key: String
        get() = (if (kind == MediaKind.VIDEO) "v:" else "i:") + id
}

data class FolderInfo(
    val id: Long,
    val name: String,
    val videos: Int,
    val images: Int,
)

data class AppSettings(
    val contentType: ContentType = ContentType.VIDEO_ONLY,
    val sort: SortMode = SortMode.RANDOM,
    val folders: Set<Long> = emptySet(),
    val excludeFolders: Boolean = false,
    val videoEnd: VideoEnd = VideoEnd.LOOP,
    val startMuted: Boolean = false,
    val speed: Float = 1f,
    val fillScreen: Boolean = false,
    val autoAdvanceImages: Boolean = true,
    val imageSeconds: Int = 5,
    val minVideoSec: Int = 0,
    val onlyFavorites: Boolean = false,
    val resumeLast: Boolean = false,
    val reshuffleOnLaunch: Boolean = true,
    val showInfo: Boolean = true,
    val keepScreenOn: Boolean = true,
    val seed: Long = 1L,
)
