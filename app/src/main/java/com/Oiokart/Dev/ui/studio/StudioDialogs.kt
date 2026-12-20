package com.Oiokart.Dev.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.Oiokart.Dev.ui.components.ButtonKind
import com.Oiokart.Dev.ui.components.Glyphs
import com.Oiokart.Dev.ui.components.PixelButton
import com.Oiokart.Dev.ui.components.PixelChip
import com.Oiokart.Dev.ui.components.PixelDialog
import com.Oiokart.Dev.ui.components.SectionLabel
import com.Oiokart.Dev.ui.components.Swatch
import com.Oiokart.Dev.ui.theme.PixelM

/** Everything the studio can ask the app to do. Implemented in OiokartApp, where the file pickers live. */
class StudioActions(
    val onSaveImage: () -> Unit,
    val onShareImage: () -> Unit,
    val onSaveProject: () -> Unit,
    val onOpenProject: () -> Unit,
    val onAddPhoto: () -> Unit,
    val onImportFont: () -> Unit,
    val onOpenProfile: () -> Unit,
)

@Composable
fun AddTextDialog(onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    PixelDialog(onDismiss) {
        Text("Add text", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(14.dp))
        TextField(
            value = text,
            onValueChange = { text = it.take(10_000) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your text") },
            minLines = 3,
            maxLines = 6,
        )
        Spacer(Modifier.height(16.dp))
        PixelButton(
            text = "Add to canvas",
            onClick = { onAdd(text); onDismiss() },
            modifier = Modifier.fillMaxWidth(),
            glyph = Glyphs.Text,
            enabled = text.isNotBlank(),
        )
        Spacer(Modifier.height(8.dp))
        PixelButton("Cancel", onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
    }
}

@Composable
fun FileDialog(actions: StudioActions, onDismiss: () -> Unit) {
    PixelDialog(onDismiss) {
        Text("Save, share and import", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(18.dp))

        SectionLabel("Export as an image")
        PixelButton(
            text = "Save to gallery",
            onClick = { onDismiss(); actions.onSaveImage() },
            modifier = Modifier.fillMaxWidth(),
            glyph = Glyphs.Save,
        )
        Spacer(Modifier.height(8.dp))
        PixelButton(
            text = "Share image",
            onClick = { onDismiss(); actions.onShareImage() },
            modifier = Modifier.fillMaxWidth(),
            kind = ButtonKind.Secondary,
            glyph = Glyphs.Share,
        )

        Spacer(Modifier.height(20.dp))
        SectionLabel("Project file, keeps everything editable")
        PixelButton(
            text = "Save project file",
            onClick = { onDismiss(); actions.onSaveProject() },
            modifier = Modifier.fillMaxWidth(),
            kind = ButtonKind.Secondary,
            glyph = Glyphs.Save,
        )
        Spacer(Modifier.height(8.dp))
        PixelButton(
            text = "Open project file",
            onClick = { onDismiss(); actions.onOpenProject() },
            modifier = Modifier.fillMaxWidth(),
            kind = ButtonKind.Secondary,
            glyph = Glyphs.Folder,
        )

        Spacer(Modifier.height(20.dp))
        SectionLabel("Import")
        PixelButton(
            text = "Add a photo",
            onClick = { onDismiss(); actions.onAddPhoto() },
            modifier = Modifier.fillMaxWidth(),
            kind = ButtonKind.Secondary,
            glyph = Glyphs.Image,
        )

        Spacer(Modifier.height(12.dp))
        PixelButton("Close", onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
    }
}

@Composable
fun CanvasDialog(state: StudioState, onClear: () -> Unit, onDismiss: () -> Unit) {
    PixelDialog(onDismiss) {
        Text("Canvas", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(18.dp))

        SectionLabel("Paper")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Papers.forEach { p ->
                Swatch(
                    color = p.color,
                    selected = state.paper === p,
                    label = "${p.label} paper",
                    onClick = { state.paper = p },
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel("Guides, shown on screen but not exported")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Guide.values().forEach { g ->
                PixelChip(g.label, selected = state.guide == g, onClick = { state.guide = g })
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel("Page size")
        PageFormat.values().toList().chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { f ->
                    PixelChip(
                        text = f.label,
                        selected = state.format == f,
                        onClick = { state.changeFormat(f) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(8.dp))
        PixelButton(
            text = "Clear canvas",
            onClick = { onDismiss(); onClear() },
            modifier = Modifier.fillMaxWidth(),
            kind = ButtonKind.Secondary,
            glyph = Glyphs.Trash,
            enabled = !state.isEmpty,
        )
        Spacer(Modifier.height(8.dp))
        PixelButton("Done", onDismiss, Modifier.fillMaxWidth())
    }
}

@Composable
fun ColorDialog(initial: Color?, onPick: (Color) -> Unit, onDismiss: () -> Unit) {
    val start = remember {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV((initial ?: Color(0xFF1E88E5)).toArgb(), hsv)
        hsv
    }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var sat by remember { mutableFloatStateOf(if (initial == null) 0.8f else start[1]) }
    var value by remember { mutableFloatStateOf(if (initial == null) 0.9f else start[2]) }
    val color = Color.hsv(hue, sat, value)
    val hex = String.format("#%06X", color.toArgb() and 0xFFFFFF)
    val cs = MaterialTheme.colorScheme

    PixelDialog(onDismiss) {
        Text("Custom colour", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(PixelM)
                .background(color)
                .border(2.dp, cs.onSurface, PixelM)
                .semantics { contentDescription = "Selected colour $hex" },
            contentAlignment = Alignment.Center,
        ) {
            val onColor = if (value > 0.6f && sat < 0.6f) Color.Black else Color.White
            Text(hex, color = onColor, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(12.dp))
        ColorSlider("Hue", hue, 0f..360f) { hue = it }
        ColorSlider("Saturation", sat, 0f..1f) { sat = it }
        ColorSlider("Brightness", value, 0f..1f) { value = it }
        Spacer(Modifier.height(12.dp))
        PixelButton("Use this colour", { onPick(color); onDismiss() }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        PixelButton("Cancel", onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
    }
}

@Composable
private fun ColorSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.semantics { contentDescription = label },
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.outlineVariant,
            ),
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    danger: Boolean = false,
) {
    PixelDialog(onDismiss) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        PixelButton(
            text = confirmLabel,
            onClick = { onDismiss(); onConfirm() },
            modifier = Modifier.fillMaxWidth(),
            kind = if (danger) ButtonKind.Danger else ButtonKind.Primary,
        )
        Spacer(Modifier.height(8.dp))
        PixelButton(dismissLabel, onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
    }
}
