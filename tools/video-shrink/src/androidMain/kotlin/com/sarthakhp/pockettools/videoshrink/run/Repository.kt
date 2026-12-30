package com.sarthakhp.pockettools.videoshrink.run

import com.sarthakhp.pockettools.videoshrink.domain.remainingMillis
import com.sarthakhp.pockettools.core.AppLog
import com.sarthakhp.pockettools.videoshrink.data.JobStore
import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Running(val jobId: String, val progress: Float, val startedMs: Long, val heat: String? = null) {
    val remainingMs get() = remainingMillis(System.currentTimeMillis() - startedMs, progress)
}

/** The list of jobs. Every change is written to disk before it is shown or acted on. */
class Repository(private val store: JobStore, private val log: AppLog) {
    private val state = MutableStateFlow<List<Job>>(emptyList())
    val jobs = state.asStateFlow()

    val running = MutableStateFlow<Running?>(null)

    /** Why the queue is waiting, if it is. */
    val pause = MutableStateFlow<String?>(null)

    @Synchronized
    fun reload() {
        state.value = store.loadAll()
    }

    /** Something is waiting, or was cut off half way by a crash, a reboot or the system. */
    fun hasUnfinished() = state.value.any {
        it.state == JobState.QUEUED || it.state == JobState.ENCODING || it.state == JobState.VERIFYING
    }

    fun job(id: String) = state.value.firstOrNull { it.id == id }

    @Synchronized
    fun enqueue(video: Video, preset: Preset): Job {
        state.value.firstOrNull { it.active && it.source.path == video.path }?.let { return it }
        val now = System.currentTimeMillis()
        val job = Job("$now-${video.mediaId}", video, preset, JobState.QUEUED, now)
        store.save(job)
        state.value = state.value + job
        log.add("queued ${video.name} as ${preset.id}")
        return job
    }

    /** Applies [change] to the newest version of the job. Returns null if the job is gone. */
    @Synchronized
    fun update(id: String, change: (Job) -> Job): Job? {
        val old = job(id) ?: return null
        val new = change(old).copy(updatedMs = System.currentTimeMillis())
        store.save(new)
        state.value = state.value.map { if (it.id == id) new else it }
        if (new.state != old.state) log.add("${new.source.name}: ${old.state} -> ${new.state} ${new.reason.orEmpty()}")
        return new
    }

    fun move(id: String, to: JobState, reason: String? = null) =
        update(id) { it.copy(state = to, reason = reason, question = null) }

    fun discard(id: String) {
        val job = job(id) ?: return
        move(id, JobState.CANCELLED)
        store.discardFiles(job)
    }
}
