package com.sarthakhp.pockettools.videoshrink.app

import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video

/** Where the owner is inside the tool. */
sealed interface Page {
    data object Main : Page
    data object Finder : Page
    data object Shared : Page
    data object History : Page
    data class Choose(val video: Video) : Page
    data class Preview(val video: Video, val preset: Preset) : Page
    data class Detail(val jobId: String) : Page

    /** A share is still being matched, or could not be. */
    data class Share(val error: String? = null) : Page
}
