package com.sarthakhp.pockettools.videoshrink.run

import com.sarthakhp.pockettools.core.heatText
import android.content.Context
import com.sarthakhp.pockettools.core.AppLog
import com.sarthakhp.pockettools.core.busyReason
import com.sarthakhp.pockettools.core.freeBytes
import com.sarthakhp.pockettools.videoshrink.data.Encoder
import com.sarthakhp.pockettools.videoshrink.data.JobStore
import com.sarthakhp.pockettools.videoshrink.data.inspected
import com.sarthakhp.pockettools.videoshrink.data.verify
import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.estimateBytes
import com.sarthakhp.pockettools.videoshrink.domain.refusal
import com.sarthakhp.pockettools.videoshrink.domain.worthIt
import kotlinx.coroutines.CancellationException
import java.io.File

private const val SPARE_BYTES = 2_000_000_000L
private const val MAX_WAITING_BYTES = 5_000_000_000L

/** Encodes queued jobs one at a time. */
class Engine(
    private val context: Context,
    private val repository: Repository,
    private val store: JobStore,
    private val encoder: Encoder,
    private val log: AppLog,
) {
    /** The next job to work on, or null when the queue is empty or has to wait. */
    fun next(): Job? {
        val job = repository.jobs.value.firstOrNull { it.state == JobState.QUEUED }
        repository.pause.value = job?.let(::blocker)
        return job?.takeIf { repository.pause.value == null }
    }

    private fun blocker(job: Job): String? {
        val waiting = repository.jobs.value.filter { it.state == JobState.READY }.sumOf { it.outputBytes }
        return context.busyReason() ?: when {
            freeBytes() < estimateBytes(job.source, job.preset) + SPARE_BYTES -> "The phone is almost full."
            waiting > MAX_WAITING_BYTES -> "Finish replacing the ready videos first."
            else -> null
        }
    }

    /** Runs one job to READY, NOT_WORTH_IT or FAILED. Cancellation puts it back in the queue. */
    suspend fun run(job: Job) {
        val id = job.id
        val partial = store.partial(job)
        try {
            val source = job.source.inspected()
            refusal(source)?.let { return fail(id, it) }
            if (!sameFile(job)) return fail(id, "The original changed or moved. Share it again.")
            repository.update(id) { it.copy(source = source, state = JobState.ENCODING) }
            partial.delete()
            val started = System.currentTimeMillis()
            encoder.encode(source, job.preset, partial) { repository.running.value = Running(id, it, started, context.heatText()) }
            val took = System.currentTimeMillis() - started
            repository.update(id) { if (it.state == JobState.CANCELLED) it else it.copy(encodeMs = took) }
            if (cancelled(id)) return partial.delete().let {}
            repository.move(id, JobState.VERIFYING)
            verify(source, job.preset, partial)?.let { return fail(id, "The small copy failed a check: $it.") }
            if (cancelled(id)) return partial.delete().let {}
            finish(job, partial)
        } catch (cancel: CancellationException) {
            partial.delete()
            if (repository.job(id)?.state != JobState.CANCELLED) repository.move(id, JobState.QUEUED)
            throw cancel
        } catch (error: Exception) {
            log.add("encode failed for ${job.source.name}", error)
            fail(id, "Shrinking failed. The log has the details.")
        } finally {
            repository.running.value = null
        }
    }

    private fun cancelled(id: String) = repository.job(id)?.state == JobState.CANCELLED

    private fun sameFile(job: Job): Boolean {
        val file = File(job.source.path)
        return file.length() == job.source.sizeBytes && file.lastModified() / 1000 == job.source.modifiedSeconds
    }

    private fun finish(job: Job, partial: File) {
        val size = partial.length()
        if (!worthIt(job.source.sizeBytes, size)) {
            repository.update(job.id) {
                it.copy(state = JobState.NOT_WORTH_IT, outputBytes = size, reason = "It would not get much smaller.")
            }
            partial.delete()
            return
        }
        check(partial.renameTo(store.staged(job))) { "Could not keep the small copy" }
        repository.update(job.id) { it.copy(state = JobState.READY, outputBytes = size, reason = null) }
    }

    private fun fail(id: String, reason: String) {
        repository.move(id, JobState.FAILED, reason)
        repository.job(id)?.let { store.partial(it).delete() }
    }
}
