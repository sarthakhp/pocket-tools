package com.sarthakhp.pockettools.videoshrink.data

import android.media.MediaMetadataRetriever
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import java.io.File
import kotlin.math.abs

/** Checks the small copy before the owner is told to delete anything. Returns what is wrong, or null. */
fun verify(original: Video, preset: Preset, output: File): String? {
    val before = readFacts(File(original.path))
    val after = readFacts(output)
    val wantedShort = minOf(preset.shortSide ?: before.shortSide, before.shortSide)
    return when {
        abs(after.durationMs - before.durationMs) > 200 -> "the length changed"
        abs(after.shortSide - wantedShort) > 16 -> "the resolution came out wrong"
        after.rotation != before.rotation -> "the rotation changed"
        after.audioTracks != before.audioTracks -> "the sound is missing"
        after.date != before.date -> "the recording date changed"
        !sameLocation(before.location, after.location) -> "the location changed"
        !framesDecode(output, after.durationMs) -> "some frames cannot be played"
        else -> null
    }
}

private val coordinate = Regex("[+-]\\d+(\\.\\d+)?")

/** The same place can be written "+073.6" or "+73.6". */
private fun sameLocation(a: String?, b: String?): Boolean {
    fun parts(s: String?) = s?.let { coordinate.findAll(it).map { m -> m.value.toDouble() }.toList() }.orEmpty()
    val first = parts(a)
    val second = parts(b)
    return first.size == second.size && first.indices.all { abs(first[it] - second[it]) < 0.001 }
}

private fun framesDecode(file: File, durationMs: Long): Boolean = MediaMetadataRetriever().use { r ->
    r.setDataSource(file.path)
    listOf(0L, durationMs / 2, maxOf(0, durationMs - 300)).all { r.getFrameAtTime(it * 1000) != null }
}
