package com.sarthakhp.pockettools.videoshrink.domain

import kotlinx.serialization.Serializable

@Serializable
data class Video(
    val mediaId: Long,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val dateTakenMs: Long,
    val modifiedSeconds: Long,
    val fps: Float = 30f,
    val isHdr: Boolean = false,
    val audioTracks: Int = 1,
    val isFavorite: Boolean = false,
) {
    val shortSide get() = minOf(width, height)
    val folder get() = path.substringBeforeLast('/')
    val bitrate get() = if (durationMs > 0) sizeBytes * 8_000 / durationMs else 0L
}

@Serializable
data class Preset(
    val id: String,
    val title: String,
    /** Short side of the output. Null keeps the source size. Never upscales. */
    val shortSide: Int?,
    /** Video bits per second for 50 fps and above; see [bitrateFor]. */
    val bitrate: Int,
) {
    fun bitrateFor(video: Video): Int = if (video.fps >= 50f) bitrate else (bitrate * 0.7f).toInt()

    fun outputShortSide(video: Video): Int = minOf(shortSide ?: video.shortSide, video.shortSide)

    companion object {
        val Keep4K = Preset("keep4k", "Keep 4K", null, 20_000_000)
        val Balanced = Preset("balanced", "Balanced", 1080, 8_000_000)
        val Small = Preset("small", "Small", 1080, 4_000_000)
        val Tiny = Preset("tiny", "Tiny", 720, 2_000_000)
        val all = listOf(Keep4K, Balanced, Small, Tiny)

        fun custom(shortSide: Int, megabits: Int) = Preset("custom", "Custom", shortSide, megabits * 1_000_000)
    }
}
