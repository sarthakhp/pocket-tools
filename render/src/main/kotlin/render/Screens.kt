package render

import androidx.compose.runtime.Composable
import com.sarthakhp.pockettools.ui.HomeScreen
import com.sarthakhp.pockettools.ui.LogScreen
import com.sarthakhp.pockettools.ui.SettingUi
import com.sarthakhp.pockettools.ui.SettingsScreen
import com.sarthakhp.pockettools.videoshrink.domain.Job
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Question
import com.sarthakhp.pockettools.videoshrink.domain.Video
import com.sarthakhp.pockettools.videoshrink.ui.Dates
import com.sarthakhp.pockettools.videoshrink.ui.FilterUi
import com.sarthakhp.pockettools.videoshrink.ui.FinderScreen
import com.sarthakhp.pockettools.videoshrink.ui.FinderState
import com.sarthakhp.pockettools.videoshrink.ui.HistoryScreen
import com.sarthakhp.pockettools.videoshrink.ui.HistoryState
import com.sarthakhp.pockettools.videoshrink.ui.JobScreen
import com.sarthakhp.pockettools.videoshrink.ui.PresetScreen
import com.sarthakhp.pockettools.videoshrink.ui.PresetState
import com.sarthakhp.pockettools.videoshrink.ui.PreviewScreen
import com.sarthakhp.pockettools.videoshrink.ui.PreviewState
import com.sarthakhp.pockettools.videoshrink.ui.ProgressUi
import com.sarthakhp.pockettools.videoshrink.ui.ShrinkScreen
import com.sarthakhp.pockettools.videoshrink.ui.ShrinkState
import com.sarthakhp.pockettools.videoshrink.ui.jobItem
import com.sarthakhp.pockettools.videoshrink.ui.jobUi

private val dates = Dates { "28 Dec 2026, 20:44" }
private val longName = "VID_20261228204408_birthday_party_at_grandmas_house_final.mp4"

private fun job(state: JobState, thumb: String = "a", question: Question? = null, reason: String? = null) = Job(
    id = state.name,
    source = Video(
        mediaId = 1, path = "/storage/emulated/0/DCIM/Camera/$longName", name = longName,
        sizeBytes = 378_000_000, durationMs = 54_000, width = 3840, height = 2160,
        dateTakenMs = 0, modifiedSeconds = 0, fps = 60f,
    ).let { it.copy(mediaId = thumb.hashCode().toLong()) },
    preset = Preset.Balanced,
    state = state,
    createdMs = 0,
    outputBytes = 56_000_000,
    question = question,
    reason = reason,
)

private fun item(state: JobState, thumb: String) = jobItem(job(state), dates).copy(key = thumb)

val screens: List<Pair<String, @Composable () -> Unit>> = listOf(
    "home" to { HomeScreen(home, {}, {}, {}) },
    "home-12-tools" to {
        HomeScreen(home.copy(tools = List(12) { videoTool.copy(id = "$it") }, highlights = emptyList()), {}, {}, {})
    },
    "shrink-full" to {
        ShrinkScreen(
            ShrinkState(
                "6.2 GB", "saved across 14 videos",
                pause = "The battery is low. Charge the phone.",
                running = ProgressUi(item(JobState.ENCODING, "b"), 0.42f),
                ready = listOf(item(JobState.READY, "a")),
                attention = listOf(item(JobState.NEEDS_ANSWER, "c")),
                suggestions = biggest,
            ),
            {}, {},
        )
    },
    "shrink-empty" to { ShrinkScreen(ShrinkState(), {}, {}) },
    "shrink-permission" to {
        ShrinkScreen(ShrinkState(permission = "Allow access to your videos so the app can find them."), {}, {})
    },
    "preset" to { PresetScreen(preset, {}, {}) },
    "preset-refused" to {
        PresetScreen(preset.copy(refusal = "This is a slow motion video. Those are not supported yet."), {}, {})
    },
    "preset-cloud" to {
        PresetScreen(
            PresetState(error = "This video is not on the phone. In Google Photos tap Download first, then share it again."),
            {}, {},
        )
    },
    "finder" to {
        FinderScreen(
            FinderState(
                filters = listOf(FilterUi("4k", "4K", true), FilterUi("big", "Over 500 MB", false),
                    FilterUi("long", "Over 2 min", false), FilterUi("/c", "Camera", false)),
                months = listOf(FilterUi("Dec 2026", "Dec 2026", false), FilterUi("Aug 2026", "Aug 2026", false)),
                items = biggest,
            ),
            {}, {}, {}, {},
        )
    },
    "preview-making" to { PreviewScreen(PreviewState(making = 0.4f), {}) {} },
    "job-ready" to { JobScreen(jobUi(job(JobState.READY), dates, null).copy(thumbnail = "a"), {}, {}) },
    "job-ask" to {
        JobScreen(
            jobUi(job(JobState.NEEDS_ANSWER, question = Question.ORIGINAL_MISSING), dates, null).copy(thumbnail = "c"),
            {}, {},
        )
    },
    "job-done" to { JobScreen(jobUi(job(JobState.DONE), dates, null).copy(thumbnail = "b"), {}, {}) },
    "history" to {
        HistoryScreen(
            HistoryState("6.2 GB", "saved across 14 videos", listOf(item(JobState.DONE, "a"), item(JobState.FAILED, "b"))),
            {}, {},
        )
    },
    "settings" to {
        SettingsScreen(listOf(SettingUi("w", "Weekly reminder", "Say when big videos pile up.", false)), "0.1", { _, _ -> }, {})
    },
    "log" to { LogScreen("30 Dec 17:02:11  queued VID.mp4 as balanced\n30 Dec 17:02:20  VID.mp4: ENCODING -> READY", {}, {}) },
)
