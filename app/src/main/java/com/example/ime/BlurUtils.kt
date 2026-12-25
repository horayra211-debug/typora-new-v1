package com.example.ime

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min

/**
 * Fast, dependency-free downsampled box blur run ONLY when theme or keyboard size changes.
 * Avoids expensive per-frame blur operations on every keypress for 60-120fps typing performance.
 */
object BlurUtils {

    fun createBlurredScaledBitmap(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        blurIntensity: Float,
        brightness: Float
    ): Bitmap {
        val safeW = max(32, targetWidth)
        val safeH = max(32, targetHeight)

        // Center-crop scale source to target aspect
        val srcRatio = source.width.toFloat() / max(1, source.height)
        val dstRatio = safeW.toFloat() / safeH
        val cropW: Int
        val cropH: Int
        val cropX: Int
        val cropY: Int
        if (srcRatio > dstRatio) {
            cropH = source.height
            cropW = (source.height * dstRatio).toInt().coerceIn(1, source.width)
            cropX = (source.width - cropW) / 2
            cropY = 0
        } else {
            cropW = source.width
            cropH = (source.width / dstRatio).toInt().coerceIn(1, source.height)
            cropX = 0
            cropY = (source.height - cropH) / 2
        }

        // Downsample aggressively when blurIntensity is high (both faster and silkier frosted look)
        val downFactor = (1f + blurIntensity * 5f).coerceIn(1f, 6f)
        val workW = max(24, (safeW / downFactor).toInt())
        val workH = max(24, (safeH / downFactor).toInt())

        val cropped = Bitmap.createBitmap(source, cropX, cropY, cropW, cropH)
        val small = Bitmap.createScaledBitmap(cropped, workW, workH, true)
        if (cropped != source) cropped.recycle()

        val radius = (blurIntensity * 10f).toInt().coerceIn(0, 12)
        val blurred = if (radius > 0) fastBoxBlur(small, radius, passes = 2) else small

        val result = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (brightness != 1.0f) {
            val b = brightness.coerceIn(0.35f, 1.6f)
            paint.colorFilter = ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        b, 0f, 0f, 0f, 0f,
                        0f, b, 0f, 0f, 0f,
                        0f, 0f, b, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        val destRect = android.graphics.Rect(0, 0, safeW, safeH)
        canvas.drawBitmap(blurred, null, destRect, paint)
        if (blurred != small) blurred.recycle()
        if (small != blurred) small.recycle()
        return result
    }

    private fun fastBoxBlur(src: Bitmap, radius: Int, passes: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        repeat(passes) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOff = y * w
                var rSum = 0
                var gSum = 0
                var bSum = 0
                val count = radius * 2 + 1
                for (i in -radius..radius) {
                    val p = pixels[rowOff + min(w - 1, max(0, i))]
                    rSum += (p shr 16) and 0xFF
                    gSum += (p shr 8) and 0xFF
                    bSum += p and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOff + x] = (0xFF shl 24) or
                        ((rSum / count) shl 16) or
                        ((gSum / count) shl 8) or
                        (bSum / count)

                    val removeX = max(0, x - radius)
                    val addX = min(w - 1, x + radius + 1)
                    val pr = pixels[rowOff + removeX]
                    val pa = pixels[rowOff + addX]
                    rSum += ((pa shr 16) and 0xFF) - ((pr shr 16) and 0xFF)
                    gSum += ((pa shr 8) and 0xFF) - ((pr shr 8) and 0xFF)
                    bSum += (pa and 0xFF) - (pr and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                val count = radius * 2 + 1
                for (i in -radius..radius) {
                    val p = temp[min(h - 1, max(0, i)) * w + x]
                    rSum += (p shr 16) and 0xFF
                    gSum += (p shr 8) and 0xFF
                    bSum += p and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] = (0xFF shl 24) or
                        ((rSum / count) shl 16) or
                        ((gSum / count) shl 8) or
                        (bSum / count)

                    val removeY = max(0, y - radius)
                    val addY = min(h - 1, y + radius + 1)
                    val pr = temp[removeY * w + x]
                    val pa = temp[addY * w + x]
                    rSum += ((pa shr 16) and 0xFF) - ((pr shr 16) and 0xFF)
                    gSum += ((pa shr 8) and 0xFF) - ((pr shr 8) and 0xFF)
                    bSum += (pa and 0xFF) - (pr and 0xFF)
                }
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
