package com.Oiokart.Dev.io

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import com.Oiokart.Dev.ui.studio.Guide
import com.Oiokart.Dev.ui.studio.ImportedFont
import com.Oiokart.Dev.ui.studio.Ink
import com.Oiokart.Dev.ui.studio.Layer
import com.Oiokart.Dev.ui.studio.PageFormat
import com.Oiokart.Dev.ui.studio.PaperColor
import com.Oiokart.Dev.ui.studio.Papers
import com.Oiokart.Dev.ui.studio.PhotoLayer
import com.Oiokart.Dev.ui.studio.ProjectData
import com.Oiokart.Dev.ui.studio.Tool
import com.Oiokart.Dev.ui.studio.TextLayer
import com.Oiokart.Dev.ui.studio.drawInk
import com.Oiokart.Dev.ui.studio.drawPhotoLayer
import com.Oiokart.Dev.ui.studio.drawTextLayer
import com.Oiokart.Dev.ui.studio.importedFontFromBytes
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

private fun stamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

// ------------------------------------------------------------------------------------------------
// Export: render the page to a bitmap, then save it or share it
// ------------------------------------------------------------------------------------------------

/**
 * Renders the finished page at 2x (long side 2000 px): paper, then photos, then ink.
 * Guides are not included. Pass a copy of the layer list so it is safe to call off the main thread.
 */
fun renderPage(layers: List<Layer>, paper: Color, format: PageFormat): Bitmap {
    val f = 2f
    val w = (format.w * f).toInt()
    val h = (format.h * f).toInt()
    val canvasSize = Size(w.toFloat(), h.toFloat())

    // ink goes on its own transparent layer so the eraser only removes ink, never paper or photos
    val inkLayer = ImageBitmap(w, h)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(inkLayer), canvasSize) {
        scale(f, Offset.Zero) {
            for (l in layers) {
                when (l) {
                    is Ink -> drawInk(l)
                    is TextLayer -> drawTextLayer(l)
                    is PhotoLayer -> Unit
                }
            }
        }
    }

    val out = ImageBitmap(w, h)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(out), canvasSize) {
        drawRect(paper)
        scale(f, Offset.Zero) {
            for (l in layers) if (l is PhotoLayer) drawPhotoLayer(l)
        }
        drawImage(inkLayer)
    }
    return out.asAndroidBitmap()
}

/** Saves to the gallery. Returns where it went, or null if it failed. */
fun saveToGallery(context: Context, bitmap: Bitmap): String? {
    val name = "Oiokart_${stamp()}.png"
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Oiokart")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            val written = resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (written != true) {
                resolver.delete(uri, null, null)
                return null
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Pictures/Oiokart"
        } else {
            // Android 8 and 9: save to the app's own Pictures folder, which needs no storage permission
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return null
            dir.mkdirs()
            val file = File(dir, name)
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            // Android 8 and 9 can't add to the gallery without a storage permission, so say where it went
            "the app's Pictures folder. Use Share to send it to your gallery"
        }
    } catch (e: Exception) {
        null
    }
}

/** Opens the system share sheet with the page as a PNG. Returns false if it could not be prepared. */
fun sharePage(context: Context, bitmap: Bitmap): Boolean {
    return try {
        val dir = File(context.cacheDir, "shared")
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "Oiokart_${stamp()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share your drawing"))
        true
    } catch (e: Exception) {
        false
    }
}

// ------------------------------------------------------------------------------------------------
// Import: photos
// ------------------------------------------------------------------------------------------------

class LoadedPhoto(val bitmap: Bitmap, val encoded: ByteArray, val isPng: Boolean)

/**
 * Reads a picture the user chose, shrinks it so it cannot exhaust memory, fixes phone-camera rotation
 * and re-encodes it (PNG if it has transparency, otherwise JPEG) so it can be stored in a project file.
 */
fun loadPhoto(context: Context, uri: Uri, maxSide: Int = 1600): LoadedPhoto? {
    return try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null

        val orientation = resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(-90f); m.postScale(-1f, 1f) }
        }
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)

        val longest = max(bmp.width, bmp.height)
        if (longest > maxSide) {
            val k = maxSide.toFloat() / longest
            bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt().coerceAtLeast(1), (bmp.height * k).toInt().coerceAtLeast(1), true)
        }

        val png = bmp.hasAlpha()
        val bytes = java.io.ByteArrayOutputStream().use { out ->
            bmp.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 90, out)
            out.toByteArray()
        }
        LoadedPhoto(bmp, bytes, png)
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }
}

fun LoadedPhoto.toImageBitmap(): ImageBitmap = bitmap.asImageBitmap()

