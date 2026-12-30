package com.sarthakhp.pockettools.videoshrink.app

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sarthakhp.pockettools.videoshrink.data.inspected
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import com.sarthakhp.pockettools.videoshrink.run.Graph
import com.sarthakhp.pockettools.videoshrink.run.ShrinkService
import com.sarthakhp.pockettools.videoshrink.ui.CustomUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShrinkViewModel(application: Application) : AndroidViewModel(application) {
    val graph = Graph.of(application)

    private val stack = mutableStateListOf<Page>(Page.Main)
    val page get() = stack.last()

    var videos by mutableStateOf<List<Video>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var shared by mutableStateOf<List<Video>>(emptyList())
        private set
    var access by mutableStateOf<String?>(null)
        private set
    var filters by mutableStateOf(Filters())

    /** The video on the quality screen once its details have been read. */
    var inspected by mutableStateOf<Video?>(null)
        private set
    var preset by mutableStateOf(graph.settings.lastPreset)
    var custom by mutableStateOf(CustomUi(1080, 8, listOf(2160, 1440, 1080, 720), listOf(2, 4, 8, 12, 20)))

    fun open(next: Page) {
        stack.add(next)
    }

    /** False when already at the first page. */
    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun home() {
        stack.removeRange(1, stack.size)
    }

    fun refresh() {
        access = getApplication<Application>().missingAccess()
        if (access != null) return
        viewModelScope.launch {
            videos = withContext(Dispatchers.IO) { graph.library.videos() }
            loading = false
            graph.reconciler.run()
            startQueue()
        }
    }

    fun choose(video: Video) {
        inspected = null
        // A choice clamped for a small video must not carry over to the next one.
        custom = custom.copy(shortSide = 1080)
        open(Page.Choose(video))
        viewModelScope.launch {
            inspected = withContext(Dispatchers.IO) { runCatching { video.inspected() }.getOrDefault(video) }
        }
    }

    fun share(uris: List<Uri>) {
        home()
        if (getApplication<Application>().missingAccess() != null) return
        open(Page.Share())
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                runCatching { uris.map { graph.shares.resolve(it) } }
                    .onFailure { graph.log.add("share", it) }
                    .getOrDefault(emptyList())
            }
            val all = found.flatten().distinctBy { it.path }
            graph.log.add("shared ${uris.size}, matched ${all.size}")
            back()
            when {
                all.isEmpty() -> open(
                    Page.Share("This video is not on the phone. In Google Photos tap Download first, then share it again."),
                )
                all.size == 1 && uris.size == 1 -> choose(all.single())
                else -> {
                    shared = all
                    open(Page.Shared)
                }
            }
        }
    }

    fun shrink(video: Video, chosen: Preset) {
        graph.settings.lastPreset = chosen.id
        val job = graph.repository.enqueue(video, chosen)
        startQueue()
        back()
        if (page != Page.Shared) {
            home()
            open(Page.Detail(job.id))
        }
    }

    fun startQueue() {
        if (graph.repository.hasUnfinished()) ShrinkService.start(getApplication())
    }

    fun check(onStillThere: () -> Unit) {
        viewModelScope.launch {
            if (graph.reconciler.run().isEmpty()) onStillThere() else refresh()
            startQueue()
        }
    }

    fun discard(id: String, onDone: () -> Unit, onKept: () -> Unit) {
        viewModelScope.launch {
            if (graph.reconciler.discard(id)) onDone() else onKept()
            startQueue()
        }
    }

    fun placeAnyway(id: String) {
        viewModelScope.launch {
            graph.reconciler.placeAnyway(id)
            refresh()
        }
    }

    fun photosIntent(path: String): Intent? {
        val id = graph.library.byPath(path)?.video?.mediaId ?: return null
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(graph.library.uri(id), "video/mp4")
            .setPackage("com.google.android.apps.photos")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
