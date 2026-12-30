package com.sarthakhp.pockettools.videoshrink.data

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import com.sarthakhp.pockettools.videoshrink.domain.Video
import java.io.File

/** What the file itself says, as opposed to what MediaStore says about it. */
data class FileFacts(
    val durationMs: Long,
    val shortSide: Int,
    val longSide: Int,
    val rotation: Int,
    val fps: Float,
    val isHdr: Boolean,
    val audioTracks: Int,
    val date: String?,
    val location: String?,
)

fun readFacts(file: File): FileFacts {
    var width = 0
    var height = 0
    var fps = 0f
    var hdr = false
    var audio = 0
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(file.path)
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) audio++
            if (!mime.startsWith("video/")) continue
            width = format.getInteger(MediaFormat.KEY_WIDTH)
            height = format.getInteger(MediaFormat.KEY_HEIGHT)
            fps = runCatching { format.getInteger(MediaFormat.KEY_FRAME_RATE).toFloat() }.getOrDefault(0f)
            val transfer = runCatching { format.getInteger(MediaFormat.KEY_COLOR_TRANSFER) }.getOrDefault(0)
            hdr = mime == MediaFormat.MIMETYPE_VIDEO_DOLBY_VISION ||
                transfer == MediaFormat.COLOR_TRANSFER_ST2084 || transfer == MediaFormat.COLOR_TRANSFER_HLG
        }
    } finally {
        extractor.release()
    }
    MediaMetadataRetriever().use { r ->
        r.setDataSource(file.path)
        fun key(k: Int) = r.extractMetadata(k)
        val capture = key(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() ?: 0f
        return FileFacts(
            durationMs = key(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0,
            shortSide = minOf(width, height),
            longSide = maxOf(width, height),
            rotation = key(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0,
            fps = maxOf(fps, capture),
            isHdr = hdr,
            audioTracks = audio,
            date = key(MediaMetadataRetriever.METADATA_KEY_DATE),
            location = key(MediaMetadataRetriever.METADATA_KEY_LOCATION),
        )
    }
}

/** Fills in what only the file knows: frame rate, HDR and audio tracks. */
fun Video.inspected(): Video {
    val facts = readFacts(File(path))
    return copy(
        fps = facts.fps.takeIf { it > 0 } ?: fps,
        isHdr = facts.isHdr,
        audioTracks = facts.audioTracks,
    )
}
