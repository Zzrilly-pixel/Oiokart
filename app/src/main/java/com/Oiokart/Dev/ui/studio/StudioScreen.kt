package com.Oiokart.Dev.ui.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.Oiokart.Dev.data.Profile
import com.Oiokart.Dev.ui.components.ButtonKind
import com.Oiokart.Dev.ui.components.Glyph
import com.Oiokart.Dev.ui.components.Glyphs
import com.Oiokart.Dev.ui.components.OiokartMark
import com.Oiokart.Dev.ui.components.OiokartTitle
import com.Oiokart.Dev.ui.components.PixelButton
import com.Oiokart.Dev.ui.components.PixelIcon
import com.Oiokart.Dev.ui.components.PixelIconButton
import com.Oiokart.Dev.ui.components.Swatch
import com.Oiokart.Dev.ui.theme.PixelM

val Tool.glyph: Glyph
    get() = when (this) {
        Tool.Pen -> Glyphs.Pen
        Tool.Marker -> Glyphs.Marker
        Tool.Eraser -> Glyphs.Eraser
        Tool.Line -> Glyphs.Line
        Tool.Rectangle -> Glyphs.Rect
        Tool.Oval -> Glyphs.Oval
        Tool.Photo -> Glyphs.Image
        Tool.Text -> Glyphs.Text
    }

@Composable
fun StudioScreen(
    state: StudioState,
    profile: Profile?,
    actions: StudioActions,
    modifier: Modifier = Modifier,
) {
    var showFile by remember { mutableStateOf(false) }
    var showCanvas by remember { mutableStateOf(false) }
    var showColor by remember { mutableStateOf(false) }
    var showClear by remember { mutableStateOf(false) }
    var showAddText by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val landscape = maxWidth > maxHeight
        val roomy = maxWidth >= 400.dp

        AnimatedContent(
            targetState = landscape,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
            label = "orientation",
        ) { isLandscape ->
            if (isLandscape) {
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        TopBar(
                            state = state,
                            profile = profile,
                            showTitle = true,
                            onFile = { showFile = true },
                            onCanvas = { showCanvas = true },
                            onProfile = actions.onOpenProfile,
                        )
                        SketchSurface(state, Modifier.weight(1f).fillMaxWidth())
                    }
                    SideDock(
                        state = state,
                        onCustomColor = { showColor = true },
                        onAddPhoto = actions.onAddPhoto,
                        onAddText = { showAddText = true },
                        onImportFont = actions.onImportFont,
                    )
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    TopBar(
                        state = state,
                        profile = profile,
                        showTitle = roomy,
                        onFile = { showFile = true },
                        onCanvas = { showCanvas = true },
                        onProfile = actions.onOpenProfile,
                    )
                    SketchSurface(state, Modifier.weight(1f).fillMaxWidth())
                    BottomDock(
                        state = state,
                        onCustomColor = { showColor = true },
                        onAddPhoto = actions.onAddPhoto,
                        onAddText = { showAddText = true },
                        onImportFont = actions.onImportFont,
                    )
                }
            }
        }
    }

    if (showFile) FileDialog(actions) { showFile = false }
    if (showAddText) {
        AddTextDialog(
            onAdd = { state.addText(it) },
            onDismiss = { showAddText = false },
        )
    }
    if (showCanvas) CanvasDialog(state, onClear = { showClear = true }) { showCanvas = false }
    if (showColor) {
        ColorDialog(
            initial = state.customColor,
            onPick = { c ->
                state.customColor = c
                state.pickColor(c)
            },
            onDismiss = { showColor = false },
        )
    }
    if (showClear) {
        ConfirmDialog(
            title = "Clear the canvas?",
            body = "This removes everything on the page, photos included.",
            confirmLabel = "Clear canvas",
            dismissLabel = "Keep drawing",
            danger = true,
            onConfirm = { state.clear() },
            onDismiss = { showClear = false },
        )
    }
}

// ------------------------------------------------------------------------------------------------
// Top bar
// ------------------------------------------------------------------------------------------------

