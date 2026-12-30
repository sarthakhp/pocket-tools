package com.sarthakhp.pockettools.videoshrink.domain

/** What could be learned about a shared video. */
data class SharedHint(
    val mediaId: Long? = null,
    val name: String? = null,
    val sizeBytes: Long? = null,
    val dateTakenMs: Long? = null,
)

private val embeddedMediaId = Regex("content://media/external(?:_primary)?/video/media/(\\d+)")

/** Google Photos embeds the MediaStore URI in the URI it shares. */
fun mediaIdIn(decodedUri: String): Long? = embeddedMediaId.find(decodedUri)?.groupValues?.get(1)?.toLongOrNull()

/** Local files that can be the shared video. Several results mean the owner must pick. */
fun match(hint: SharedHint, videos: List<Video>): List<Video> {
    videos.firstOrNull { it.mediaId == hint.mediaId && (hint.sizeBytes == null || it.sizeBytes == hint.sizeBytes) }
        ?.let { return listOf(it) }
    val bySize = videos.filter { it.sizeBytes == hint.sizeBytes }
    val byName = bySize.filter { it.name == hint.name }
    if (byName.isNotEmpty()) return byName
    return bySize.filter { hint.dateTakenMs != null && it.dateTakenMs / 1000 == hint.dateTakenMs / 1000 }
}
