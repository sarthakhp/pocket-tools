package com.sarthakhp.pockettools.videoshrink.data

import android.content.Context
import android.media.MediaScannerConnection
import com.sarthakhp.pockettools.videoshrink.domain.Job
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.coroutines.resume

/** Moves a small copy to the original's path. Refuses if anything is already there. */
class Placer(private val context: Context, private val store: JobStore) {
    fun place(job: Job) {
        val staged = store.staged(job)
        val target = File(job.source.path)
        check(!target.exists()) { "Something is already at ${target.path}" }
        check(staged.length() == job.outputBytes) { "The small copy is incomplete" }
        target.parentFile?.mkdirs()
        staged.setLastModified(job.source.modifiedSeconds * 1000)
        Files.move(staged.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    suspend fun scan(path: String) = suspendCancellableCoroutine { continuation ->
        MediaScannerConnection.scanFile(context, arrayOf(path), null) { _, _ -> continuation.resume(Unit) }
    }
}
