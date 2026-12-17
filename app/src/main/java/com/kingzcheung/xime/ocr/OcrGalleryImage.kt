package com.kingzcheung.xime.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.kingzcheung.xime.platform.AndroidPlatform
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow

/** URI only: the IME owns the bounded decoded image, not an Activity or a global bitmap. */
internal object OcrGallerySelection { val uri = MutableStateFlow<Uri?>(null) }

internal fun loadOcrGalleryImage(context: Context, uri: Uri): Bitmap {
    val resolver = context.contentResolver
    if (!AndroidPlatform.imageDecoder) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        requireNotNull(resolver.openInputStream(uri)).use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "无法读取图片" }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bitmap = requireNotNull(resolver.openInputStream(uri)).use {
            requireNotNull(BitmapFactory.decodeStream(it, null, options)) { "无法解码图片" }
        }
        // BitmapFactory does not apply the camera's EXIF rotation.
        val orientation = try {
            requireNotNull(resolver.openInputStream(uri)).use {
                android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)
            }
        } catch (_: java.io.IOException) { 1 }
        val transform = Matrix().apply {
            when (orientation) {
                2 -> setScale(-1f, 1f)
                3 -> setRotate(180f)
                4 -> setScale(1f, -1f)
                5 -> { setRotate(90f); postScale(-1f, 1f) }
                6 -> setRotate(90f)
                7 -> { setRotate(270f); postScale(-1f, 1f) }
                8 -> setRotate(270f)
            }
        }
        if (transform.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true).also { bitmap.recycle() }
    }
    return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
        val maxSide = maxOf(info.size.width, info.size.height)
        val ratio = minOf(1f, 2048f / maxSide)
        decoder.setTargetSize((info.size.width * ratio).toInt().coerceAtLeast(1), (info.size.height * ratio).toInt().coerceAtLeast(1))
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
}

internal fun cropGalleryStrip(image: Bitmap, vw: Int, vh: Int, transform: OcrImageTransform,
                              frame: OcrScanFrame = OcrScanGeometry.TEXT): Bitmap {
    val output = OcrImageGeometry.output(image.width, image.height, vw, vh, transform, frame)
    return Bitmap.createBitmap(output.width, output.height, Bitmap.Config.ARGB_8888).also { bitmap ->
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val matrix = Matrix().apply { setScale(output.scale, output.scale); postTranslate(output.left, output.top) }
        canvas.drawBitmap(image, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }
}
