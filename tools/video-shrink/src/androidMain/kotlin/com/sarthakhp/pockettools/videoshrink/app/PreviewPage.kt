package com.sarthakhp.pockettools.videoshrink.app

import com.sarthakhp.pockettools.videoshrink.domain.previewClips
import com.sarthakhp.pockettools.videoshrink.domain.Learned
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import com.sarthakhp.pockettools.videoshrink.domain.formatSize
import com.sarthakhp.pockettools.videoshrink.ui.PreviewScreen
import com.sarthakhp.pockettools.videoshrink.ui.PreviewState
import kotlinx.coroutines.CancellationException
import java.io.File

@Composable
fun PreviewPage(model: ShrinkViewModel, video: Video, preset: Preset, onBack: () -> Unit) {
    val sample = File(LocalContext.current.cacheDir, "preview.mp4")
    val clips = remember(video) { previewClips(video.durationMs) }
    var progress by remember { mutableStateOf(0f) }
    val result by produceState<Result<Unit>?>(null, video, preset) {
        value = try {
            sample.delete()
            model.graph.encoder.encode(video, preset, sample, clips) { progress = it }
            Result.success(Unit)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            model.graph.log.add("preview failed", error)
            Result.failure(error)
        }
    }
    val sizes = "${formatSize(video.sizeBytes)} becomes about ${formatSize(Learned(model.graph.repository.jobs.value).bytes(video, preset))}."
    val state = when {
        result == null -> PreviewState(making = progress)
        result?.isFailure == true -> PreviewState(making = null, error = "The sample could not be made.")
        else -> PreviewState(making = null, sizes = sizes)
    }
    PreviewScreen(state, onBack) { PreviewPlayer(video.path, clips, sample) }
}
