package com.sarthakhp.pockettools.videoshrink.domain

private const val PIECE_MS = 4_000L

/** Short pieces from the start, middle and end. A very short video is shown whole. */
fun previewClips(durationMs: Long): List<LongRange> =
    if (durationMs <= PIECE_MS * 3) {
        listOf(0L..durationMs)
    } else {
        listOf(0L, (durationMs - PIECE_MS) / 2, durationMs - PIECE_MS).map { it..it + PIECE_MS }
    }
