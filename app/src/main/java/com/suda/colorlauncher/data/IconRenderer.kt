package com.suda.colorlauncher.data

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/** Renders any app icon into a continuous-corner squircle (superellipse). */
class IconRenderer(private val size: Int) {
    private val mask = squircle(size.toFloat())

    fun render(drawable: Drawable): Bitmap {
        val square = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(square)
        if (drawable is AdaptiveIconDrawable) {
            // Layers are 108dp with a 72dp visible area, so overdraw by 25% per side.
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
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        Canvas(output).drawPath(mask, paint)
        square.recycle()
        output.prepareToDraw() // Upload to the GPU before the first frame needs it.
        return output
    }

    private fun squircle(side: Float): Path = Path().apply {
        val radius = side / 2f
        val exponent = 2f / 5f
        fun curve(value: Float) = radius + radius * sign(value) * abs(value).pow(exponent)
        for (step in 0 until STEPS) {
            val angle = (2.0 * Math.PI * step / STEPS).toFloat()
            val x = curve(cos(angle))
            val y = curve(sin(angle))
            if (step == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    private companion object {
        const val STEPS = 180
    }
}
