package com.sarthakhp.pockettools.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector

data class ToolCardUi(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val status: String? = null,
)

data class HomeState(
    val saved: String,
    val savedCaption: String,
    val tools: List<ToolCardUi>,
    val highlightsTitle: String = "",
    val highlights: List<MediaItemUi> = emptyList(),
)

@Composable
fun HomeScreen(
    state: HomeState,
    onTool: (String) -> Unit,
    onSettings: () -> Unit,
    onLog: () -> Unit,
    onHighlight: (String) -> Unit = {},
    onView: (String) -> Unit = {},
) {
    ScreenScaffold(
        title = "Pocket Tools",
        actions = {
            BarIcon(Icons.AutoMirrored.Filled.List, "Log", onLog)
            BarIcon(Icons.Filled.Settings, "Settings", onSettings)
        },
    ) {
        Hero(state.saved, state.savedCaption, accent = true)
        state.tools.forEach { tool -> ToolCard(tool) { onTool(tool.id) } }
        if (state.highlights.isNotEmpty()) {
            Section(state.highlightsTitle)
            state.highlights.forEach { item -> MediaCard(item, onView = { onView(item.key) }) { onHighlight(item.key) } }
        }
    }
}

@Composable
private fun ToolCard(tool: ToolCardUi, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Pt.shapes.card))
            .background(Pt.colors.surface).clickable(onClick = onClick).padding(Space.l),
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Icon(tool.icon, null, Modifier.size(Space.xl), tint = Pt.colors.text)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(tool.title, style = Pt.type.heading, color = Pt.colors.text)
            Text(tool.description, style = Pt.type.small, color = Pt.colors.textQuiet)
            tool.status?.let { Text(it, style = Pt.type.label, color = Pt.colors.text) }
        }
    }
}
