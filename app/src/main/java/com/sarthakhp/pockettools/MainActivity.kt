package com.sarthakhp.pockettools

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sarthakhp.pockettools.ui.Direction
import com.sarthakhp.pockettools.ui.LocalThumbnails
import com.sarthakhp.pockettools.ui.PocketTheme
import com.sarthakhp.pockettools.videoshrink.app.ShrinkViewModel
import com.sarthakhp.pockettools.videoshrink.app.phoneThumbnails
import com.sarthakhp.pockettools.videoshrink.run.DetectWorker
import com.sarthakhp.pockettools.videoshrink.run.SuggestWorker

class MainActivity : ComponentActivity() {
    private val shrink: ShrinkViewModel by viewModels()
    private var screen by mutableStateOf<Screen>(Screen.Home)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DetectWorker.schedule(this)
        SuggestWorker.schedule(this)
        if (savedInstanceState == null) receive(intent)
        setContent {
            val thumbnails = remember { phoneThumbnails(applicationContext, shrink.graph.library) }
            CompositionLocalProvider(LocalThumbnails provides thumbnails) {
                PocketTheme(Direction.GALLERY) { AppNavigation(screen, shrink) { screen = it } }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    override fun onResume() {
        super.onResume()
        shrink.refresh()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        shrink.refresh()
    }

    /** Read the shared addresses now: the permission to open them ends with this activity. */
    private fun receive(intent: Intent) {
        val uris = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return
        }
        if (uris.isEmpty()) return
        screen = Screen.Tool(Tools.VIDEO_SHRINK)
        shrink.share(uris)
    }
}
