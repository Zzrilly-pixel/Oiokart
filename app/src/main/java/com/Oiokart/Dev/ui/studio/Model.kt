package com.Oiokart.Dev.ui.studio

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import android.graphics.Paint
import android.graphics.Typeface
import java.io.File
import kotlin.math.abs
import kotlin.math.min

enum class Tool(val label: String, val freehand: Boolean) {
    Pen("Pen", true),
    Marker("Marker", true),
    Eraser("Eraser", true),
    Line("Line", false),
    Rectangle("Rectangle", false),
    Oval("Oval", false),

    /** Not a brush: drag to move the selected photo, pinch to resize it. */
    Photo("Photo", false),

    /** Tap and drag text layers to position them. */
    Text("Text", false),
}

/** Page sizes. Units are abstract: the long side is always 1000, so drawings survive rotation and resizing. */
enum class PageFormat(val label: String, val w: Float, val h: Float) {
    Square("Square 1:1", 1000f, 1000f),
    Portrait("Portrait 4:5", 800f, 1000f),
    Story("Story 9:16", 563f, 1000f),
    Landscape("Landscape 4:3", 1000f, 750f),
    Wide("Wide 16:9", 1000f, 563f),
}

class PaperColor(val label: String, val color: Color)

val Papers = listOf(
    PaperColor("White", Color(0xFFFFFFFF)),
    PaperColor("Cream", Color(0xFFFFF8E1)),
    PaperColor("Sky", Color(0xFFE3F2FD)),
    PaperColor("Mint", Color(0xFFE8F5E9)),
    PaperColor("Slate", Color(0xFF263238)),
    PaperColor("Black", Color(0xFF000000)),
)

enum class Guide(val label: String) { None("None"), Grid("Grid"), Dots("Dots"), Lines("Lines") }

val Palette = listOf(
    Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFFB3B3B3), Color(0xFFE53935),
    Color(0xFFFB8C00), Color(0xFFFDD835), Color(0xFF7CB342), Color(0xFF43A047),
    Color(0xFF00897B), Color(0xFF00ACC1), Color(0xFF1E88E5), Color(0xFF3949AB),
    Color(0xFF8E24AA), Color(0xFFD81B60), Color(0xFF6D4C41),
)

/** Anything on the page. Photos always sit under ink, so you can trace and sketch over them. */
sealed interface Layer

class Ink(
    val tool: Tool,
    val points: List<Offset>,
    val color: Color,
    val width: Float,
) : Layer {
    /** Built once per stroke so redraws stay cheap. Empty for shape tools. */
    val path: Path = if (tool.freehand) smoothPath(points) else Path()
}

@Stable
class PhotoLayer(
    val image: ImageBitmap,
    /** The compressed bytes, kept so the photo can be saved inside a project file. */
    val encoded: ByteArray,
    val isPng: Boolean,
    center: Offset,
    scale: Float,
) : Layer {
    var center by mutableStateOf(center)
    var scale by mutableFloatStateOf(scale)

    val width: Float get() = image.width * scale
    val height: Float get() = image.height * scale

    fun contains(p: Offset): Boolean =
        abs(p.x - center.x) <= width / 2f && abs(p.y - center.y) <= height / 2f
}

class ImportedFont(val name: String, val bytes: ByteArray, val typeface: Typeface)

fun importedFontFromBytes(name: String, bytes: ByteArray): ImportedFont {
    require(bytes.isNotEmpty() && bytes.size <= 16 * 1024 * 1024) { "Font file must be between 1 byte and 16 MB." }
    val temporaryFont = File.createTempFile("oiokart-font-", ".tmp")
    return try {
        temporaryFont.writeBytes(bytes)
        ImportedFont(name, bytes, Typeface.createFromFile(temporaryFont))
    } finally {
        temporaryFont.delete()
    }
}

@Stable
class TextLayer(
    val text: String,
    color: Color,
    size: Float,
    font: ImportedFont?,
    center: Offset,
) : Layer {
    var center by mutableStateOf(center)
    var color by mutableStateOf(color)
    var size by mutableFloatStateOf(size)
    var font by mutableStateOf(font)

    fun contains(point: Offset): Boolean {
        val bounds = bounds()
        return bounds.contains(point)
    }

    fun bounds(): Rect {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            typeface = font?.typeface ?: Typeface.DEFAULT
        }
        val lines = text.split('\n')
        val width = lines.maxOfOrNull { paint.measureText(it) }?.coerceAtLeast(size) ?: size
        val height = (paint.fontMetrics.descent - paint.fontMetrics.ascent) * lines.size
        return Rect(
            center.x - width / 2f - 24f,
            center.y - height / 2f - 24f,
            center.x + width / 2f + 24f,
            center.y + height / 2f + 24f,
        )
    }
}

/** A drawing loaded from a project file. */
class ProjectData(
    val format: PageFormat,
    val paper: PaperColor,
    val guide: Guide,
    val layers: List<Layer>,
)

@Stable
class StudioState {
    val layers = mutableStateListOf<Layer>()
    private val redoStack = mutableStateListOf<Layer>()

    var tool by mutableStateOf(Tool.Pen)
    var color by mutableStateOf(Color.Black)
    var customColor by mutableStateOf<Color?>(null)
    var size by mutableFloatStateOf(18f)
    var paper by mutableStateOf(Papers.first())
    var guide by mutableStateOf(Guide.None)
    var format by mutableStateOf(PageFormat.Square)

