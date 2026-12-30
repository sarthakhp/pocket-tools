package com.sarthakhp.pockettools.videoshrink.domain

import kotlinx.serialization.Serializable

enum class JobState {
    QUEUED, ENCODING, VERIFYING, READY, PLACING, DONE,
    FAILED, NOT_WORTH_IT, CANCELLED, NEEDS_ANSWER,
}

enum class Question { ORIGINAL_MISSING, ORIGINAL_MOVED, NAME_TAKEN }

@Serializable
data class Job(
    val id: String,
    val source: Video,
    val preset: Preset,
    val state: JobState,
    val createdMs: Long,
    val updatedMs: Long = createdMs,
    val outputBytes: Long = 0,
    val reason: String? = null,
    val question: Question? = null,
    /** How long encoding took, for later time estimates. */
    val encodeMs: Long = 0,
) {
    val active get() = state !in finished
    val savedBytes get() = if (state == JobState.DONE) source.sizeBytes - outputBytes else 0L

    companion object {
        private val finished = setOf(JobState.DONE, JobState.FAILED, JobState.NOT_WORTH_IT, JobState.CANCELLED)
    }
}
