package com.suda.colorlauncher.data

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import kotlin.math.roundToInt

/**
 * Bakes the 16dp rounded mask and the top-light edge into the bitmap,
 * so neither costs anything per frame.
 */
class IconRenderer(private val size: Int, private val density: Float) {

    fun render(drawable: Drawable): Bitmap {
        val square = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(square)
        if (drawable is AdaptiveIconDrawable) {
            val inset = size / 4
            listOfNotNull(drawable.background, drawable.foreground).forEach {
                it.setBounds(-inset, -inset, size + inset, size + inset)
                it.draw(canvas)
            }
        } else {
            canvas.drawColor(Color.WHITE)
            val pad = (size * 0.12f).roundToInt()
            drawable.setBounds(pad, pad, size - pad, size - pad)
            drawable.draw(canvas)
        }

        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val target = Canvas(output)
        val corner = 16f * density
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        target.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), corner, corner, fill)

        val width = 0.5f * density
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            shader = LinearGradient(
                0f, 0f, 0f, size.toFloat(),
                Color.argb(64, 255, 255, 255), Color.argb(0, 255, 255, 255),
                Shader.TileMode.CLAMP,
            )
        }
        val half = width / 2
        target.drawRoundRect(RectF(half, half, size - half, size - half), corner, corner, edge)

        square.recycle()
        output.prepareToDraw()
        return output
    }
}
