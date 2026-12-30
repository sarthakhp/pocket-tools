package com.sarthakhp.pockettools.videoshrink.ui

import com.sarthakhp.pockettools.videoshrink.domain.formatAbout
import com.sarthakhp.pockettools.videoshrink.domain.Learned
import com.sarthakhp.pockettools.ui.MediaItemUi
import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import com.sarthakhp.pockettools.videoshrink.domain.estimateBytes
import com.sarthakhp.pockettools.videoshrink.domain.formatDuration
import com.sarthakhp.pockettools.videoshrink.domain.formatResolution
import com.sarthakhp.pockettools.videoshrink.domain.formatSize
import com.sarthakhp.pockettools.videoshrink.domain.savingShare
import com.sarthakhp.pockettools.videoshrink.domain.worthIt

/** Turns a time into the words shown on screen. Each platform formats dates its own way. */
fun interface Dates {
    fun format(ms: Long): String
}

/** Key the thumbnail loader understands: the media id, then the path. */
val Video.thumbnailKey get() = "$mediaId|$path"

fun videoItem(video: Video, dates: Dates, learned: Learned = Learned()): MediaItemUi {
    val saving = video.sizeBytes - learned.bytes(video, Preset.Balanced)
    return MediaItemUi(
        key = video.thumbnailKey,
        title = dates.format(video.dateTakenMs),
        detail = "${formatResolution(video.shortSide)} · ${formatDuration(video.durationMs)}",
        value = formatSize(video.sizeBytes),
        note = if (worthIt(video.sizeBytes, video.sizeBytes - saving)) "save ${formatSize(saving)}" else "",
    )
}

fun statusText(job: Job): String = when (job.state) {
    JobState.QUEUED -> "Waiting to shrink"
    JobState.ENCODING -> "Shrinking"
    JobState.VERIFYING -> "Checking the small copy"
    JobState.READY -> "Ready to replace"
    JobState.PLACING -> "Putting it in place"
    JobState.DONE -> "Replaced"
    JobState.FAILED -> "Did not work"
    JobState.NOT_WORTH_IT -> "Not worth shrinking"
    JobState.CANCELLED -> "Cancelled"
    JobState.NEEDS_ANSWER -> "Needs your answer"
}

private val withSmallCopy = setOf(JobState.READY, JobState.PLACING, JobState.DONE, JobState.NEEDS_ANSWER)

fun jobItem(job: Job, dates: Dates): MediaItemUi {
    val output = job.outputBytes > 0 && job.state in withSmallCopy
    return MediaItemUi(
        key = job.source.thumbnailKey,
        title = dates.format(job.source.dateTakenMs),
        detail = job.reason ?: statusText(job),
        value = formatSize(if (output) job.outputBytes else job.source.sizeBytes),
        note = if (output) "was ${formatSize(job.source.sizeBytes)}" else "",
    )
}

fun savedText(jobs: List<Job>): Pair<String, String> {
    val done = jobs.filter { it.state == JobState.DONE }
    if (done.isEmpty()) return "0 MB" to "saved so far"
    val videos = if (done.size == 1) "video" else "videos"
    return formatSize(done.sumOf { it.savedBytes }) to "saved across ${done.size} $videos"
}

private fun savingLabel(video: Video, bytes: Long) =
    if (worthIt(video.sizeBytes, bytes)) "saves ${(savingShare(video.sizeBytes, bytes) * 100).toInt()}%" else "too small"

fun presetState(
    video: Video,
    selected: String,
    custom: CustomUi,
    refusal: String?,
    dates: Dates,
    learned: Learned = Learned(),
): PresetState {
    val choices = Preset.all + Preset.custom(custom.shortSide, custom.megabits)
    val options = choices.map { preset ->
        val bytes = learned.bytes(video, preset)
        val side = formatResolution(preset.outputShortSide(video))
        val detail = when (preset.id) {
            "keep4k" -> "Same sharpness, lighter file"
            "balanced" -> "$side, good on any screen"
            "small" -> "$side, softer in busy scenes"
            "tiny" -> "$side, for memories only"
            else -> "$side at ${custom.megabits} Mbps"
        }
        val title = if (preset.id == "keep4k") "Keep ${formatResolution(video.shortSide)}" else preset.title
        PresetOptionUi(preset.id, title, detail, formatSize(bytes), savingLabel(video, bytes))
    }
    val chosen = choices.first { it.id == selected }
    val tooSmall = if (worthIt(video.sizeBytes, learned.bytes(video, chosen))) null else {
        "This choice would save very little. Pick a smaller one."
    }
    return PresetState(
        thumbnail = video.thumbnailKey,
        name = video.name,
        facts = "${dates.format(video.dateTakenMs)} · ${formatResolution(video.shortSide)} · " +
            "${video.fps.toInt()} fps · ${formatDuration(video.durationMs)}",
        originalSize = formatSize(video.sizeBytes),
        options = options,
        selected = selected,
        // Only sizes this video can have: its own, and the smaller standard ones.
        custom = custom.copy(
            shortSide = minOf(custom.shortSide, video.shortSide),
            sides = (listOf(video.shortSide) + custom.sides.filter { it < video.shortSide }).sortedDescending(),
        ),
        refusal = refusal,
        time = learned.millis(video, chosen)?.let { "Shrinking will take ${formatAbout(it)}." },
        hint = tooSmall,
    )
}
