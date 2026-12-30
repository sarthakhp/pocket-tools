package render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import com.sarthakhp.pockettools.ui.Direction
import com.sarthakhp.pockettools.ui.LocalThumbnails
import com.sarthakhp.pockettools.ui.PocketTheme
import com.sarthakhp.pockettools.ui.Thumbnails
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File

/** The phone is 1264x2780 px at density 3.5, about 361 x 794 dp. */
private const val DENSITY = 3.5f
private const val WIDTH = 1264
private const val HEIGHT = 2780

private val thumbnails = Thumbnails { key ->
    File("renders/thumbs/$key.jpg").takeIf { it.exists() }?.let { load(it) }
}

private fun load(file: File): ImageBitmap = Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap()

fun shot(
    name: String,
    direction: Direction,
    dark: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val scene = ImageComposeScene(WIDTH, HEIGHT, Density(DENSITY, fontScale)) {
        CompositionLocalProvider(LocalThumbnails provides thumbnails) { PocketTheme(direction, dark, content) }
    }
    try {
        // Fonts and thumbnails load asynchronously, so give them a few frames.
        var frame = scene.render(0)
        repeat(20) {
            Thread.sleep(25)
            frame = scene.render(it * 100_000_000L)
        }
        val file = File("renders/$name.png").apply { parentFile.mkdirs() }
        file.writeBytes(frame.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    } finally {
        scene.close()
    }
}
