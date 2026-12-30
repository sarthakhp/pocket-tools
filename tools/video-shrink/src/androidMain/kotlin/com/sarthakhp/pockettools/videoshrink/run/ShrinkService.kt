package com.sarthakhp.pockettools.videoshrink.run

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.formatSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job as Task

private const val CANCEL = "cancel"

/** Keeps encoding alive while the app is in the background. */
class ShrinkService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val graph by lazy { Graph.of(this) }
    private val notices by lazy { Notices(this) }
    private var worker: Task? = null
    private var current: Task? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(PROGRESS_ID, progress("", null), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING)
        if (intent?.action == CANCEL) {
            graph.repository.running.value?.let { graph.repository.discard(it.jobId) }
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
                notices.update(progress(job.source.name, running.progress))
            }
        }
        try {
            // Jobs left half done by a crash start again.
            graph.repository.jobs.value
                .filter { it.state == JobState.ENCODING || it.state == JobState.VERIFYING }
                .forEach { graph.repository.move(it.id, JobState.QUEUED) }
            while (true) {
                val job = graph.engine.next() ?: break
                current = scope.launch { graph.engine.run(job) }
                current?.join()
                report(job)
            }
        } finally {
            watcher.cancel()
            if (wake.isHeld) wake.release()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun report(before: Job) {
        val job = graph.repository.job(before.id) ?: return
        if (job.state == JobState.READY) {
            notices.tell(
                READY_ID,
                "Ready to replace",
                "${formatSize(job.source.sizeBytes)} is now ${formatSize(job.outputBytes)}. Delete the old one.",
            )
        }
    }

    private fun progress(name: String, fraction: Float?) = notices.progress(
        name,
        fraction,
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
