package com.sarthakhp.pockettools.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow

/**
 * The only place that handles window insets. Content scrolls; [bottomBar] holds the one main action
 * and stays within thumb reach.
 */
@Composable
fun ScreenScaffold(
    title: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    bottomBar: (@Composable ColumnScope.() -> Unit)? = null,
    scrolls: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(Pt.colors.background).windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Space.touch + Space.l).padding(horizontal = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) BarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
            Box(Modifier.weight(1f).padding(horizontal = Space.m)) {
                if (title != null) {
                    Text(
                        title,
                        style = if (onBack == null) Pt.type.title else Pt.type.heading,
                        color = Pt.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            actions()
        }
        val body = Modifier.weight(1f).fillMaxWidth()
            .let { if (scrolls) it.verticalScroll(rememberScrollState()) else it }
            .padding(horizontal = Space.screen)
        Column(body, verticalArrangement = Arrangement.spacedBy(Space.m)) { content() }
        if (bottomBar != null) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m),
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) { bottomBar() }
        }
    }
}

@Composable
fun BarIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick) { Icon(icon, contentDescription = label, tint = Pt.colors.text) }
}
