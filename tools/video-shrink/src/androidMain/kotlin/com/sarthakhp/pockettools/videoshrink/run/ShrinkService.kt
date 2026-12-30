package com.sarthakhp.pockettools.videoshrink.run

import com.sarthakhp.pockettools.videoshrink.domain.formatAbout
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import com.sarthakhp.pockettools.core.busyReason
import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.formatSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job as Task

private const val CANCEL = "cancel"
private const val RETRY_MS = 60_000L

/** Waiting counts against the system's daily limit, so give up after an hour. */
private const val MAX_RETRIES = 60

/** Keeps encoding alive while the app is in the background. */
class ShrinkService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val graph by lazy { Graph.of(this) }
    private val notices by lazy { Notices(this) }
    private var worker: Task? = null
    private var current: Task? = null
    private var lastStartId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        // The system can refuse this when it restarts us in the background. The queue is on disk.
        runCatching {
            startForeground(PROGRESS_ID, progress("", null), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING)
        }.onFailure {
            graph.log.add("could not run in the background", it)
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == CANCEL) {
            graph.repository.running.value?.let { running ->
                // Only a running encode, which has no finished copy to lose.
                graph.repository.discard(running.jobId)
            }
            current?.cancel()
        }
        if (worker?.isActive != true) worker = scope.launch { work() }
        return START_STICKY
    }

    private suspend fun work() {
        val wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pockettools:shrink")
        wake.acquire(6 * 60 * 60 * 1000L)
        val watcher = scope.launch {
            graph.repository.running.collect { running ->
                val job = running?.let { graph.repository.job(it.jobId) } ?: return@collect
                val left = listOfNotNull(running.remainingMs?.let { "${formatAbout(it)} left" }, running.heat)
                    .joinToString(" · ").ifEmpty { null }
                notices.update(progress(job.source.name, running.progress, left))
            }
        }
        try {
            // Jobs left half done by a crash start again.
            graph.repository.jobs.value
                .filter { it.state == JobState.ENCODING || it.state == JobState.VERIFYING }
                .forEach { graph.repository.move(it.id, JobState.QUEUED) }
            var retries = 0
            while (true) {
                val job = graph.engine.next()
                if (job == null) {
                    val reason = graph.repository.pause.value ?: break
                    // Heat and low battery pass by themselves, so wait here. The rest needs the owner.
                    if (busyReason() != null && retries++ < MAX_RETRIES) {
                        notices.update(waiting(reason))
                        if (wake.isHeld) wake.release()
                        delay(RETRY_MS)
                        wake.acquire(6 * 60 * 60 * 1000L)
                        continue
                    }
                    notices.tell(READY_ID, "Shrinking is waiting", reason)
                    break
                }
                retries = 0
                current = scope.launch { graph.engine.run(job) }
                // Cancelling in the app only marks the job, so stop the encoder when that happens.
                val cancelWatch = scope.launch {
                    graph.repository.jobs.first { list -> list.any { it.id == job.id && it.state == JobState.CANCELLED } }
                    current?.cancel()
                }
                current?.join()
                cancelWatch.cancel()
                report(job)
            }
        } finally {
            watcher.cancel()
            if (wake.isHeld) wake.release()
            // A video added while the queue was winding down must not be left waiting.
            val more = graph.repository.pause.value == null &&
                graph.repository.jobs.value.any { it.state == JobState.QUEUED }
            if (more && scope.isActive) {
                worker = scope.launch { work() }
            } else {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelfResult(lastStartId)
            }
        }
    }

    private fun waiting(reason: String) = notices.progress(
        "$reason It continues by itself.",
        null,
        null,
        PendingIntent.getService(
            this, 1, Intent(this, ShrinkService::class.java).setAction(CANCEL), PendingIntent.FLAG_IMMUTABLE,
        ),
        "Shrinking is waiting",
    )

    /** Every way a job can end is announced, because the phone is usually locked by then. */
    private fun report(before: Job) {
        val job = graph.repository.job(before.id) ?: return
        val (title, text) = when (job.state) {
            JobState.READY -> "Ready to replace" to
                "${formatSize(job.source.sizeBytes)} is now ${formatSize(job.outputBytes)}. Delete the old one."
            JobState.FAILED -> "Could not shrink a video" to job.reason.orEmpty()
            JobState.NOT_WORTH_IT -> "Not worth shrinking" to "${job.source.name} is kept as it is."
            else -> return
        }
        notices.tell(READY_ID, title, text)
    }

    private fun progress(name: String, fraction: Float?, left: String? = null) = notices.progress(
        name,
        fraction,
        left,
        PendingIntent.getService(
            this, 1, Intent(this, ShrinkService::class.java).setAction(CANCEL), PendingIntent.FLAG_IMMUTABLE,
        ),
    )

    /** Android limits this kind of work to some hours a day. The queue is saved, so just stop. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        graph.log.add("system time limit reached, pausing")
        scope.cancel()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            context.startForegroundService(Intent(context, ShrinkService::class.java))
        }
    }
}
