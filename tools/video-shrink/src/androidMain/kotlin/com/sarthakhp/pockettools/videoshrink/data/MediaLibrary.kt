package com.sarthakhp.pockettools.videoshrink.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import com.sarthakhp.pockettools.videoshrink.domain.Video

data class Row(val video: Video, val trashed: Boolean)

/** Read-only view of the videos on the phone. This class never changes anything. */
class MediaLibrary(private val context: Context) {
    private val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    private val columns = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DATA,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.SIZE,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.WIDTH,
        MediaStore.Video.Media.HEIGHT,
        MediaStore.Video.Media.DATE_TAKEN,
        MediaStore.Video.Media.DATE_MODIFIED,
        MediaStore.Video.Media.CAPTURE_FRAMERATE,
        MediaStore.Video.Media.IS_FAVORITE,
        MediaStore.Video.Media.IS_TRASHED,
    )

    fun uri(mediaId: Long): Uri = ContentUris.withAppendedId(collection, mediaId)

    fun videos(): List<Video> = query(null, null, includeTrashed = false).map { it.video }

    fun byId(mediaId: Long): Row? =
        query("${MediaStore.Video.Media._ID}=?", arrayOf("$mediaId"), includeTrashed = true).firstOrNull()

    fun byPath(path: String): Row? =
        query("${MediaStore.Video.Media.DATA}=?", arrayOf(path), includeTrashed = false).firstOrNull()

    fun bySize(sizeBytes: Long): List<Video> =
        query("${MediaStore.Video.Media.SIZE}=?", arrayOf("$sizeBytes"), includeTrashed = false).map { it.video }

    private fun query(selection: String?, args: Array<String>?, includeTrashed: Boolean): List<Row> {
        val bundle = Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, args)
            if (includeTrashed) putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
        }
        val rows = mutableListOf<Row>()
        context.contentResolver.query(collection, columns, bundle, null)?.use { c ->
            while (c.moveToNext()) row(c)?.let(rows::add)
        }
        return rows
    }

    private fun row(c: Cursor): Row? {
        val path = c.getString(1) ?: return null
        val video = Video(
            mediaId = c.getLong(0),
            path = path,
            name = c.getString(2) ?: path.substringAfterLast('/'),
            sizeBytes = c.getLong(3),
            durationMs = c.getLong(4),
            width = c.getInt(5),
            height = c.getInt(6),
            dateTakenMs = c.getLong(7).takeIf { it > 0 } ?: (c.getLong(8) * 1000),
            modifiedSeconds = c.getLong(8),
            fps = c.getFloat(9).takeIf { it > 0 } ?: 30f,
            isFavorite = c.getInt(10) == 1,
        )
        return Row(video, trashed = c.getInt(11) == 1)
    }
}
