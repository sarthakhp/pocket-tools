package com.sarthakhp.pockettools.videoshrink.data

import android.content.Context
import android.net.Uri
import com.sarthakhp.pockettools.videoshrink.domain.SharedHint
import com.sarthakhp.pockettools.videoshrink.domain.Video
import com.sarthakhp.pockettools.videoshrink.domain.match
import com.sarthakhp.pockettools.videoshrink.domain.mediaIdIn

/**
 * Finds the local file behind a shared video. It reads only the provider's columns: opening the
 * stream of a cloud-only video would download the whole thing.
 */
class ShareResolver(private val context: Context, private val library: MediaLibrary) {
    fun resolve(uri: Uri): List<Video> {
        var hint = SharedHint(mediaId = mediaIdIn(Uri.decode(uri.toString())))
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use
            fun text(column: String) = c.getColumnIndex(column).takeIf { it >= 0 }?.let { c.getString(it) }
            hint = hint.copy(
                name = text("_display_name"),
                sizeBytes = text("_size")?.toLongOrNull(),
                dateTakenMs = text("datetaken")?.toLongOrNull(),
            )
        }
        return match(hint, library.videos())
    }
}
