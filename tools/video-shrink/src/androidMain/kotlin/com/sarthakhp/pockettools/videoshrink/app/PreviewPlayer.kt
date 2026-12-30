package com.sarthakhp.pockettools.videoshrink.app

import android.view.TextureView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.sarthakhp.pockettools.ui.Pt
import com.sarthakhp.pockettools.ui.Space
import java.io.File

/** Two players running together. Holding shows the original in the same spot and zoom. */
@Composable
fun PreviewPlayer(original: String, clips: List<LongRange>, sample: File) {
    val context = LocalContext.current
    var showOriginal by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var ratio by remember { mutableFloatStateOf(9f / 16f) }
    var piece by remember { mutableIntStateOf(0) }
    val players = remember(sample) {
        val source = clips.map { clip ->
            MediaItem.Builder().setUri(android.net.Uri.fromFile(File(original))).setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.first)
                    .setEndPositionMs(clip.last)
                    .build(),
            ).build()
        }
        listOf(source, listOf(MediaItem.fromUri(android.net.Uri.fromFile(sample)))).mapIndexed { index, items ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItems(items)
                repeatMode = Player.REPEAT_MODE_ALL
                volume = if (index == 0) 0f else 1f
                prepare()
                play()
            }
        }
    }
    DisposableEffect(players) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(size: VideoSize) {
                if (size.height > 0) ratio = size.width.toFloat() / size.height
            }

            // The sample loops first; keep the original in step with it.
            override fun onPositionDiscontinuity(
                old: Player.PositionInfo,
                new: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) players[0].seekTo(0, 0)
            }
        }
        players[1].addListener(listener)
        players[0].addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                piece = players[0].currentMediaItemIndex
            }
        })
        onDispose { players.forEach { it.release() } }
    }
    Box(
        Modifier.fillMaxSize().clipToBounds()
            .pointerInput(Unit) {
                detectTransformGestures { _, move, change, _ ->
                    zoom = (zoom * change).coerceIn(1f, 6f)
                    pan = if (zoom == 1f) Offset.Zero else pan + move
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = { showOriginal = true },
                    onPress = {
                        tryAwaitRelease()
                        showOriginal = false
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.aspectRatio(ratio).graphicsLayer(
                scaleX = zoom, scaleY = zoom, translationX = pan.x, translationY = pan.y,
            ),
        ) {
            players.forEachIndexed { index, player ->
                val visible = (index == 0) == showOriginal
                AndroidView(
                    factory = { TextureView(it).also(player::setVideoTextureView) },
                    modifier = Modifier.fillMaxSize().alpha(if (visible) 1f else 0f),
                )
            }
        }
        Text(
            listOfNotNull(
                if (showOriginal) "Original" else "Small copy",
                listOf("start", "middle", "end").getOrNull(piece)?.takeIf { clips.size > 1 },
            ).joinToString(" · "),
            Modifier.align(Alignment.TopStart).padding(Space.m),
            style = Pt.type.label,
            color = Color.White,
        )
    }
}
