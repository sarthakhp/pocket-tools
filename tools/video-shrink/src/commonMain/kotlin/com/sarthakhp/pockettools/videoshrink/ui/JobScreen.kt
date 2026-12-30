package com.sarthakhp.pockettools.videoshrink.ui

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.sarthakhp.pockettools.ui.Banner
import com.sarthakhp.pockettools.ui.BodyText
import com.sarthakhp.pockettools.ui.BottomSheet
import com.sarthakhp.pockettools.ui.Hero
import com.sarthakhp.pockettools.ui.ListRow
import com.sarthakhp.pockettools.ui.PrimaryButton
import com.sarthakhp.pockettools.ui.ProgressBar
import com.sarthakhp.pockettools.ui.ScreenScaffold
import com.sarthakhp.pockettools.ui.SecondaryButton
import com.sarthakhp.pockettools.ui.Section
import com.sarthakhp.pockettools.ui.Thumbnail

data class ActionUi(
    val id: String,
    val label: String,
    /** Ask before doing it, with this warning. */
    val confirm: String? = null,
)

data class JobUi(
    val thumbnail: String,
    val headline: String,
    val caption: String,
    val banner: String? = null,
    val warning: Boolean = false,
    val progress: Float? = null,
    val busy: Boolean = false,
    val losses: List<String> = emptyList(),
    val facts: List<Pair<String, String>> = emptyList(),
    val primary: ActionUi? = null,
    val secondary: List<ActionUi> = emptyList(),
)

@Composable
fun JobScreen(state: JobUi, onAction: (String) -> Unit, onBack: () -> Unit) {
    var asking by remember { mutableStateOf<ActionUi?>(null) }
    val run: (ActionUi) -> Unit = { if (it.confirm == null) onAction(it.id) else asking = it }
    ScreenScaffold(
        onBack = onBack,
        bottomBar = {
            state.primary?.let { action -> PrimaryButton(action.label, { run(action) }) }
            state.secondary.forEach { action -> SecondaryButton(action.label) { run(action) } }
        },
    ) {
        Thumbnail(state.thumbnail, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        Hero(state.headline, state.caption)
        if (state.busy) ProgressBar(state.progress)
        state.banner?.let { Banner(it, warning = state.warning) }
        if (state.losses.isNotEmpty()) {
            Section("What the small video will not keep")
            state.losses.forEach { BodyText(it) }
        }
        if (state.facts.isNotEmpty()) {
            Section("Details")
            state.facts.forEach { (name, value) -> ListRow(name, detail = value) }
        }
    }
    asking?.let { action ->
        BottomSheet(action.label, { asking = null }) {
            BodyText(action.confirm.orEmpty(), quiet = false)
            PrimaryButton(action.label, {
                asking = null
                onAction(action.id)
            })
            SecondaryButton("Keep things as they are") { asking = null }
        }
    }
}
