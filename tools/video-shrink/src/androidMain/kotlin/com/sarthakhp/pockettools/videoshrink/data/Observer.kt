package com.sarthakhp.pockettools.videoshrink.data

import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.Observation
import com.sarthakhp.pockettools.videoshrink.domain.Original
import java.io.File
import kotlin.math.abs

/** Looks at the phone and reports what happened to a job's original. Changes nothing. */
class Observer(private val library: MediaLibrary, private val store: JobStore) {
    fun observe(job: Job): Observation {
        val staged = store.staged(job)
        val target = File(job.source.path)
        val targetIsOurs = !staged.exists() && job.outputBytes > 0 && target.length() == job.outputBytes
        return Observation(
            original = original(job),
            stagedOk = staged.exists() && staged.length() == job.outputBytes,
            targetFree = !target.exists(),
            targetIsOurs = targetIsOurs,
        )
    }

    private fun original(job: Job): Original {
        val source = job.source
        val row = library.byId(source.mediaId)
        if (row?.trashed == true) return Original.TRASHED
        val file = File(source.path)
        if (file.exists()) {
            val unchanged = file.length() == source.sizeBytes &&
                file.lastModified() / 1000 == source.modifiedSeconds
            return if (unchanged) Original.UNCHANGED else Original.CHANGED
        }
        val elsewhere = library.bySize(source.sizeBytes).any { abs(it.durationMs - source.durationMs) < 100 }
        return if (elsewhere) Original.MOVED else Original.MISSING
    }
}
