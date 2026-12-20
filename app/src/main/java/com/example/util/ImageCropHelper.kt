package com.example.util

import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object ImageCropHelper {

    fun decodeOrientedBitmap(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null

        val orientation = resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        }
        if (matrix.isIdentity) decoded
        else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    }.getOrNull()

    /**
     * Crops and saves a circular PNG icon from the source bitmap applying user zoom & pan offsets.
     */
    fun saveCircularCrop(
        context: Context,
        source: Bitmap,
        zoom: Float,
        offsetXFraction: Float,
        offsetYFraction: Float,
        outputPx: Int = 256
    ): String? = runCatching {
        val out = Bitmap.createBitmap(outputPx, outputPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val clipPath = Path().apply {
            addCircle(outputPx / 2f, outputPx / 2f, outputPx / 2f, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        val minSide = min(source.width, source.height).toFloat()
        val baseScale = outputPx / minSide
        val scale = baseScale * zoom.coerceIn(1f, 4f)
        val drawW = source.width * scale
        val drawH = source.height * scale
        val maxShiftX = ((drawW - outputPx) / 2f).coerceAtLeast(0f)
        val maxShiftY = ((drawH - outputPx) / 2f).coerceAtLeast(0f)
        val left = (outputPx - drawW) / 2f + (offsetXFraction.coerceIn(-1f, 1f) * maxShiftX)
        val top = (outputPx - drawH) / 2f + (offsetYFraction.coerceIn(-1f, 1f) * maxShiftY)

        canvas.drawBitmap(source, null, RectF(left, top, left + drawW, top + drawH), paint)

        val dir = File(context.filesDir, "icons").apply { mkdirs() }
        // Clean previous custom icon files
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "shortcut_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        out.recycle()
        file.absolutePath
    }.getOrNull()
}
