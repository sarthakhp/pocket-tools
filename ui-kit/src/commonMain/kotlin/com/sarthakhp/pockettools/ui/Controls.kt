package com.sarthakhp.pockettools.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        enabled = enabled,
        shape = RoundedCornerShape(Pt.shapes.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = Pt.colors.accent,
            contentColor = Pt.colors.onAccent,
            disabledContainerColor = Pt.colors.surfaceHigh,
            disabledContentColor = Pt.colors.textQuiet,
        ),
        contentPadding = PaddingValues(horizontal = Space.xl, vertical = Space.m),
    ) { Text(text, style = Pt.type.label, textAlign = TextAlign.Center) }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit) {
    TextButton(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = Space.touch),
        shape = RoundedCornerShape(Pt.shapes.button),
        colors = ButtonDefaults.textButtonColors(contentColor = Pt.colors.text),
    ) { Text(text, style = Pt.type.label, textAlign = TextAlign.Center) }
}

/** One choice in a vertical list of options, with the result it gives on the right. */
@Composable
fun OptionCard(
    title: String,
    detail: String,
    value: String,
    valueNote: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(Pt.shapes.card)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) Pt.colors.surfaceHigh else Pt.colors.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) Pt.colors.text else Pt.colors.outline, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(Space.l),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Pt.type.heading, color = Pt.colors.text)
            Text(detail, style = Pt.type.small, color = Pt.colors.textQuiet)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(value, style = Pt.type.heading, color = Pt.colors.text)
            Text(valueNote, style = Pt.type.small, color = Pt.colors.accent)
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Pt.shapes.chip)
    Box(
        Modifier.heightIn(min = Space.touch).selectable(selected, role = Role.Checkbox, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            Modifier.clip(shape)
                .background(if (selected) Pt.colors.text else Pt.colors.surface)
                .border(1.dp, if (selected) Pt.colors.text else Pt.colors.outline, shape)
                .padding(horizontal = Space.l, vertical = Space.s),
            style = Pt.type.small,
            color = if (selected) Pt.colors.background else Pt.colors.text,
            maxLines = 1,
        )
    }
}

@Composable
fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) { content() }
}

@Composable
fun ToggleRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Pt.type.body, color = Pt.colors.text)
            Text(detail, style = Pt.type.small, color = Pt.colors.textQuiet)
        }
        Switch(checked, onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismiss, containerColor = Pt.colors.surface) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.screen),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Text(title, style = Pt.type.title, color = Pt.colors.text)
            content()
            Spacer(Modifier.height(Space.l))
        }
    }
}
