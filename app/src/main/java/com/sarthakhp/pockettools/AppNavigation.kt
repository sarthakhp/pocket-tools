package com.sarthakhp.pockettools

import com.sarthakhp.pockettools.videoshrink.domain.Learned
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sarthakhp.pockettools.ui.HomeScreen
import com.sarthakhp.pockettools.ui.HomeState
import com.sarthakhp.pockettools.ui.LogScreen
import com.sarthakhp.pockettools.ui.SettingUi
import com.sarthakhp.pockettools.ui.SettingsScreen
import com.sarthakhp.pockettools.videoshrink.app.ShrinkViewModel
import com.sarthakhp.pockettools.videoshrink.app.VideoShrinkTool
import com.sarthakhp.pockettools.videoshrink.app.phoneDates
import com.sarthakhp.pockettools.videoshrink.domain.JobState
import com.sarthakhp.pockettools.videoshrink.domain.suggestions
import com.sarthakhp.pockettools.videoshrink.ui.savedText
import com.sarthakhp.pockettools.videoshrink.ui.thumbnailKey
import com.sarthakhp.pockettools.videoshrink.ui.videoItem

sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data object Log : Screen
    data class Tool(val id: String) : Screen
}

@Composable
fun AppNavigation(screen: Screen, shrink: ShrinkViewModel, go: (Screen) -> Unit) {
    val home = { go(Screen.Home) }
    if (screen is Screen.Settings || screen is Screen.Log) BackHandler(onBack = home)
    when (screen) {
        Screen.Home -> Home(shrink, go)
        is Screen.Tool -> VideoShrinkTool(shrink, onExit = home)
        Screen.Settings -> {
            var weekly by remember { mutableStateOf(shrink.graph.settings.weeklySuggestion) }
            SettingsScreen(
                listOf(SettingUi("weekly", "Weekly reminder", "Say when big videos pile up.", weekly)),
                version = "0.1",
                onChange = { _, on ->
                    weekly = on
                    shrink.graph.settings.weeklySuggestion = on
                },
                onBack = home,
            )
        }
        Screen.Log -> {
            val context = LocalContext.current
            val text = remember { shrink.graph.log.read() }
            LogScreen(text, onBack = home, onShare = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, "Share log"))
            })
        }
    }
}

@Composable
private fun Home(shrink: ShrinkViewModel, go: (Screen) -> Unit) {
    val context = LocalContext.current
    val jobs by shrink.graph.repository.jobs.collectAsState()
    val (saved, caption) = savedText(jobs)
    val ready = jobs.count { it.state == JobState.READY }
    val taken = jobs.filter { it.active || it.state == JobState.DONE }.map { it.source.path }.toSet()
    val top = suggestions(shrink.videos, taken).take(3)
    val status = when {
        ready == 1 -> "1 video ready to replace"
        ready > 1 -> "$ready videos ready to replace"
        else -> null
    }
    HomeScreen(
        HomeState(saved, caption, Tools.all.map { it.copy(status = status) }, "Biggest videos",
            top.map { videoItem(it, phoneDates, Learned(jobs)) }),
        onTool = { id ->
            shrink.home()
            go(Screen.Tool(id))
        },
        onSettings = { go(Screen.Settings) },
        onLog = { go(Screen.Log) },
        onView = { key ->
            val video = shrink.videos.firstOrNull { it.thumbnailKey == key }
            video?.let { shrink.photosIntent(it.path) }?.let { runCatching { context.startActivity(it) } }
        },
        onHighlight = { key ->
            shrink.videos.firstOrNull { it.thumbnailKey == key }?.let {
                shrink.home()
                shrink.choose(it)
                go(Screen.Tool(Tools.VIDEO_SHRINK))
            }
        },
    )
}
