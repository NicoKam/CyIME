package com.kingzcheung.xime.ui.theme

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.PixelFormat
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.SystemClock
import androidx.annotation.RequiresApi
import com.kingzcheung.xime.platform.AndroidPlatform
import java.io.File

internal object KeyboardGifDecoder {
    fun decode(file: File): Drawable? = if (AndroidPlatform.imageDecoder) Api28.decode(file)
        else @Suppress("DEPRECATION") Movie.decodeFile(file.path)?.let { MovieDrawable(it) }

    @RequiresApi(28)
    private object Api28 {
        fun decode(file: File): Drawable? = (ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) as? AnimatedImageDrawable)
            ?.apply { repeatCount = AnimatedImageDrawable.REPEAT_INFINITE }
    }
}

@Suppress("DEPRECATION")
private class MovieDrawable(private val movie: Movie) : Drawable(), Animatable {
    private val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    private var playing = false
    private var started = 0L
    private val tick = Runnable { invalidateSelf() }

    override fun start() {
        if (playing) return
        playing = true
        started = SystemClock.uptimeMillis()
        invalidateSelf()
    }
    override fun stop() { playing = false; unscheduleSelf(tick) }
    override fun isRunning(): Boolean = playing
    override fun getIntrinsicWidth(): Int = movie.width()
    override fun getIntrinsicHeight(): Int = movie.height()
    override fun draw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val duration = movie.duration().takeIf { it > 0 } ?: 1000
        movie.setTime(if (playing) ((now - started) % duration).toInt() else 0)
        movie.draw(canvas, 0f, 0f, paint)
        if (playing) scheduleSelf(tick, now + 33)
    }
    override fun setAlpha(alpha: Int) { paint.alpha = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Legacy drawable opacity")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
