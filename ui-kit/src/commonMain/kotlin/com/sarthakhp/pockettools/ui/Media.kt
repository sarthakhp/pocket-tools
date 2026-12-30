package com.sarthakhp.pockettools.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Supplies thumbnails. The phone reads them from MediaStore, the Mac renderer from files. */
fun interface Thumbnails {
    suspend fun load(key: String): ImageBitmap?
}

val LocalThumbnails = staticCompositionLocalOf { Thumbnails { null } }

@Composable
fun Thumbnail(key: String, modifier: Modifier = Modifier) {
    val loader = LocalThumbnails.current
    val image by produceState<ImageBitmap?>(null, key) { value = loader.load(key) }
    Box(modifier.clip(RoundedCornerShape(Pt.shapes.thumb)).background(Pt.colors.surfaceHigh)) {
        image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

data class MediaItemUi(
    val key: String,
    val title: String,
    val detail: String,
    val value: String,
    val note: String = "",
)

/** A video: a large card in the Gallery direction, a compact row in the Ledger direction. */
@Composable
fun MediaCard(item: MediaItemUi, onView: (() -> Unit)? = null, onClick: () -> Unit) {
    when (Pt.direction) {
        Direction.GALLERY -> Column(
            Modifier.fillMaxWidth().clickable(onClick = onClick),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Box {
                Thumbnail(item.key, Modifier.fillMaxWidth().aspectRatio(16f / 10f))
                if (onView != null) {
                    ViewInPhotos(Modifier.align(Alignment.TopEnd), onView)
                }
                Text(
                    item.value,
                    Modifier.align(Alignment.BottomEnd).padding(Space.m)
                        .clip(RoundedCornerShape(Pt.shapes.chip))
                        .background(Color(0xB3000000)).padding(horizontal = Space.m, vertical = Space.xs),
                    style = Pt.type.label,
                    color = Color.White,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Column(Modifier.weight(1f)) { MediaText(item) }
                Text(item.note, style = Pt.type.label, color = Pt.colors.accent)
            }
        }
        Direction.LEDGER -> Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick),
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Thumbnail(item.key, Modifier.size(64.dp))
            Column(Modifier.weight(1f)) {
                MediaText(item)
                if (onView != null) ViewInPhotos(Modifier, onView)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(item.value, style = Pt.type.heading, color = Pt.colors.text)
                Text(item.note, style = Pt.type.small, color = Pt.colors.accent)
            }
        }
    }
}

/** A pill with a full-size touch area around it. */
@Composable
private fun ViewInPhotos(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clickable(onClickLabel = "View in Google Photos", onClick = onClick)
            .heightIn(min = Space.touch).padding(Space.s),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "View in Photos",
            Modifier.clip(RoundedCornerShape(Pt.shapes.chip)).background(Color(0xB3000000))
                .padding(horizontal = Space.m, vertical = Space.xs),
            style = Pt.type.small,
            color = Color.White,
        )
    }
}

@Composable
private fun MediaText(item: MediaItemUi) {
    Text(item.title, style = Pt.type.body, color = Pt.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(item.detail, style = Pt.type.small, color = Pt.colors.textQuiet, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
