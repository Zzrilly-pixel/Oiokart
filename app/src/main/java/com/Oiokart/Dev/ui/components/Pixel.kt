package com.Oiokart.Dev.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.Oiokart.Dev.ui.theme.PixelL
import com.Oiokart.Dev.ui.theme.PixelM
import com.Oiokart.Dev.ui.theme.PixelS

/** Draws a [Glyph] as crisp square pixels. */
@Composable
fun PixelIcon(
    glyph: Glyph,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    iconSize: Dp = 24.dp,
) {
    Canvas(modifier.size(iconSize)) {
        val cell = minOf(this.size.width / glyph.cols, this.size.height / glyph.height)
        val ox = (this.size.width - cell * glyph.cols) / 2f
        val oy = (this.size.height - cell * glyph.height) / 2f
        glyph.rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, c ->
                if (c == '#') {
                    drawRect(
                        color = tint,
                        topLeft = Offset(ox + x * cell, oy + y * cell),
                        size = Size(cell + 0.5f, cell + 0.5f),
                    )
                }
            }
        }
    }
}

/** Square icon button with a springy press, an animated selected state and a visible keyboard focus ring. */
@Composable
fun PixelIconButton(
    glyph: Glyph,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 48.dp,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "press",
    )
    val bg by animateColorAsState(
        targetValue = if (selected) cs.primary else Color.Transparent,
        animationSpec = tween(160),
        label = "bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) cs.onPrimary else cs.onSurface,
        animationSpec = tween(160),
        label = "fg",
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.3f
            }
            .clip(PixelM)
            .background(bg)
            .then(if (focused) Modifier.border(3.dp, cs.outline, PixelM) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        PixelIcon(glyph, tint = fg, iconSize = 24.dp)
    }
}

enum class ButtonKind { Primary, Secondary, Danger, Quiet }

@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    enabled: Boolean = true,
    glyph: Glyph? = null,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "press",
    )
    val colors = when (kind) {
        ButtonKind.Primary -> cs.primary to cs.onPrimary
        ButtonKind.Secondary -> Color.Transparent to cs.onSurface
        ButtonKind.Danger -> cs.error to cs.onError
        ButtonKind.Quiet -> Color.Transparent to cs.onSurfaceVariant
    }
    val bg = colors.first
    val fg = colors.second
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .heightIn(min = 52.dp)
            .clip(PixelM)
            .background(bg)
            .then(if (kind == ButtonKind.Secondary) Modifier.border(2.dp, cs.onSurface, PixelM) else Modifier)
            .then(if (focused) Modifier.border(3.dp, cs.outline, PixelM) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyph != null) {
            PixelIcon(glyph, tint = fg, iconSize = 20.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge)
    }
}

/** Selectable text chip used for choices such as guides and page sizes. */
@Composable
fun PixelChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) cs.primary else Color.Transparent, tween(150), label = "chipBg")
    val fg by animateColorAsState(if (selected) cs.onPrimary else cs.onSurface, tween(150), label = "chipFg")
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(PixelM)
            .background(bg)
            .border(2.dp, if (selected) cs.primary else cs.outline, PixelM)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge)
    }
}

/** A labelled single-line text field with a notched border, inline error and optional show/hide for passwords. */
@Composable
fun PixelField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    password: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = when {
            error != null -> cs.error
            focused -> cs.primary
            else -> cs.outline
        },
        animationSpec = tween(150),
        label = "fieldBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (focused || error != null) 3.dp else 2.dp,
        animationSpec = tween(150),
        label = "fieldBorderWidth",
    )
    Column(modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (error != null) cs.error else cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .border(borderWidth, borderColor, PixelM)
                .padding(start = 14.dp, end = if (password) 4.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = label },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                cursorBrush = SolidColor(cs.primary),
                visualTransformation = if (password && !reveal) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    capitalization = capitalization,
                    keyboardType = if (password) KeyboardType.Password else keyboardType,
                    imeAction = imeAction,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Next) },
                    onDone = {
                        if (onDone != null) onDone() else focusManager.clearFocus()
                    },
                ),
            )
            if (password) {
                PixelIconButton(
                    glyph = if (reveal) Glyphs.EyeOff else Glyphs.Eye,
                    label = if (reveal) "Hide password" else "Show password",
                    onClick = { reveal = !reveal },
                    size = 48.dp,
                )
            }
        }
        val message = error ?: hint
        if (message != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (error != null) cs.error else cs.onSurfaceVariant,
            )
        }
    }
}

/** Four-segment meter used under the password field. */
@Composable
fun StrengthMeter(score: Int, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(4) { i ->
            val c by animateColorAsState(
                targetValue = if (i < score) cs.primary else cs.outlineVariant,
                animationSpec = tween(220),
                label = "segment$i",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .background(c),
            )
        }
    }
}

/**
 * Full-screen dialog host with a notched card that scales in. Pass null for [onDismiss] to make it
 * impossible to dismiss without finishing (used by first-run setup). The card scrolls, so it also fits landscape.
 */
@Composable
fun PixelDialog(
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val dismissible = onDismiss != null
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val outside = remember { MutableInteractionSource() }
        val inside = remember { MutableInteractionSource() }
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = outside, indication = null, enabled = dismissible) { onDismiss?.invoke() }
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.9f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
                ),
            ) {
                Column(
                    modifier = modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .clip(PixelL)
                        .background(cs.surface)
                        .border(3.dp, cs.onSurface, PixelL)
                        .clickable(interactionSource = inside, indication = null) { }
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(bottom = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Small notched swatch used for ink colours and paper colours. */
@Composable
fun Swatch(
    color: Color,
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ring by animateColorAsState(if (selected) cs.onSurface else Color.Transparent, tween(150), label = "ring")
    val inner by animateFloatAsState(
        targetValue = if (selected) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "inner",
    )
    Box(
        modifier = modifier
            .size(46.dp)
            .border(3.dp, ring, PixelM)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .graphicsLayer {
                    scaleX = inner
                    scaleY = inner
                }
                .clip(PixelS)
                .background(color)
                .border(1.dp, cs.outline, PixelS),
            contentAlignment = Alignment.Center,
        ) {
            if (content != null) content()
        }
    }
}
