package com.sarthakhp.pockettools.videoshrink.data

import android.os.Environment
import com.sarthakhp.pockettools.videoshrink.domain.Job
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * One folder per job under /sdcard/PocketTools, holding job.json and the small copy. These files are
 * the only record, so nothing is lost if the app is reinstalled.
 */
class JobStore(private val root: File = File(Environment.getExternalStorageDirectory(), "PocketTools")) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val jobs get() = File(root, "jobs")

    fun loadAll(): List<Job> = jobs.listFiles().orEmpty().mapNotNull { folder ->
        val file = File(folder, "job.json")
        runCatching { json.decodeFromString<Job>(file.readText()) }.getOrNull()
    }.sortedBy { it.createdMs }

    fun save(job: Job) {
        val folder = folder(job.id)
        File(root, ".nomedia").createNewFile()
        val temp = File(folder, "job.json.tmp")
        temp.writeText(json.encodeToString(job))
        Files.move(temp.toPath(), File(folder, "job.json").toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    fun staged(job: Job) = File(folder(job.id), job.source.name)

    fun partial(job: Job) = File(folder(job.id), "partial.mp4")

    /** Removes only files this app made. */
    fun discardFiles(job: Job) {
        partial(job).delete()
        staged(job).delete()
    }

    private fun folder(id: String) = File(jobs, id).apply { mkdirs() }
}
