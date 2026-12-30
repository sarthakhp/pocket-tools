package com.sarthakhp.pockettools.videoshrink.domain

/**
 * Estimates corrected by earlier results: a median of how past videos turned out, nothing cleverer.
 * With no history it gives the plain formula and no time.
 */
class Learned(jobs: List<Job> = emptyList()) {
    private val sized = jobs.filter { it.outputBytes > 0 }
    private val timed = jobs.filter { it.encodeMs > 0 && it.source.durationMs > 0 }

    fun bytes(video: Video, preset: Preset): Long {
        val formula = estimateBytes(video, preset)
        val same = sized.filter { it.preset.id == preset.id }.ifEmpty { sized }
        val ratio = median(same.map { it.outputBytes.toDouble() / estimateBytes(it.source, it.preset) }) ?: 1.0
        return minOf((formula * ratio).toLong(), video.sizeBytes)
    }

    /** How long shrinking should take, or null before anything has been timed. */
    fun millis(video: Video, preset: Preset): Long? {
        // Speed depends mostly on the sizes read and written, so prefer videos like this one.
        val like = timed.filter {
            it.source.shortSide == video.shortSide &&
                it.preset.outputShortSide(it.source) == preset.outputShortSide(video)
        }.ifEmpty { timed }
        val perFrame = median(like.map { it.encodeMs / frames(it.source) }) ?: return null
        return (perFrame * frames(video)).toLong()
    }

    private fun frames(video: Video) = video.durationMs / 1000.0 * video.fps

    private fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        return (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2
    }
}

/** Time still needed, judged from the progress so far. Null while it is too early to say. */
fun remainingMillis(elapsedMs: Long, progress: Float): Long? =
    if (progress < 0.05f || elapsedMs < 3_000) null else (elapsedMs * (1 - progress) / progress).toLong()
