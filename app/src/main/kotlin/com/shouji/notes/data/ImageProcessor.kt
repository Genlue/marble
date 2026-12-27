package com.shouji.notes.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.media.ExifInterface
import android.util.Log
import java.io.ByteArrayInputStream
import com.shouji.notes.core.AccentPalette
import com.shouji.notes.core.ColorMath
import com.shouji.notes.core.NoteImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local-only photo pipeline: decodes with EXIF rotation applied, bounds the long
 * edge to 2048 px, writes a private JPEG + thumbnail, and extracts layout hints.
 */
class ImageProcessor(private val context: Context) {
    private val imagesDir: File = File(context.filesDir, "images").apply { mkdirs() }

    fun imageFile(id: String): File = File(imagesDir, "$id.jpg")
    fun thumbFile(id: String): File = File(imagesDir, "${id}_thumb.jpg")

    suspend fun importFromUri(uri: Uri): NoteImage = withContext(Dispatchers.IO) {
        val id = newId()
        try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            importFromSource(source, id)
        } catch (direct: Throwable) {
            // Some emulators hand out picker URIs that ImageDecoder cannot open; fall back to
            // reading the bytes and decoding with BitmapFactory (with EXIF rotation applied).
            val bytes = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } catch (_: Throwable) {
                null
            }
            if (bytes == null || bytes.isEmpty()) throw direct
            Log.w(TAG, "ImageDecoder failed for picked uri (" + bytes.size + " bytes): " + direct.message)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            Log.w(TAG, "BitmapFactory reports " + bounds.outWidth + "x" + bounds.outHeight)
            val decoded = try {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (e: Throwable) {
                Log.w(TAG, "BitmapFactory failed", e)
                null
            } ?: throw direct
            importFromBitmap(applyExifOrientation(decoded, bytes), id)
        }
    }

    /** Call from an IO dispatcher; used by backup import which already runs off the main thread. */
    fun importFromBytes(bytes: ByteArray, id: String = newId()): NoteImage {
        require(bytes.size <= MAX_IMPORT_BYTES) { "图片文件过大" }
        val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
        return importFromSource(source, id)
    }

    private fun importFromSource(source: ImageDecoder.Source, id: String): NoteImage =
        importFromBitmap(decodeBounded(source), id)

    private fun importFromBitmap(bitmap: Bitmap, id: String): NoteImage {
        return try {
            val prepared = flatten(bitmap)
            val analysis = ImageAnalyzer.analyze(prepared)
            val longSide = max(prepared.width, prepared.height)
            val finalBitmap = if (longSide > MAX_LONG_SIDE) {
                val scale = MAX_LONG_SIDE.toFloat() / longSide
                Bitmap.createScaledBitmap(
                    prepared,
                    (prepared.width * scale).roundToInt().coerceAtLeast(1),
                    (prepared.height * scale).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                prepared
            }
            writeJpegAtomic(imageFile(id), finalBitmap, 90)
            val thumbScale = max(finalBitmap.width, finalBitmap.height).let { if (it > THUMB_LONG_SIDE) THUMB_LONG_SIDE.toFloat() / it else 1f }
            val thumb = if (thumbScale < 1f) {
                Bitmap.createScaledBitmap(
                    finalBitmap,
                    (finalBitmap.width * thumbScale).roundToInt().coerceAtLeast(1),
                    (finalBitmap.height * thumbScale).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                finalBitmap
            }
            writeJpegAtomic(thumbFile(id), thumb, 84)
            val outWidth = finalBitmap.width
            val outHeight = finalBitmap.height
            if (thumb !== finalBitmap) thumb.recycle()
            if (finalBitmap !== prepared) finalBitmap.recycle()
            prepared.recycle()
            NoteImage(
                id = id,
                width = outWidth,
                height = outHeight,
                aspect = outWidth.toFloat() / outHeight.coerceAtLeast(1),
                brightness = analysis.brightness,
                saturation = analysis.saturation,
                warmth = analysis.warmth,
                focusX = analysis.focusX,
                focusY = analysis.focusY,
                accent = analysis.accent,
                palette = analysis.palette,
            )
        } catch (t: Throwable) {
            imageFile(id).delete()
            thumbFile(id).delete()
            throw t
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun decodeBounded(source: ImageDecoder.Source): Bitmap {
        var sourceWidth = 0
        var sourceHeight = 0
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            sourceWidth = info.size.width
            sourceHeight = info.size.height
            val longest = max(sourceWidth, sourceHeight)
            if (longest > MAX_DECODE_SIDE) {
                val scale = MAX_DECODE_SIDE.toFloat() / longest
                decoder.setTargetSize(
                    (sourceWidth * scale).roundToInt().coerceAtLeast(1),
                    (sourceHeight * scale).roundToInt().coerceAtLeast(1),
                )
            }
            if (Build.VERSION.SDK_INT >= 29) {
                decoder.setUnpremultipliedRequired(true)
            }
        }
        if (sourceWidth <= 0 || sourceHeight <= 0) throw IllegalArgumentException("无法读取图片尺寸")
        return bitmap
    }

    private fun applyExifOrientation(bitmap: Bitmap, bytes: ByteArray): Bitmap {
        return try {
            val exif = ExifInterface(ByteArrayInputStream(bytes))
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }

    private fun flatten(bitmap: Bitmap): Bitmap {
        // Always draw onto a fresh premultiplied ARGB_8888 bitmap: ImageDecoder can hand back
        // unpremultiplied bitmaps (we request that), and a Canvas cannot use those directly.
        val converted = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(converted)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return converted
    }

    private fun writeJpegAtomic(target: File, bitmap: Bitmap, quality: Int) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(temp).use { out ->
            val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (!ok) throw IllegalStateException("图片保存失败")
            out.flush()
            out.fd.sync()
        }
        if (target.exists() && !target.delete()) {
            temp.delete()
            throw IllegalStateException("图片写入失败")
        }
        if (!temp.renameTo(target)) {
            temp.delete()
            throw IllegalStateException("图片写入失败")
        }
    }

    fun deleteImage(id: String) {
        imageFile(id).delete()
        thumbFile(id).delete()
    }

    fun cleanupOrphans(referencedIds: Set<String>) {
        imagesDir.listFiles()?.forEach { file ->
            val base = file.name.removeSuffix(".tmp").removeSuffix(".jpg").removeSuffix("_thumb")
            if (base !in referencedIds) file.delete()
        }
    }

    fun peekImageSize(stream: InputStream): Pair<Int, Int>? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(stream, null, opts)
        return if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "")

    companion object {
        private const val TAG = "Shouji"
        const val MAX_IMPORT_BYTES = 32 * 1024 * 1024
        private const val MAX_DECODE_SIDE = 2560
        private const val MAX_LONG_SIDE = 2048
        private const val THUMB_LONG_SIDE = 720
    }
}

data class ImageAnalysis(
    val width: Int,
    val height: Int,
    val brightness: Float,
    val saturation: Float,
    val warmth: Float,
    val focusX: Float,
    val focusY: Float,
    val accent: Long,
    val palette: List<Long>,
)

/** Pure image heuristics used for smart cropping and palette selection. */
object ImageAnalyzer {
    private const val GRID = 24

    fun analyze(bitmap: Bitmap): ImageAnalysis {
        val width = bitmap.width
        val height = bitmap.height
        val sample = Bitmap.createScaledBitmap(bitmap, GRID * 4, GRID * 4, true)
        val pixels = IntArray(sample.width * sample.height)
        sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
        if (sample !== bitmap) sample.recycle()

        val sw = GRID * 4
        val luma = FloatArray(pixels.size) { i ->
            val c = pixels[i]
            0.2126f * Color.red(c) / 255f + 0.7152f * Color.green(c) / 255f + 0.0722f * Color.blue(c) / 255f
        }

        var totalLuma = 0f
        var totalSat = 0f
        var totalWarm = 0f
        var weightedFocusX = 0f
        var weightedFocusY = 0f
        var totalWeight = 0f
        val cellWeights = FloatArray(GRID * GRID)
        val cellDetail = FloatArray(GRID * GRID)
        val cellSat = FloatArray(GRID * GRID)

        for (gy in 0 until GRID) {
            for (gx in 0 until GRID) {
                var lumSum = 0f
                var lumSq = 0f
                var satSum = 0f
                var edgeSum = 0f
                var rSum = 0f
                var gSum = 0f
                var bSum = 0f
                for (dy in 0 until 4) {
                    for (dx in 0 until 4) {
                        val x = gx * 4 + dx
                        val y = gy * 4 + dy
                        val idx = y * sw + x
                        val c = pixels[idx]
                        val r = Color.red(c) / 255f
                        val g = Color.green(c) / 255f
                        val b = Color.blue(c) / 255f
                        val l = luma[idx]
                        val mx = maxOf(r, g, b)
                        val mn = minOf(r, g, b)
                        val sat = if (mx > 0.0001f) (mx - mn) / mx else 0f
                        lumSum += l
                        lumSq += l * l
                        satSum += sat
                        rSum += r
                        gSum += g
                        bSum += b
                        if (x + 1 < sw) edgeSum += abs(l - luma[y * sw + x + 1])
                        if (y + 1 < sw) edgeSum += abs(l - luma[(y + 1) * sw + x])
                    }
                }
                val mean = lumSum / 16f
                val variance = (lumSq / 16f - mean * mean).coerceAtLeast(0f)
                val cell = gy * GRID + gx
                cellDetail[cell] = sqrt(variance) * 2.2f + edgeSum / 16f
                cellSat[cell] = satSum / 16f
                totalLuma += lumSum
                totalSat += satSum
                totalWarm += (rSum - bSum) / 16f
            }
        }

        // Saliency: local detail + colourfulness, gently anchored toward the centre.
        val maxDetail = cellDetail.maxOrNull()?.coerceAtLeast(0.001f) ?: 0.001f
        val maxSat = cellSat.maxOrNull()?.coerceAtLeast(0.001f) ?: 0.001f
        for (gy in 0 until GRID) {
            for (gx in 0 until GRID) {
                val cell = gy * GRID + gx
                val cx = (gx + 0.5f) / GRID
                val cy = (gy + 0.5f) / GRID
                val centerPrior = 1f - 0.55f * (abs(cx - 0.5f) * 1.5f + abs(cy - 0.5f) * 1.25f).coerceIn(0f, 1f)
                val detail = (cellDetail[cell] / maxDetail).coerceIn(0f, 1f)
                val sat = (cellSat[cell] / maxSat).coerceIn(0f, 1f)
                val weight = (0.10f + 0.48f * detail + 0.28f * sat) * centerPrior.coerceAtLeast(0.2f)
                cellWeights[cell] = weight
                val w2 = weight * weight
                weightedFocusX += cx * w2
                weightedFocusY += cy * w2
                totalWeight += w2
            }
        }
        val focusX = if (totalWeight > 0.0001f) (weightedFocusX / totalWeight).coerceIn(0.22f, 0.78f) else 0.5f
        val focusY = if (totalWeight > 0.0001f) (weightedFocusY / totalWeight).coerceIn(0.22f, 0.78f) else 0.5f
        val count = pixels.size.toFloat()
        val brightness = (totalLuma / count).coerceIn(0f, 1f)
        val saturation = (totalSat / count).coerceIn(0f, 1f)
        val warmth = ((totalWarm / count) * 2.45f).coerceIn(-1f, 1f)

        // Curated accent scoring. Neutral/very dark pixels contribute little.
        val accentScores = LinkedHashMap<Long, Float>()
        for (accent in AccentPalette.all) {
            var score = 0f
            for (c in pixels) {
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val rgbMax = maxOf(r, g, b) / 255f
                val rgbMin = minOf(r, g, b) / 255f
                val sat = if (rgbMax > 0.001f) (rgbMax - rgbMin) / rgbMax else 0f
                if (sat < 0.16f || rgbMax < 0.16f) continue
                val dr = accent.red - r
                val dg = accent.green - g
                val db = accent.blue - b
                val dist = sqrt((dr * dr + dg * dg + db * db).toFloat()) / 441.67f
                if (dist > 0.55f) continue
                val affinity = 1f - dist / 0.55f
                val balance = (1f - abs(rgbMax - 0.6f) * 1.15f).coerceAtLeast(0.15f)
                score += affinity * affinity * sat * balance
            }
            accentScores[accent.argb] = score
        }
        val ranked = accentScores.entries.sortedByDescending { it.value }
        val best = ranked.firstOrNull()
        val enoughColour = best != null && best.value > pixels.size * 0.012f
        val accentArgb = if (enoughColour) best!!.key else AccentPalette.Ink.argb
        val palette = if (enoughColour) {
            ranked.take(3).map { it.key }
        } else {
            listOf(AccentPalette.Ink.argb, AccentPalette.Clay.argb, AccentPalette.Sage.argb)
        }
        return ImageAnalysis(
            width = width,
            height = height,
            brightness = brightness,
            saturation = saturation,
            warmth = warmth,
            focusX = focusX,
            focusY = focusY,
            accent = accentArgb,
            palette = palette,
        )
    }
}