    /** The stroke being drawn right now. */
    var draft by mutableStateOf<Ink?>(null)
    var selectedPhoto by mutableStateOf<PhotoLayer?>(null)
    var selectedText by mutableStateOf<TextLayer?>(null)
    var importedFont by mutableStateOf<ImportedFont?>(null)
    var textSize by mutableFloatStateOf(72f)

    val canUndo: Boolean get() = layers.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val isEmpty: Boolean get() = layers.isEmpty()
    val hasPhotos: Boolean get() = layers.any { it is PhotoLayer }

    /** Guide lines read on both light and dark paper. */
    val guideColor: Color
        get() = if (paper.color.luminance() > 0.5f) Color(0x24000000) else Color(0x3AFFFFFF)

    fun makeInk(points: List<Offset>): Ink {
        val t = tool
        val pts = if (t.freehand || points.size < 2) points else listOf(points.first(), points.last())
        val w = when (t) {
            Tool.Marker -> size * 2.2f
            Tool.Eraser -> size * 2f
            else -> size
        }
        return Ink(t, pts, color, w)
    }

    fun commitDraft() {
        val d = draft ?: return
        draft = null
        // a tap with a shape tool has no size, so it would add an invisible layer
        if (!d.tool.freehand && d.points.size < 2) return
        layers.add(d)
        redoStack.clear()
    }

    fun undo() {
        if (layers.isEmpty()) return
        val l = layers.removeAt(layers.lastIndex)
        if (l === selectedPhoto) selectedPhoto = layers.lastOrNull { it is PhotoLayer } as PhotoLayer?
        if (l === selectedText) selectedText = layers.lastOrNull { it is TextLayer } as TextLayer?
        redoStack.add(l)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val l = redoStack.removeAt(redoStack.lastIndex)
        layers.add(l)
        if (l is PhotoLayer) selectedPhoto = l
        if (l is TextLayer) selectedText = l
    }

    fun clear() {
        layers.clear()
        redoStack.clear()
        selectedPhoto = null
        selectedText = null
        draft = null
    }

    /** Changes the page size and pulls back any photo whose centre would now be off the page. */
    fun changeFormat(f: PageFormat) {
        format = f
        for (l in layers) {
            if (l is PhotoLayer && (l.center.x > f.w || l.center.y > f.h)) fitToPage(l)
        }
    }

    fun pickColor(c: Color) {
        color = c
        if (tool == Tool.Text) selectedText?.color = c
        if (tool == Tool.Eraser || tool == Tool.Photo) tool = Tool.Pen
    }

    fun updateTextSize(value: Float) {
        textSize = value
        if (tool == Tool.Text) selectedText?.size = value
    }

    fun applyImportedFont(font: ImportedFont) {
        importedFont = font
        if (tool == Tool.Text) selectedText?.font = font
    }

    // ---- photos ----

    fun newPhoto(image: ImageBitmap, encoded: ByteArray, isPng: Boolean): PhotoLayer {
        val p = PhotoLayer(image, encoded, isPng, Offset.Zero, 1f)
        fitToPage(p)
        return p
    }

    fun addPhoto(p: PhotoLayer) {
        layers.add(p)
        redoStack.clear()
        selectedPhoto = p
        tool = Tool.Photo
    }

    fun addText(text: String) {
        val value = text.trim()
        if (value.isEmpty()) return
        val layer = TextLayer(
            text = value,
            color = color,
            size = textSize,
            font = importedFont,
            center = Offset(format.w / 2f, format.h / 2f),
        )
        layers.add(layer)
        redoStack.clear()
        selectedText = layer
        tool = Tool.Text
    }

    fun selectTextAt(pagePoint: Offset): TextLayer? {
        val hit = layers.lastOrNull { it is TextLayer && it.contains(pagePoint) } as? TextLayer
        selectedText = hit
        return hit
    }

    fun removeSelectedText() {
        val text = selectedText ?: return
        layers.remove(text)
        selectedText = null
        redoStack.clear()
    }

    fun fitToPage(p: PhotoLayer) {
        p.scale = min(format.w * 0.85f / p.image.width, format.h * 0.85f / p.image.height)
        p.center = Offset(format.w / 2f, format.h / 2f)
    }

    fun removeSelectedPhoto() {
        val p = selectedPhoto ?: return
        layers.remove(p)
        selectedPhoto = layers.lastOrNull { it is PhotoLayer } as PhotoLayer?
    }

    fun selectPhotoAt(pagePoint: Offset) {
        val hit = layers.lastOrNull { it is PhotoLayer && it.contains(pagePoint) }
        if (hit is PhotoLayer) selectedPhoto = hit
    }

    // ---- projects ----

    fun replaceWith(project: ProjectData) {
        layers.clear()
        redoStack.clear()
        layers.addAll(project.layers)
        format = project.format
        paper = project.paper
        guide = project.guide
        draft = null
        selectedPhoto = layers.lastOrNull { it is PhotoLayer } as PhotoLayer?
        selectedText = layers.lastOrNull { it is TextLayer } as TextLayer?
        importedFont = selectedText?.font
        tool = Tool.Pen
    }
}
