package com.sarthakhp.pockettools.videoshrink.app

import com.sarthakhp.pockettools.videoshrink.domain.formatAbout
import com.sarthakhp.pockettools.videoshrink.domain.Learned
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.refusal
import com.sarthakhp.pockettools.videoshrink.domain.suggestions
import com.sarthakhp.pockettools.videoshrink.ui.FinderScreen
import com.sarthakhp.pockettools.videoshrink.ui.FinderState
import com.sarthakhp.pockettools.videoshrink.ui.HistoryScreen
import com.sarthakhp.pockettools.videoshrink.ui.HistoryState
import com.sarthakhp.pockettools.videoshrink.ui.JobAction
import com.sarthakhp.pockettools.videoshrink.ui.JobScreen
import com.sarthakhp.pockettools.videoshrink.ui.PresetEvent
import com.sarthakhp.pockettools.videoshrink.ui.PresetScreen
import com.sarthakhp.pockettools.videoshrink.ui.PresetState
import com.sarthakhp.pockettools.videoshrink.ui.ProgressUi
import com.sarthakhp.pockettools.videoshrink.ui.ShrinkEvent
import com.sarthakhp.pockettools.videoshrink.ui.ShrinkScreen
import com.sarthakhp.pockettools.videoshrink.ui.ShrinkState
import com.sarthakhp.pockettools.videoshrink.ui.jobItem
import com.sarthakhp.pockettools.videoshrink.ui.jobUi
import com.sarthakhp.pockettools.videoshrink.ui.presetState
import com.sarthakhp.pockettools.videoshrink.ui.savedText
import com.sarthakhp.pockettools.videoshrink.ui.thumbnailKey
import com.sarthakhp.pockettools.videoshrink.ui.videoItem

private const val DAY_MS = 24 * 60 * 60 * 1000L