@Composable
private fun TopBar(
    state: StudioState,
    profile: Profile?,
    showTitle: Boolean,
    onFile: () -> Unit,
    onCanvas: () -> Unit,
    onProfile: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OiokartMark(Modifier.size(32.dp))
        if (showTitle) {
            Spacer(Modifier.width(10.dp))
            OiokartTitle(Modifier.height(16.dp))
        }
        Spacer(Modifier.weight(1f))
        PixelIconButton(Glyphs.Undo, "Undo", { state.undo() }, enabled = state.canUndo)
        PixelIconButton(Glyphs.Redo, "Redo", { state.redo() }, enabled = state.canRedo)
        PixelIconButton(Glyphs.Paper, "Canvas options", onCanvas)
        PixelIconButton(Glyphs.Save, "Save, share and import", onFile)
        Avatar(profile, onProfile)
    }
}

@Composable
private fun Avatar(profile: Profile?, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Your profile" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(PixelM)
                .background(cs.primary),
            contentAlignment = Alignment.Center,
        ) {
            val initial = profile?.name?.trim()?.firstOrNull()?.uppercaseChar()
            if (initial != null) {
                Text(initial.toString(), color = cs.onPrimary, style = MaterialTheme.typography.labelLarge)
            } else {
                PixelIcon(Glyphs.User, tint = cs.onPrimary, iconSize = 18.dp)
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Docks
// ------------------------------------------------------------------------------------------------

@Composable
private fun BottomDock(
    state: StudioState,
    onCustomColor: () -> Unit,
    onAddPhoto: () -> Unit,
    onAddText: () -> Unit,
    onImportFont: () -> Unit,
) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 2.dp.toPx()) }
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .animateContentSize(tween(220)),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ToolRow(state, perRow = Tool.values().size, iconSize = 40.dp)
        AnimatedContent(
            targetState = state.tool,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "dockMode",
        ) { tool ->
            if (tool == Tool.Photo) {
                PhotoControls(state, onAddPhoto)
            } else if (tool == Tool.Text) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorPalette(state, wrap = false, onCustom = onCustomColor)
                    TextControls(state, onAddText, onImportFont)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorPalette(state, wrap = false, onCustom = onCustomColor)
                    SizeControl(state)
                }
            }
        }
    }
}

@Composable
private fun SideDock(
    state: StudioState,
    onCustomColor: () -> Unit,
    onAddPhoto: () -> Unit,
    onAddText: () -> Unit,
    onImportFont: () -> Unit,
) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier
            .width(300.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .drawBehind { drawLine(line, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 2.dp.toPx()) }
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .animateContentSize(tween(220)),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        DockSection("Tools") { ToolRow(state, perRow = 4) }
        AnimatedContent(
            targetState = state.tool,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "sideDockMode",
        ) { tool ->
            if (tool == Tool.Photo) {
                DockSection("Photo") { PhotoControls(state, onAddPhoto) }
            } else if (tool == Tool.Text) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    DockSection("Colour") { ColorPalette(state, wrap = true, onCustom = onCustomColor) }
                    DockSection("Text") { TextControls(state, onAddText, onImportFont) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    DockSection("Colour") { ColorPalette(state, wrap = true, onCustom = onCustomColor) }
                    DockSection("Size") { SizeControl(state) }
                }
            }
        }
    }
}

