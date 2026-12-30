package com.sarthakhp.pockettools.videoshrink.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import com.sarthakhp.pockettools.videoshrink.domain.estimateBytes
import com.sarthakhp.pockettools.videoshrink.domain.formatSize
import com.sarthakhp.pockettools.videoshrink.ui.PreviewScreen
import com.sarthakhp.pockettools.videoshrink.ui.PreviewState
import kotlinx.coroutines.CancellationException
import java.io.File

private const val SAMPLE_MS = 5_000L

@Composable
fun PreviewPage(model: ShrinkViewModel, video: Video, preset: Preset, onBack: () -> Unit) {
    val sample = File(LocalContext.current.cacheDir, "preview.mp4")
    val start = maxOf(0, video.durationMs / 2 - SAMPLE_MS / 2)
    val clip = remember(video) { start..minOf(video.durationMs, start + SAMPLE_MS) }
    var progress by remember { mutableStateOf(0f) }
    val result by produceState<Result<Unit>?>(null, video, preset) {
        value = try {
            sample.delete()
            model.graph.encoder.encode(video, preset, sample, clip) { progress = it }
            Result.success(Unit)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            model.graph.log.add("preview failed", error)
            Result.failure(error)
        }
    }
    val sizes = "${formatSize(video.sizeBytes)} becomes about ${formatSize(estimateBytes(video, preset))}."
    val state = when {
        result == null -> PreviewState(making = progress)
        result?.isFailure == true -> PreviewState(making = null, error = "The sample could not be made.")
        else -> PreviewState(making = null, sizes = sizes)
    }
    PreviewScreen(state, onBack) { PreviewPlayer(video.path, clip, sample) }
}
