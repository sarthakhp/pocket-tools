package com.sarthakhp.pockettools.videoshrink.ui

import androidx.compose.runtime.Composable
import com.sarthakhp.pockettools.ui.EmptyState
import com.sarthakhp.pockettools.ui.Hero
import com.sarthakhp.pockettools.ui.MediaCard
import com.sarthakhp.pockettools.ui.MediaItemUi
import com.sarthakhp.pockettools.ui.ScreenScaffold

data class HistoryState(
    val saved: String = "0 MB",
    val savedCaption: String = "",
    val items: List<MediaItemUi> = emptyList(),
)

@Composable
fun HistoryScreen(state: HistoryState, onOpen: (String) -> Unit, onBack: () -> Unit) {
    ScreenScaffold(title = "History", onBack = onBack) {
        if (state.items.isEmpty()) {
            EmptyState("No history yet", "Videos you shrink will be listed here.")
        } else {
            Hero(state.saved, state.savedCaption)
            state.items.forEach { item -> MediaCard(item) { onOpen(item.key) } }
        }
    }
}