/** Loads and validates an imported TrueType or OpenType font without retaining its source URI. */
fun loadFont(context: Context, uri: Uri): ImportedFont? {
    val resolver = context.contentResolver
    return try {
        val bytes = ByteArrayOutputStream().use { output ->
            resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count == 0) continue
                    total += count
                    if (total > 16 * 1024 * 1024) return null
                    output.write(buffer, 0, count)
                }
            } ?: return null
            output.toByteArray()
        }
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: "Imported font"
        importedFontFromBytes(name, bytes)
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }
}

// ------------------------------------------------------------------------------------------------
// Project files (.oiokart): the whole drawing, still editable, photos included
// ------------------------------------------------------------------------------------------------

object ProjectFile {
    private const val VERSION = 1

    fun write(out: OutputStream, format: PageFormat, paper: PaperColor, guide: Guide, layers: List<Layer>) {
        val arr = JSONArray()
        for (l in layers) {
            when (l) {
                is Ink -> {
                    val pts = JSONArray()
                    for (p in l.points) {
                        pts.put(p.x.toDouble())
                        pts.put(p.y.toDouble())
                    }
                    arr.put(
                        JSONObject()
                            .put("type", "ink")
                            .put("tool", l.tool.name)
                            .put("color", l.color.toArgb())
                            .put("width", l.width.toDouble())
                            .put("points", pts),
                    )
                }
                is PhotoLayer -> {
                    arr.put(
                        JSONObject()
                            .put("type", "photo")
                            .put("png", l.isPng)
                            .put("cx", l.center.x.toDouble())
                            .put("cy", l.center.y.toDouble())
                            .put("scale", l.scale.toDouble())
                            .put("data", Base64.encodeToString(l.encoded, Base64.NO_WRAP)),
                    )
                }
                is TextLayer -> {
                    arr.put(
                        JSONObject()
                            .put("type", "text")
                            .put("text", l.text)
                            .put("color", l.color.toArgb())
                            .put("size", l.size.toDouble())
                            .put("cx", l.center.x.toDouble())
                            .put("cy", l.center.y.toDouble())
                            .put("fontName", l.font?.name)
                            .put("fontData", l.font?.let { Base64.encodeToString(it.bytes, Base64.NO_WRAP) }),
                    )
                }
            }
        }
        val root = JSONObject()
            .put("app", "Oiokart")
            .put("version", VERSION)
            .put("format", format.name)
            .put("paper", paper.label)
            .put("guide", guide.name)
            .put("layers", arr)
        out.write(root.toString().toByteArray(Charsets.UTF_8))
        out.flush()
    }

    /** Returns null if the file is not an Oiokart project or is damaged. */
    fun read(input: InputStream): ProjectData? {
        return try {
            val root = JSONObject(input.readBytes().toString(Charsets.UTF_8))
            if (root.optString("app") != "Oiokart") return null
            val format = PageFormat.values().firstOrNull { it.name == root.optString("format") } ?: PageFormat.Square
            val paper = Papers.firstOrNull { it.label == root.optString("paper") } ?: Papers.first()
            val guide = Guide.values().firstOrNull { it.name == root.optString("guide") } ?: Guide.None
            val layers = ArrayList<Layer>()
            val arr = root.getJSONArray("layers")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                when (o.optString("type")) {
                    "ink" -> {
                        val tool = Tool.values().firstOrNull { it.name == o.optString("tool") } ?: continue
                        val raw = o.getJSONArray("points")
                        val pts = ArrayList<Offset>(raw.length() / 2)
                        var k = 0
                        while (k + 1 < raw.length()) {
                            pts.add(Offset(raw.getDouble(k).toFloat(), raw.getDouble(k + 1).toFloat()))
                            k += 2
                        }
                        if (pts.isEmpty()) continue
                        layers.add(Ink(tool, pts, Color(o.getInt("color")), o.getDouble("width").toFloat()))
                    }
                    "photo" -> {
                        val bytes = Base64.decode(o.getString("data"), Base64.DEFAULT)
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
                        layers.add(
                            PhotoLayer(
                                image = bmp.asImageBitmap(),
                                encoded = bytes,
                                isPng = o.optBoolean("png", false),
                                center = Offset(o.getDouble("cx").toFloat(), o.getDouble("cy").toFloat()),
                                scale = o.getDouble("scale").toFloat(),
                            ),
                        )
                    }
                    "text" -> {
                        val text = o.getString("text")
                        if (text.isBlank() || text.length > 10_000) continue
                        val font = o.optString("fontData").takeIf { it.isNotEmpty() }?.let {
                            val bytes = Base64.decode(it, Base64.DEFAULT)
                            importedFontFromBytes(o.optString("fontName", "Imported font"), bytes)
                        }
                        layers.add(
                            TextLayer(
                                text = text,
                                color = Color(o.getInt("color")),
                                size = o.getDouble("size").toFloat().coerceIn(8f, 300f),
                                font = font,
                                center = Offset(o.getDouble("cx").toFloat(), o.getDouble("cy").toFloat()),
                            ),
                        )
                    }
                }
            }
            ProjectData(format, paper, guide, layers)
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }
}
