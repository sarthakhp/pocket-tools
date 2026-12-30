package com.sarthakhp.pockettools.videoshrink.ui

import androidx.compose.runtime.Composable
import com.sarthakhp.pockettools.ui.Banner
import com.sarthakhp.pockettools.ui.EmptyState
import com.sarthakhp.pockettools.ui.Hero
import com.sarthakhp.pockettools.ui.MediaCard
import com.sarthakhp.pockettools.ui.MediaItemUi
import com.sarthakhp.pockettools.ui.PrimaryButton
import com.sarthakhp.pockettools.ui.ProgressBar
import com.sarthakhp.pockettools.ui.ScreenScaffold
import com.sarthakhp.pockettools.ui.SecondaryButton
import com.sarthakhp.pockettools.ui.Section

data class ProgressUi(val item: MediaItemUi, val fraction: Float?)

data class ShrinkState(
    val saved: String = "0 MB",
    val savedCaption: String = "saved so far",
    /** Set when the app lacks a permission it cannot work without. */
    val permission: String? = null,
    val pause: String? = null,
    val running: ProgressUi? = null,
    val ready: List<MediaItemUi> = emptyList(),
    val attention: List<MediaItemUi> = emptyList(),
    val waiting: List<MediaItemUi> = emptyList(),
    val suggestions: List<MediaItemUi> = emptyList(),
    val loading: Boolean = false,
)

sealed interface ShrinkEvent {
    data object Allow : ShrinkEvent
    data object Find : ShrinkEvent
    data object History : ShrinkEvent
    data class OpenJob(val key: String) : ShrinkEvent
    data class OpenVideo(val key: String) : ShrinkEvent
    data class ViewVideo(val key: String) : ShrinkEvent
}

/** The tool's home: what is running, what waits for the owner, and what is worth shrinking. */
@Composable
fun ShrinkScreen(state: ShrinkState, onEvent: (ShrinkEvent) -> Unit, onBack: () -> Unit) {
    ScreenScaffold(
        title = "Shrink videos",
        onBack = onBack,
        bottomBar = {
            if (state.permission != null) {
                PrimaryButton("Allow access", { onEvent(ShrinkEvent.Allow) })
            } else {
                PrimaryButton("Find a video", { onEvent(ShrinkEvent.Find) })
                SecondaryButton("History") { onEvent(ShrinkEvent.History) }
            }
        },
    ) {
        if (state.permission != null) {
            EmptyState("One permission needed", state.permission)
            return@ScreenScaffold
        }
        Hero(state.saved, state.savedCaption, accent = true)
        state.pause?.let { Banner(it, warning = true) }
        state.running?.let { running ->
            Section("Shrinking now")
            MediaCard(running.item) { onEvent(ShrinkEvent.OpenJob(running.item.key)) }
            ProgressBar(running.fraction)
        }
        Jobs("Ready to replace", state.ready, onEvent)
        Jobs("Needs you", state.attention, onEvent)
        Jobs("Waiting", state.waiting, onEvent)
        if (state.loading) ProgressBar(null)
        if (state.suggestions.isNotEmpty()) {
            Section("Worth shrinking")
            state.suggestions.forEach { item ->
                MediaCard(item, onView = { onEvent(ShrinkEvent.ViewVideo(item.key)) }) {
                    onEvent(ShrinkEvent.OpenVideo(item.key))
                }
            }
        }
        val nothing = state.running == null && state.ready.isEmpty() && state.attention.isEmpty() &&
            state.waiting.isEmpty() && state.suggestions.isEmpty()
        if (nothing && !state.loading) {
            EmptyState("Nothing to do", "Share a video from Google Photos, or find one here.")
        }
    }
}

@Composable
private fun Jobs(title: String, items: List<MediaItemUi>, onEvent: (ShrinkEvent) -> Unit) {
    if (items.isEmpty()) return
    Section(title)
    items.forEach { item -> MediaCard(item) { onEvent(ShrinkEvent.OpenJob(item.key)) } }
}
