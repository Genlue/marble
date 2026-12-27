package com.shouji.notes.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File

data class RgbImage(val width: Int, val height: Int, val rgb: ByteArray)

/** Decodes note photos once, downscaled, for the local model (RGB bytes) or the cloud API (JPEG bytes). */
object TitleImageCodec {
    fun decodeRgb(file: File, maxSide: Int): RgbImage? {
        val bitmap = decodeScaled(file, maxSide) ?: return null
        try {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val rgb = ByteArray(width * height * 3)
            var src = 0
            var dst = 0
            while (src < pixels.size) {
                val pixel = pixels[src++]
                rgb[dst++] = (pixel shr 16).toByte()
                rgb[dst++] = (pixel shr 8).toByte()
                rgb[dst++] = pixel.toByte()
            }
            return RgbImage(width, height, rgb)
        } finally {
            bitmap.recycle()
        }
    }

    fun decodeJpeg(file: File, maxSide: Int, quality: Int = 80): ByteArray? {
        val bitmap = decodeScaled(file, maxSide) ?: return null
        try {
            val stream = ByteArrayOutputStream()
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)) return null
            return stream.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeScaled(file: File, maxSide: Int): Bitmap? {
        if (!file.isFile || file.length() <= 0L) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(file.absolutePath, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath, options) }.getOrNull() ?: return null
        val longest = maxOf(decoded.width, decoded.height)
        if (longest <= maxSide) return decoded
        val scale = maxSide.toFloat() / longest.toFloat()
        val width = (decoded.width * scale).toInt().coerceAtLeast(1)
        val height = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = runCatching { Bitmap.createScaledBitmap(decoded, width, height, true) }.getOrNull()
        if (scaled == null) return decoded
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }
}
