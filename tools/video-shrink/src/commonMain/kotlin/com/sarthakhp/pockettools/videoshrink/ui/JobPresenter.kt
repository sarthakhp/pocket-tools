package com.sarthakhp.pockettools.videoshrink.ui

import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.Question
import com.sarthakhp.pockettools.videoshrink.domain.formatSize

object JobAction {
    const val OPEN_PHOTOS = "open"
    const val CHECK = "check"
    const val DISCARD = "discard"
    const val PLACE = "place"
    const val RETRY = "retry"
    const val PLAY = "play"
}

private val losses = listOf("Albums, favourite mark and caption", "Comments and shared links")

fun jobUi(job: Job, dates: Dates, progress: Float?): JobUi {
    val before = formatSize(job.source.sizeBytes)
    val after = formatSize(job.outputBytes)
    val base = JobUi(
        thumbnail = job.source.thumbnailKey,
        headline = statusText(job),
        caption = dates.format(job.source.dateTakenMs),
        facts = listOf("File" to job.source.name, "Folder" to job.source.folder.substringAfter("/0/")),
    )
    val discard = JobAction.DISCARD
    return when (job.state) {
        JobState.QUEUED, JobState.ENCODING, JobState.VERIFYING -> base.copy(
            busy = true,
            progress = progress.takeIf { job.state == JobState.ENCODING },
            secondary = listOf(ActionUi(discard, "Cancel")),
        )
        JobState.PLACING -> base.copy(busy = true)
        JobState.READY -> base.copy(
            headline = after,
            caption = "Ready to replace · was $before · ${base.caption}",
            banner = "Delete the old video in Google Photos, not in Gallery. " +
                "The small one then takes its place by itself.",
            losses = losses,
            primary = ActionUi(JobAction.OPEN_PHOTOS, "Open in Google Photos"),
            secondary = listOf(
                ActionUi(JobAction.CHECK, "I deleted it, check now"),
                ActionUi(discard, "Keep the original", "The small copy is removed. Your video stays as it is."),
            ),
        )
        JobState.NEEDS_ANSWER -> answer(job, base)
        JobState.DONE -> base.copy(
            headline = after,
            caption = "Replaced · was $before · ${base.caption}",
            banner = job.reason ?: "The old video stays in the Google Photos trash for 60 days.",
            warning = job.reason != null,
            primary = ActionUi(JobAction.PLAY, "Open in Google Photos"),
        )
        JobState.FAILED, JobState.NOT_WORTH_IT, JobState.CANCELLED -> base.copy(
            banner = job.reason ?: "Your original is as it was.",
            warning = job.state == JobState.FAILED,
            secondary = listOf(ActionUi(JobAction.RETRY, "Choose quality again")),
        )
    }
}

private fun answer(job: Job, base: JobUi): JobUi {
    val gone = "This is the only small copy. If the original is not in the Google Photos trash or cloud, " +
        "the video is lost."
    return when (job.question) {
        Question.NAME_TAKEN -> base.copy(
            banner = "Another file now has this name, so nothing was changed. Move or rename it, then check again.",
            warning = true,
            primary = ActionUi(JobAction.CHECK, "Check again"),
            secondary = listOf(ActionUi(JobAction.DISCARD, "Remove the small copy", gone)),
        )
        else -> base.copy(
            banner = if (job.question == Question.ORIGINAL_MOVED) {
                "The original seems to have moved to another folder."
            } else {
                "The original left the phone but is not in the trash. It may still be in your cloud."
            },
            warning = true,
            primary = ActionUi(JobAction.CHECK, "Check again"),
            secondary = listOf(
                ActionUi(
                    JobAction.PLACE,
                    "Add the small copy anyway",
                    "If the original is still in your cloud, you will see this video twice.",
                ),
                ActionUi(JobAction.DISCARD, "Remove the small copy", gone),
            ),
        )
    }
}
