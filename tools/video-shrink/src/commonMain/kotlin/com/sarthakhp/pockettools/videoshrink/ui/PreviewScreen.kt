package com.sarthakhp.pockettools.videoshrink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.sarthakhp.pockettools.ui.BodyText
import com.sarthakhp.pockettools.ui.EmptyState
import com.sarthakhp.pockettools.ui.PrimaryButton
import com.sarthakhp.pockettools.ui.ProgressBar
import com.sarthakhp.pockettools.ui.ScreenScaffold

data class PreviewState(
    val making: Float? = 0f,
    val error: String? = null,
    val sizes: String = "",
)

/** [player] shows the clips. Holding it swaps to the original, pinching zooms. */
@Composable
fun PreviewScreen(state: PreviewState, onBack: () -> Unit, player: @Composable () -> Unit) {
    ScreenScaffold(
        title = "Preview",
        onBack = onBack,
        scrolls = false,
        bottomBar = { PrimaryButton("Back to quality", onBack) },
    ) {
        when {
            state.error != null -> EmptyState("No preview", state.error)
            state.making != null -> {
                EmptyState("Making a short sample", "Five seconds from the middle of the video.")
                ProgressBar(state.making.takeIf { it > 0f })
            }
            else -> {
                Box(
                    Modifier.weight(1f).fillMaxWidth().background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.fillMaxSize()) { player() } }
                BodyText("Hold to see the original. Pinch to zoom.")
                BodyText(state.sizes, quiet = false)
            }
        }
    }
}
