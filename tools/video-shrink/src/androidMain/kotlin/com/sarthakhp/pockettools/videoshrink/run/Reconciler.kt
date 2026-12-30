package com.sarthakhp.pockettools.videoshrink.run

import com.sarthakhp.pockettools.core.AppLog
import com.sarthakhp.pockettools.videoshrink.data.MediaLibrary
import com.sarthakhp.pockettools.videoshrink.data.Observer
import com.sarthakhp.pockettools.videoshrink.data.Placer
import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.Step
import com.sarthakhp.pockettools.videoshrink.domain.mayDiscard
import com.sarthakhp.pockettools.videoshrink.domain.nextStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Notices that originals were deleted and puts the small copies in their place. */
class Reconciler(
    private val repository: Repository,
    private val observer: Observer,
    private val placer: Placer,
    private val library: MediaLibrary,
    private val log: AppLog,
    private val onReplaced: (Job) -> Unit,
) {
    private val lock = Mutex()

    /** Returns the jobs that were replaced during this call. */
    suspend fun run(): List<Job> = withContext(Dispatchers.IO) {
        lock.withLock {
            repository.jobs.value
                .filter { it.state in setOf(JobState.READY, JobState.PLACING, JobState.NEEDS_ANSWER) }
                .mapNotNull { job ->
                    runCatching { apply(job) }.onFailure { log.add("reconcile ${job.source.name}", it) }.getOrNull()
                }
        }
    }

    /** The owner asked to add the small copy although the original vanished without a trace. */
    suspend fun placeAnyway(id: String) {
        repository.move(id, JobState.PLACING)
        run()
    }

    /** Drops a job and its small copy. Returns false, changing nothing, if that is not safe. */
    suspend fun discard(id: String): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            val job = repository.job(id) ?: return@withLock true
            val safe = mayDiscard(job.state, observer.observe(job).original)
            if (safe) repository.discard(id) else log.add("kept the small copy of ${job.source.name}")
            safe
        }
    }

    private suspend fun apply(job: Job): Job? {
        when (val step = nextStep(job.state, observer.observe(job))) {
            Step.Wait -> if (job.state != JobState.READY) repository.move(job.id, JobState.READY)
            Step.Requeue -> repository.move(job.id, JobState.QUEUED)
            is Step.Ask -> repository.update(job.id) {
                it.copy(state = JobState.NEEDS_ANSWER, question = step.question)
            }
            is Step.Fail -> repository.move(job.id, JobState.FAILED, step.reason)
            Step.Place -> {
                repository.move(job.id, JobState.PLACING)
                placer.place(job)
                return finish(job)
            }
            Step.Finish -> return finish(job)
        }
        return null
    }

    private suspend fun finish(job: Job): Job? {
        placer.scan(job.source.path)
        val placed = library.byPath(job.source.path)?.video
        val dateKept = placed != null && abs(placed.dateTakenMs - job.source.dateTakenMs) < 2000
        val done = repository.move(
            job.id,
            JobState.DONE,
            if (dateKept) null else "Check the date of this video in Google Photos.",
        )
        done?.let(onReplaced)
        return done
    }
}
