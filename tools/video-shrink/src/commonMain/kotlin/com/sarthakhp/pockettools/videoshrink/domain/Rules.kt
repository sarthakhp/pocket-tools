package com.sarthakhp.pockettools.videoshrink.domain

/** Saving below this share of the original is not worth replacing a video for. */
const val MIN_SAVING = 0.25

private const val AUDIO_BITS = 256_000

fun estimateBytes(video: Video, preset: Preset): Long {
    val bits = (preset.bitrateFor(video) + AUDIO_BITS).toLong() * video.durationMs / 1000
    return minOf(bits / 8, video.sizeBytes)
}

fun savingShare(originalBytes: Long, newBytes: Long): Double =
    if (originalBytes <= 0) 0.0 else 1.0 - newBytes.toDouble() / originalBytes

fun worthIt(originalBytes: Long, newBytes: Long) = savingShare(originalBytes, newBytes) >= MIN_SAVING

/** Why this video cannot be shrunk, in words for the owner. Null means it can. */
fun refusal(video: Video): String? = when {
    !video.name.endsWith(".mp4", ignoreCase = true) -> "Only MP4 files can be shrunk, so the name stays the same."
    video.isHdr -> "This is an HDR video. Shrinking would lose its colours."
    video.fps >= 115f -> "This is a slow motion video. Those are not supported yet."
    video.audioTracks > 1 -> "This video has several audio tracks, and one could be lost."
    video.durationMs <= 0 -> "This file could not be read."
    else -> null
}

private const val MIN_CANDIDATE_BYTES = 80L * 1024 * 1024

/** Videos worth suggesting, biggest expected saving first. */
fun suggestions(videos: List<Video>, alreadyDone: Set<String>): List<Video> = videos
    .filter { it.sizeBytes >= MIN_CANDIDATE_BYTES && !it.isFavorite && it.path !in alreadyDone }
    .filter { !it.path.contains("WhatsApp", ignoreCase = true) && refusal(it) == null }
    .filter { worthIt(it.sizeBytes, estimateBytes(it, Preset.Balanced)) }
    .sortedByDescending { it.sizeBytes - estimateBytes(it, Preset.Balanced) }
