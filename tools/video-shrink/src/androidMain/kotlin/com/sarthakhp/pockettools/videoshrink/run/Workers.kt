package com.sarthakhp.pockettools.videoshrink.run

import android.content.Context
import android.provider.MediaStore
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sarthakhp.pockettools.core.hasAllFilesAccess
import com.sarthakhp.pockettools.videoshrink.domain.estimateBytes
import com.sarthakhp.pockettools.videoshrink.domain.formatSize
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.suggestions
import java.util.concurrent.TimeUnit

/** Checks for deleted originals when MediaStore changes, and now and then in case that was missed. */
class DetectWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (hasAllFilesAccess()) {
            val replaced = Graph.of(applicationContext).reconciler.run()
            if (replaced.isNotEmpty()) {
                val saved = replaced.sumOf { it.source.sizeBytes - it.outputBytes }
                Notices(applicationContext).tell(DONE_ID, "Replaced", "${formatSize(saved)} saved.")
            }
        }
        // Picks up a queue stopped by a reboot, a low battery or a full phone. Allowed from the
        // background only with the battery exemption, so a refusal is not an error.
        val graph = Graph.of(applicationContext)
        if (graph.repository.hasUnfinished() && graph.repository.running.value == null) {
            runCatching { ShrinkService.start(applicationContext) }
                .onFailure { graph.log.add("queue not resumed from the background", it) }
        }
        // A content trigger fires once, so it has to be armed again.
        if (tags.contains(TRIGGER)) arm(applicationContext, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    companion object {
        private const val TRIGGER = "detect-on-change"

        fun schedule(context: Context) {
            arm(context, ExistingWorkPolicy.KEEP)
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "detect-periodic",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<DetectWorker>(6, TimeUnit.HOURS).build(),
            )
        }

        private fun arm(context: Context, policy: ExistingWorkPolicy) {
            val constraints = Constraints.Builder()
                .addContentUriTrigger(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true)
                .build()
            val request = OneTimeWorkRequestBuilder<DetectWorker>().setConstraints(constraints).addTag(TRIGGER)
            WorkManager.getInstance(context).enqueueUniqueWork(TRIGGER, policy, request.build())
        }
    }
}

/** At most one quiet reminder a week, and only when switched on. */
class SuggestWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val graph = Graph.of(applicationContext)
        if (!graph.settings.weeklySuggestion) return Result.success()
        val done = graph.repository.jobs.value.map { it.source.path }.toSet()
        val top = suggestions(graph.library.videos(), done).take(10)
        val saving = top.sumOf { it.sizeBytes - estimateBytes(it, Preset.Balanced) }
        if (saving > 1_000_000_000) {
            Notices(applicationContext).tell(
                SUGGEST_ID, "Videos worth shrinking", "About ${formatSize(saving)} in your ${top.size} biggest.",
            )
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "suggest",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<SuggestWorker>(7, TimeUnit.DAYS)
                    .setInitialDelay(7, TimeUnit.DAYS)
                    .build(),
            )
        }
    }
}
