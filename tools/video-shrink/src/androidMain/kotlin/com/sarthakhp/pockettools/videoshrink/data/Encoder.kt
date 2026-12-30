package com.sarthakhp.pockettools.videoshrink.data

import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import java.io.File

/** Behind an interface so per-video tuning or another codec can be added without touching the queue. */
interface Encoder {
    /** @param clipsMs encode only these parts, joined in order, for previews. */
    suspend fun encode(
        video: Video,
        preset: Preset,
        output: File,
        clipsMs: List<LongRange> = emptyList(),
        onProgress: (Float) -> Unit = {},
    )
}
