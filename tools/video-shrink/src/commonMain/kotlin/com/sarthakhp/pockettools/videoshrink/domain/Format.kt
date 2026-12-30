package com.sarthakhp.pockettools.videoshrink.domain

fun formatSize(bytes: Long): String {
    val mb = bytes / 1_000_000.0
    return when {
        mb >= 1000 -> "${oneDecimal(mb / 1000)} GB"
        mb >= 10 -> "${mb.toLong()} MB"
        else -> "${oneDecimal(mb)} MB"
    }
}

private fun oneDecimal(value: Double): String {
    val tenths = (value * 10 + 0.5).toLong()
    return "${tenths / 10}.${tenths % 10}"
}

fun formatDuration(ms: Long): String {
    val total = (ms + 500) / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = (total % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}

/** A rough time in words, never more precise than it can be. */
fun formatAbout(ms: Long): String {
    val seconds = ms / 1000
    return when {
        seconds < 50 -> "less than a minute"
        seconds < 3600 -> "about ${(seconds + 30) / 60} min"
        else -> "about ${seconds / 3600} h ${seconds % 3600 / 60} min"
    }
}

fun formatResolution(shortSide: Int): String = if (shortSide >= 2000) "4K" else "${shortSide}p"
