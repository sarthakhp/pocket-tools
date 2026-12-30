package com.sarthakhp.pockettools.videoshrink.ui

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sarthakhp.pockettools.ui.Banner
import com.sarthakhp.pockettools.ui.BodyText
import com.sarthakhp.pockettools.ui.Chip
import com.sarthakhp.pockettools.ui.ChipRow
import com.sarthakhp.pockettools.ui.EmptyState
import com.sarthakhp.pockettools.ui.Hero
import com.sarthakhp.pockettools.ui.OptionCard
import com.sarthakhp.pockettools.ui.PrimaryButton
import com.sarthakhp.pockettools.ui.ProgressBar
import com.sarthakhp.pockettools.ui.ScreenScaffold
import com.sarthakhp.pockettools.ui.SecondaryButton
import com.sarthakhp.pockettools.ui.Section
import com.sarthakhp.pockettools.ui.Thumbnail
import com.sarthakhp.pockettools.videoshrink.domain.formatResolution

data class PresetOptionUi(
    val id: String,
    val title: String,
    val detail: String,
    val size: String,
    val saving: String,
)

data class CustomUi(val shortSide: Int, val megabits: Int, val sides: List<Int>, val rates: List<Int>)

data class PresetState(
    val loading: String? = null,
    val error: String? = null,
    val thumbnail: String = "",
    val name: String = "",
    val facts: String = "",
    val originalSize: String = "",
    val options: List<PresetOptionUi> = emptyList(),
    val selected: String = "",
    val custom: CustomUi? = null,
    /** Why this video cannot be shrunk. */
    val refusal: String? = null,
    /** Shown when the chosen option cannot be used. */
    val hint: String? = null,
    val time: String? = null,
)

sealed interface PresetEvent {
    data class Select(val id: String) : PresetEvent
    data class Custom(val shortSide: Int, val megabits: Int) : PresetEvent
    data object Shrink : PresetEvent
    data object Preview : PresetEvent
    data object View : PresetEvent
}

@Composable
fun PresetScreen(state: PresetState, onEvent: (PresetEvent) -> Unit, onBack: () -> Unit) {
    val ready = state.loading == null && state.error == null
    val canShrink = ready && state.refusal == null
    ScreenScaffold(
        title = "Shrink video",
        onBack = onBack,
        bottomBar = if (!canShrink) null else {
            {
                PrimaryButton("Shrink video", { onEvent(PresetEvent.Shrink) }, enabled = state.hint == null)
                SecondaryButton("Preview quality") { onEvent(PresetEvent.Preview) }
            }
        },
    ) {
        when {
            state.loading != null -> {
                EmptyState(state.loading, "This can take a moment.")
                ProgressBar(null)
            }
            state.error != null -> EmptyState("Can't use this video", state.error)
            else -> Details(state, onEvent)
        }
    }
}

@Composable
private fun Details(state: PresetState, onEvent: (PresetEvent) -> Unit) {
    Thumbnail(state.thumbnail, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
    Hero(state.originalSize, "${state.name}\n${state.facts}")
    if (state.refusal != null) {
        Banner(state.refusal, warning = true)
        return
    }
    Section("Quality")
    state.options.forEach { option ->
        OptionCard(option.title, option.detail, option.size, option.saving, option.id == state.selected) {
            onEvent(PresetEvent.Select(option.id))
        }
    }
    val custom = state.custom
    if (custom != null && state.selected == "custom") {
        Section("Resolution")
        ChipRow {
            custom.sides.forEach { side ->
                Chip(formatResolution(side), side == custom.shortSide) { onEvent(PresetEvent.Custom(side, custom.megabits)) }
            }
        }
        Section("Megabits per second")
        ChipRow {
            custom.rates.forEach { rate ->
                Chip("$rate", rate == custom.megabits) { onEvent(PresetEvent.Custom(custom.shortSide, rate)) }
            }
        }
    }
    SecondaryButton("View in Google Photos") { onEvent(PresetEvent.View) }
    state.hint?.let { Banner(it, warning = true) }
    state.time?.let { BodyText(it, quiet = false) }
    BodyText("Sizes are estimates. Your original stays until you delete it yourself.")
}
