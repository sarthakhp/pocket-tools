package com.sarthakhp.pockettools.videoshrink.app

import android.content.Context
import android.media.ThumbnailUtils
import android.util.Size
import androidx.compose.ui.graphics.asImageBitmap
import com.sarthakhp.pockettools.ui.Thumbnails
import com.sarthakhp.pockettools.videoshrink.data.MediaLibrary
import com.sarthakhp.pockettools.videoshrink.ui.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val phoneDates = Dates { SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(it)) }

private val size = Size(640, 400)

/** Thumbnail keys are "mediaId|path". */
fun phoneThumbnails(context: Context, library: MediaLibrary) = Thumbnails { key ->
    withContext(Dispatchers.IO) {
        val id = key.substringBefore('|').toLongOrNull()
        val file = File(key.substringAfter('|'))
        runCatching {
            val bitmap = if (file.exists()) {
                ThumbnailUtils.createVideoThumbnail(file, size, null)
            } else {
                context.contentResolver.loadThumbnail(library.uri(id!!), size, null)
            }
            bitmap.asImageBitmap()
        }.getOrNull()
    }
}
