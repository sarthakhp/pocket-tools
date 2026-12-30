package com.sarthakhp.pockettools.videoshrink.app

import com.sarthakhp.pockettools.videoshrink.domain.Learned
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import com.sarthakhp.pockettools.videoshrink.domain.estimateBytes
import com.sarthakhp.pockettools.videoshrink.ui.FilterUi
import com.sarthakhp.pockettools.videoshrink.ui.FinderState
import com.sarthakhp.pockettools.videoshrink.ui.videoItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val sizeFilters = listOf<Triple<String, String, (Video) -> Boolean>>(
    Triple("4k", "4K") { it.shortSide >= 2000 },
    Triple("big", "Over 500 MB") { it.sizeBytes > 500_000_000 },
    Triple("long", "Over 2 min") { it.durationMs > 120_000 },
)

private fun monthOf(video: Video) = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(video.dateTakenMs))

data class Filters(val active: Set<String> = emptySet(), val month: String? = null) {
    fun toggle(id: String) = copy(active = if (id in active) active - id else active + id)

    fun pickMonth(id: String) = copy(month = if (month == id) null else id)
}

/** Videos ordered by how much space shrinking would free, narrowed by the chosen chips. */
fun finderState(videos: List<Video>, filters: Filters, learned: Learned): FinderState {
    val folders = videos.groupBy { it.folder }.entries
        .sortedByDescending { entry -> entry.value.sumOf { it.sizeBytes } }
        .take(4)
        .map { it.key }
    val chosenFolders = filters.active.filter { it.startsWith("/") }
    val matching = videos.filter { video ->
        sizeFilters.all { (id, _, test) -> id !in filters.active || test(video) } &&
            (chosenFolders.isEmpty() || video.folder in chosenFolders)
    }
    val months = matching.sortedByDescending { it.dateTakenMs }.map(::monthOf).distinct()
    val shown = matching
        .filter { filters.month == null || monthOf(it) == filters.month }
        .sortedByDescending { it.sizeBytes - estimateBytes(it, Preset.Balanced) }
    val chips = sizeFilters.map { (id, label, _) -> FilterUi(id, label, id in filters.active) } +
        folders.map { FilterUi(it, it.substringAfterLast('/'), it in filters.active) }
    return FinderState(
        filters = chips,
        months = months.map { FilterUi(it, it, it == filters.month) },
        items = shown.map { videoItem(it, phoneDates, learned) },
    )
}
