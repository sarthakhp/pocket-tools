package com.sarthakhp.pockettools.videoshrink.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sarthakhp.pockettools.ui.Chip
import com.sarthakhp.pockettools.ui.ChipRow
import com.sarthakhp.pockettools.ui.EmptyState
import com.sarthakhp.pockettools.ui.MediaCard
import com.sarthakhp.pockettools.ui.MediaItemUi
import com.sarthakhp.pockettools.ui.ProgressBar
import com.sarthakhp.pockettools.ui.ScreenScaffold
import com.sarthakhp.pockettools.ui.Space

data class FilterUi(val id: String, val label: String, val selected: Boolean)

data class FinderState(
    val title: String = "Find a video",
    val loading: Boolean = false,
    val filters: List<FilterUi> = emptyList(),
    val months: List<FilterUi> = emptyList(),
    val items: List<MediaItemUi> = emptyList(),
)

@Composable
fun FinderScreen(
    state: FinderState,
    onFilter: (String) -> Unit,
    onMonth: (String) -> Unit,
    onPick: (String) -> Unit,
    onBack: () -> Unit,
    onView: (String) -> Unit = {},
) {
    ScreenScaffold(title = state.title, onBack = onBack, scrolls = false) {
        if (state.filters.isNotEmpty()) {
            ChipRow { state.filters.forEach { Chip(it.label, it.selected) { onFilter(it.id) } } }
        }
        if (state.months.isNotEmpty()) {
            ChipRow { state.months.forEach { Chip(it.label, it.selected) { onMonth(it.id) } } }
        }
        when {
            state.loading -> ProgressBar(null)
            state.items.isEmpty() -> EmptyState("No videos here", "Try removing a filter or picking another month.")
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = Space.l),
                verticalArrangement = Arrangement.spacedBy(Space.l),
            ) {
                items(state.items, key = { it.key }) { item -> MediaCard(item, onView = { onView(item.key) }) { onPick(item.key) } }
            }
        }
    }
}
