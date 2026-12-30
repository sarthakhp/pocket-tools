package com.sarthakhp.pockettools.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun Section(title: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = Space.m), verticalAlignment = Alignment.Bottom) {
        Text(title, Modifier.weight(1f), style = Pt.type.heading, color = Pt.colors.text)
        if (trailing != null) Text(trailing, style = Pt.type.small, color = Pt.colors.textQuiet)
    }
}

/** The one large number or title of a screen. */
@Composable
fun Hero(value: String, caption: String, accent: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(vertical = Space.s)) {
        Text(value, style = Pt.type.hero, color = if (accent) Pt.colors.accent else Pt.colors.text)
        Text(caption, style = Pt.type.body, color = Pt.colors.textQuiet)
    }
}

@Composable
fun BodyText(text: String, quiet: Boolean = true) {
    Text(text, style = Pt.type.body, color = if (quiet) Pt.colors.textQuiet else Pt.colors.text)
}

@Composable
fun ListRow(
    title: String,
    detail: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(vertical = Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(24.dp), tint = Pt.colors.textQuiet)
        Column(Modifier.weight(1f)) {
            Text(title, style = Pt.type.body, color = Pt.colors.text)
            if (detail != null) Text(detail, style = Pt.type.small, color = Pt.colors.textQuiet)
        }
        if (value != null) Text(value, style = Pt.type.label, color = Pt.colors.text)
        if (onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Pt.colors.textQuiet)
    }
}

@Composable
fun Banner(text: String, warning: Boolean = false, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Pt.shapes.card))
            .background(Pt.colors.surfaceHigh).padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Text(text, style = Pt.type.body, color = if (warning) Pt.colors.warning else Pt.colors.text)
        if (action != null) {
            Text(
                action,
                Modifier.clickable(onClick = onAction).padding(vertical = Space.m),
                style = Pt.type.label,
                color = Pt.colors.text,
            )
        }
    }
}

@Composable
fun ProgressBar(fraction: Float?) {
    val modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
    if (fraction == null) {
        LinearProgressIndicator(modifier, color = Pt.colors.text, trackColor = Pt.colors.surfaceHigh)
    } else {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = modifier,
            color = Pt.colors.text,
            trackColor = Pt.colors.surfaceHigh,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

@Composable
fun EmptyState(title: String, message: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = Space.xxl), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Text(title, style = Pt.type.heading, color = Pt.colors.text, textAlign = TextAlign.Center)
            Text(message, style = Pt.type.body, color = Pt.colors.textQuiet, textAlign = TextAlign.Center)
        }
    }
}
