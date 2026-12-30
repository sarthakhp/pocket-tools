package com.sarthakhp.pockettools.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

data class SettingUi(val id: String, val title: String, val detail: String, val on: Boolean)

@Composable
fun SettingsScreen(settings: List<SettingUi>, version: String, onChange: (String, Boolean) -> Unit, onBack: () -> Unit) {
    ScreenScaffold(title = "Settings", onBack = onBack) {
        settings.forEach { setting ->
            ToggleRow(setting.title, setting.detail, setting.on) { onChange(setting.id, it) }
        }
        ListRow("Privacy", "The app has no internet permission. Nothing leaves the phone.")
        ListRow("Version", version)
    }
}

@Composable
fun LogScreen(text: String, onShare: () -> Unit, onBack: () -> Unit) {
    ScreenScaffold(
        title = "Log",
        onBack = onBack,
        bottomBar = if (text.isBlank()) null else {
            { PrimaryButton("Share log", onShare) }
        },
    ) {
        if (text.isBlank()) {
            EmptyState("Nothing logged", "What the app does will appear here.")
        } else {
            // Newest first, so the latest problem is on screen without scrolling.
            Text(text.lines().asReversed().take(300).joinToString("\n"), style = Pt.type.small, color = Pt.colors.text)
        }
    }
}
