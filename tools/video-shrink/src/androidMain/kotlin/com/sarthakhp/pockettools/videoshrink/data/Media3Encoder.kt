package com.sarthakhp.pockettools.videoshrink.data

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.sarthakhp.pockettools.videoshrink.domain.Preset
import com.sarthakhp.pockettools.videoshrink.domain.Video
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/** Hardware HEVC through Media3 Transformer. Audio and file metadata are carried over by default. */
class Media3Encoder(private val context: Context) : Encoder {
    override suspend fun encode(
        video: Video,
        preset: Preset,
        output: File,
        clipsMs: List<LongRange>,
        onProgress: (Float) -> Unit,
    ) = withContext(Dispatchers.Main) {
        val done = CompletableDeferred<Unit>()
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H265)
            .setEncoderFactory(
                DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder().setBitrate(preset.bitrateFor(video)).build(),
                    )
                    .build(),
            )
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    done.complete(Unit)
                }

                override fun onError(composition: Composition, result: ExportResult, exception: ExportException) {
                    done.completeExceptionally(exception)
                }
            })
            .build()
        if (clipsMs.isEmpty()) {
            transformer.start(item(video, preset, null), output.path)
        } else {
            val pieces = clipsMs.map { item(video, preset, it) }
            val sequence = EditedMediaItemSequence.Builder(pieces).build()
            transformer.start(Composition.Builder(sequence).build(), output.path)
        }
        try {
            val progress = ProgressHolder()
            while (!done.isCompleted) {
                if (transformer.getProgress(progress) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(progress.progress / 100f)
                }
                delay(500)
            }
            done.await()
        } finally {
            if (!done.isCompleted) transformer.cancel()
        }
    }

    private fun item(video: Video, preset: Preset, clipMs: LongRange?): EditedMediaItem {
        val media = MediaItem.Builder().setUri(Uri.fromFile(File(video.path)))
        if (clipMs != null) {
            media.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clipMs.first)
                    .setEndPositionMs(clipMs.last)
                    .build(),
            )
        }
        val target = preset.outputShortSide(video)
        val effects = if (target < video.shortSide) listOf(Presentation.createForShortSide(target)) else emptyList()
        return EditedMediaItem.Builder(media.build()).setEffects(Effects(emptyList(), effects)).build()
    }
}