/** The tool's screens. [onExit] leaves the tool. */
@Composable
fun VideoShrinkTool(model: ShrinkViewModel, onExit: () -> Unit) {
    val jobs by model.graph.repository.jobs.collectAsState()
    val activity = LocalContext.current as Activity
    val back = { if (!model.back()) onExit() }
    BackHandler(onBack = back)
    val dates = phoneDates

    fun openPhotos(path: String) {
        val intent = model.photosIntent(path)
        if (intent == null || runCatching { activity.startActivity(intent) }.isFailure) {
            Toast.makeText(activity, "Open this video in Google Photos yourself.", Toast.LENGTH_LONG).show()
        }
    }

    when (val page = model.page) {
        Page.Main -> ShrinkScreen(mainState(model, jobs), onBack = back, onEvent = { event ->
            when (event) {
                ShrinkEvent.Allow -> activity.requestNextAccess()
                ShrinkEvent.Find -> model.open(Page.Finder)
                ShrinkEvent.History -> model.open(Page.History)
                is ShrinkEvent.OpenJob ->
                    jobs.lastOrNull { it.source.thumbnailKey == event.key }?.let { model.open(Page.Detail(it.id)) }
                is ShrinkEvent.ViewVideo ->
                    model.videos.firstOrNull { it.thumbnailKey == event.key }?.let { openPhotos(it.path) }
                is ShrinkEvent.OpenVideo ->
                    model.videos.firstOrNull { it.thumbnailKey == event.key }?.let(model::choose)
            }
        })

        Page.Finder -> FinderScreen(
            if (model.loading) FinderState(loading = true) else finderState(model.videos, model.filters, Learned(jobs)),
            onFilter = { model.filters = model.filters.toggle(it) },
            onMonth = { model.filters = model.filters.pickMonth(it) },
            onPick = { key -> model.videos.firstOrNull { it.thumbnailKey == key }?.let(model::choose) },
            onBack = back,
            onView = { key -> model.videos.firstOrNull { it.thumbnailKey == key }?.let { openPhotos(it.path) } },
        )

        Page.Shared -> FinderScreen(
            FinderState(title = "Pick a shared video", items = model.shared.map { videoItem(it, dates, Learned(jobs)) }),
            onFilter = {},
            onMonth = {},
            onPick = { key -> model.shared.firstOrNull { it.thumbnailKey == key }?.let(model::choose) },
            onBack = back,
            onView = { key -> model.shared.firstOrNull { it.thumbnailKey == key }?.let { openPhotos(it.path) } },
        )

        is Page.Share -> PresetScreen(
            PresetState(loading = if (page.error == null) "Finding the video" else null, error = page.error),
            onEvent = {},
            onBack = back,
        )

        is Page.Choose -> {
            val video = model.inspected
            val state = if (video == null) {
                PresetState(loading = "Reading the video")
            } else {
                presetState(video, model.preset, model.custom, refusal(video), dates, Learned(jobs))
            }
            PresetScreen(state, onBack = back, onEvent = { event ->
                val chosen = (Preset.all + Preset.custom(model.custom.shortSide, model.custom.megabits))
                    .first { it.id == model.preset }
                when (event) {
                    is PresetEvent.Select -> model.preset = event.id
                    is PresetEvent.Custom ->
                        model.custom = model.custom.copy(shortSide = event.shortSide, megabits = event.megabits)
                    PresetEvent.Shrink -> video?.let { model.shrink(it, chosen) }
                    PresetEvent.View -> video?.let { openPhotos(it.path) }
                    PresetEvent.Preview -> video?.let { model.open(Page.Preview(it, chosen)) }
                }
            })
        }

        is Page.Preview -> PreviewPage(model, page.video, page.preset, back)

        is Page.Detail -> {
            val job = jobs.firstOrNull { it.id == page.jobId }
            val running by model.graph.repository.running.collectAsState()
            val pause by model.graph.repository.pause.collectAsState()
            if (job != null) {
                val mine = running?.takeIf { it.jobId == job.id }
                val ui = jobUi(job, dates, mine?.progress, mine?.remainingMs, mine?.heat)
                val waiting = if (job.state == JobState.QUEUED) pause else null
                JobScreen(ui.copy(banner = waiting ?: ui.banner), onBack = back, onAction = { action ->
                    when (action) {
                        JobAction.OPEN_PHOTOS, JobAction.PLAY -> openPhotos(job.source.path)
                        JobAction.CHECK -> model.check {
                            Toast.makeText(activity, "Nothing has changed yet.", Toast.LENGTH_SHORT).show()
                        }
                        JobAction.PLACE -> model.placeAnyway(job.id)
                        JobAction.DISCARD -> model.discard(job.id, onDone = { back() }) {
                            Toast.makeText(
                                activity,
                                "Kept. Your original is no longer on the phone. Restore it from the " +
                                    "Google Photos trash first.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                        JobAction.RETRY -> {
                            val video = model.videos.firstOrNull { it.path == job.source.path }
                            if (video != null) model.choose(video) else {
                                Toast.makeText(activity, "That video is no longer here.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                })
            }
        }

        Page.History -> {
            val past = jobs.filter { !it.active }.sortedByDescending { it.updatedMs }
            val (saved, caption) = savedText(jobs)
            HistoryScreen(
                HistoryState(saved, caption, past.map { jobItem(it, dates) }),
                onOpen = { key ->
                    past.firstOrNull { it.source.thumbnailKey == key }?.let { model.open(Page.Detail(it.id)) }
                },
                onBack = back,
            )
        }
    }
}

@Composable
private fun mainState(model: ShrinkViewModel, jobs: List<Job>): ShrinkState {
    val running by model.graph.repository.running.collectAsState()
    val pause by model.graph.repository.pause.collectAsState()
    val dates = phoneDates
    val (saved, caption) = savedText(jobs)
    val now = System.currentTimeMillis()
    val current = jobs.firstOrNull { it.id == running?.jobId }
    val taken = jobs.filter { it.active || it.state == JobState.DONE }.map { it.source.path }.toSet()
    return ShrinkState(
        saved = saved,
        savedCaption = caption,
        permission = model.access,
        pause = pause,
        running = current?.let {
            val item = jobItem(it, dates)
            val left = running?.remainingMs?.let { ms -> " · ${formatAbout(ms)} left" }.orEmpty()
            val heat = running?.heat?.let { text -> " · $text" }.orEmpty()
            ProgressUi(item.copy(detail = item.detail + left + heat), running?.progress)
        },
        ready = jobs.filter { it.state == JobState.READY }.map { jobItem(it, dates) },
        attention = jobs.filter {
            it.state == JobState.NEEDS_ANSWER || (it.state == JobState.FAILED && now - it.updatedMs < DAY_MS)
        }.map { jobItem(it, dates) },
        waiting = jobs.filter { it.state == JobState.QUEUED && it.id != current?.id }.map { jobItem(it, dates) },
        suggestions = suggestions(model.videos, taken).take(8).map { videoItem(it, dates, Learned(jobs)) },
        loading = model.loading && model.access == null,
    )
}
