package com.tamadon.gallereels

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

class MediaRepository(private val resolver: ContentResolver) {

    fun loadAll(): List<MediaEntry> {
        val out = ArrayList<MediaEntry>()
        queryVideos(out)
        queryImages(out)
        return out
    }

    private fun videoCollection(): Uri =
        if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

    private fun imageCollection(): Uri =
        if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

    /**
     * فایل‌های نیمه‌آپلود (pending) و داخل سطل بازیافت (trashed) نباید وارد فید شوند.
     */
    private fun visibleSelection(): String? {
        val parts = ArrayList<String>(2)
        if (Build.VERSION.SDK_INT >= 29) {
            parts.add(MediaStore.MediaColumns.IS_PENDING + "=0")
        }
        if (Build.VERSION.SDK_INT >= 30) {
            parts.add(MediaStore.MediaColumns.IS_TRASHED + "=0")
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" AND ")
    }

    private fun queryVideos(out: MutableList<MediaEntry>) {
        val collection = videoCollection()
        val pathColumn = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            MediaStore.MediaColumns.DATA
        }
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT,
            MediaStore.MediaColumns.MIME_TYPE,
            pathColumn,
        )
        runCatching {
            resolver.query(
                collection,
                projection,
                visibleSelection(),
                null,
                MediaStore.Video.Media.DATE_ADDED + " DESC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val widthCol = c.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                val heightCol = c.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                val mimeCol = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val pathCol = c.getColumnIndex(pathColumn)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    out.add(
                        MediaEntry(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            kind = MediaKind.VIDEO,
                            name = c.getString(nameCol) ?: "",
                            folderId = c.getLong(bucketCol),
                            folderName = c.getString(bucketNameCol) ?: "نامشخص",
                            dateAdded = c.getLong(dateCol),
                            durationMs = c.getLong(durCol),
                            size = c.getLong(sizeCol),
                            width = if (widthCol >= 0) c.getInt(widthCol) else 0,
                            height = if (heightCol >= 0) c.getInt(heightCol) else 0,
                            mimeType = if (mimeCol >= 0) c.getString(mimeCol) else null,
                            path = if (pathCol >= 0) c.getString(pathCol) else null,
                        )
                    )
                }
            }
        }
    }

    private fun queryImages(out: MutableList<MediaEntry>) {
        val collection = imageCollection()
        val pathColumn = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            MediaStore.MediaColumns.DATA
        }
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT,
            MediaStore.MediaColumns.MIME_TYPE,
            pathColumn,
        )
        runCatching {
            resolver.query(
                collection,
                projection,
                visibleSelection(),
                null,
                MediaStore.Images.Media.DATE_ADDED + " DESC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val bucketCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
                val bucketNameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val widthCol = c.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                val heightCol = c.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                val mimeCol = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val pathCol = c.getColumnIndex(pathColumn)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    out.add(
                        MediaEntry(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            kind = MediaKind.IMAGE,
                            name = c.getString(nameCol) ?: "",
                            folderId = c.getLong(bucketCol),
                            folderName = c.getString(bucketNameCol) ?: "نامشخص",
                            dateAdded = c.getLong(dateCol),
                            durationMs = 0L,
                            size = c.getLong(sizeCol),
                            width = if (widthCol >= 0) c.getInt(widthCol) else 0,
                            height = if (heightCol >= 0) c.getInt(heightCol) else 0,
                            mimeType = if (mimeCol >= 0) c.getString(mimeCol) else null,
                            path = if (pathCol >= 0) c.getString(pathCol) else null,
                        )
                    )
                }
            }
        }
    }
}