@Composable
private fun TextControls(state: StudioState, onAddText: () -> Unit, onImportFont: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = state.importedFont?.let { "Font: ${it.name}" } ?: "Font: Default",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PixelButton(
                text = "Add text",
                onClick = onAddText,
                modifier = Modifier.weight(1f),
                glyph = Glyphs.Text,
            )
            PixelButton(
                text = "Import font",
                onClick = onImportFont,
                modifier = Modifier.weight(1f),
                kind = ButtonKind.Secondary,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Size", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = state.textSize,
                onValueChange = { state.updateTextSize(it) },
                valueRange = 24f..200f,
                modifier = Modifier.weight(1f).semantics { contentDescription = "Text size" },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
            Text(
                text = state.textSize.toInt().toString(),
                modifier = Modifier.width(36.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        val selected = state.selectedText
        if (selected != null) {
            PixelButton(
                text = "Remove selected text",
                onClick = { state.removeSelectedText() },
                modifier = Modifier.fillMaxWidth(),
                kind = ButtonKind.Secondary,
                glyph = Glyphs.Trash,
            )
        }
        Text(
            "Tap text to select it, then drag to reposition.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DockSection(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        content()
    }
}

@Composable
private fun ToolRow(state: StudioState, perRow: Int, iconSize: androidx.compose.ui.unit.Dp = 48.dp) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Tool.values().toList().chunked(perRow).forEach { rowItems ->
            Row(Modifier.fillMaxWidth()) {
                rowItems.forEach { tool ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        PixelIconButton(
                            glyph = tool.glyph,
                            label = tool.label,
                            onClick = { state.tool = tool },
                            selected = state.tool == tool,
                            size = iconSize,
                        )
                    }
                }
                repeat(perRow - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ColorPalette(state: StudioState, wrap: Boolean, onCustom: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dim by animateFloatAsState(
        targetValue = if (state.tool == Tool.Eraser) 0.35f else 1f,
        animationSpec = tween(200),
        label = "paletteDim",
    )

    @Composable
    fun Cell(index: Int) {
        if (index < Palette.size) {
            val c = Palette[index]
            Swatch(
                color = c,
                selected = state.color == c && state.tool != Tool.Eraser,
                label = "Colour ${index + 1}",
                onClick = { state.pickColor(c) },
            )
        } else {
            val custom = state.customColor
            Swatch(
                color = custom ?: Color.Transparent,
                selected = custom != null && state.color == custom && state.tool != Tool.Eraser,
                label = "Custom colour",
                onClick = onCustom,
            ) {
                if (custom == null) PixelIcon(Glyphs.Plus, tint = cs.onSurface, iconSize = 16.dp)
            }
        }
    }

    val total = Palette.size + 1
    if (wrap) {
        Column(Modifier.alpha(dim), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            (0 until total).toList().chunked(5).forEach { rowIdx ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    rowIdx.forEach { Cell(it) }
                }
            }
        }
    } else {
        Row(
            Modifier
                .alpha(dim)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for (i in 0 until total) Cell(i)
        }
    }
}

@Composable
private fun SizeControl(state: StudioState) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(48.dp)) {
            val frac = ((state.size - 2f) / 118f).coerceIn(0f, 1f)
            val d = 4.dp.toPx() + frac * 36.dp.toPx()
            if (state.tool == Tool.Eraser) {
                drawCircle(cs.onSurface, d / 2f, style = Stroke(2.dp.toPx()))
            } else {
                drawCircle(state.color, d / 2f)
                drawCircle(cs.outline, d / 2f, style = Stroke(1.dp.toPx()))
            }
        }
        Slider(
            value = state.size,
            onValueChange = { state.size = it },
            valueRange = 2f..120f,
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = "Brush size" },
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.outlineVariant,
            ),
        )
        Text(
            text = state.size.toInt().toString(),
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun PhotoControls(state: StudioState, onAddPhoto: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (state.hasPhotos) {
                "Drag to move, pinch to resize. Tap a photo to select it."
            } else {
                "Add a photo, then drag and pinch to place it. It sits under your drawing."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PixelButton("Add photo", onAddPhoto, Modifier.fillMaxWidth(), glyph = Glyphs.Image)
        val selected = state.selectedPhoto
        if (selected != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PixelButton(
                    text = "Fit to page",
                    onClick = { state.fitToPage(selected) },
                    modifier = Modifier.weight(1f),
                    kind = ButtonKind.Secondary,
                )
                PixelButton(
                    text = "Remove",
                    onClick = { state.removeSelectedPhoto() },
                    modifier = Modifier.weight(1f),
                    kind = ButtonKind.Secondary,
                )
            }
        }
    }
}
