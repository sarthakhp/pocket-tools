package com.sarthakhp.pockettools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import com.sarthakhp.pockettools.ui.ToolCardUi

/** The registry: a new tool adds one entry here and one branch in [AppNavigation]. */
object Tools {
    const val VIDEO_SHRINK = "video-shrink"

    val all = listOf(
        ToolCardUi(
            VIDEO_SHRINK,
            "Shrink videos",
            "Make big videos small and keep their date and place.",
            Icons.Filled.PlayArrow,
        ),
    )
}
