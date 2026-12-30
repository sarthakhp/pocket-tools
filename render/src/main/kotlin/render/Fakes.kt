package render

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import com.sarthakhp.pockettools.ui.HomeState
import com.sarthakhp.pockettools.ui.MediaItemUi
import com.sarthakhp.pockettools.ui.ToolCardUi
import com.sarthakhp.pockettools.videoshrink.ui.CustomUi
import com.sarthakhp.pockettools.videoshrink.ui.PresetOptionUi
import com.sarthakhp.pockettools.videoshrink.ui.PresetState

val videoTool = ToolCardUi(
    "video",
    "Shrink videos",
    "Make big videos small without losing their date or place.",
    Icons.Filled.PlayArrow,
    "2 videos ready to replace",
)

val biggest = listOf(
    MediaItemUi("a", "28 Dec 2026, 20:44", "4K · 0:54", "378 MB", "save 322 MB"),
    MediaItemUi("b", "14 Aug 2026, 18:02", "4K · 0:41", "291 MB", "save 248 MB"),
    MediaItemUi("c", "2 Mar 2026, 09:15", "4K · 0:33", "236 MB", "save 201 MB"),
)

val home = HomeState("6.2 GB", "saved across 14 videos", listOf(videoTool), "Biggest videos", biggest)

val preset = PresetState(
    thumbnail = "a",
    name = "VID20261228204408.mp4",
    facts = "28 Dec 2026 · 4K · 60 fps · 0:54",
    originalSize = "378 MB",
    options = listOf(
        PresetOptionUi("keep4k", "Keep 4K", "Same sharpness, lighter file", "136 MB", "saves 64%"),
        PresetOptionUi("balanced", "Balanced", "1080p, good on any screen", "56 MB", "saves 85%"),
        PresetOptionUi("small", "Small", "1080p, softer in busy scenes", "29 MB", "saves 92%"),
        PresetOptionUi("tiny", "Tiny", "720p, for memories only", "15 MB", "saves 96%"),
        PresetOptionUi("custom", "Custom", "Choose resolution and bitrate", "56 MB", "saves 85%"),
    ),
    selected = "balanced",
    custom = CustomUi(1080, 8, listOf(2160, 1440, 1080, 720), listOf(2, 4, 8, 12, 20)),
)
