package com.paper.reader.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import com.paper.reader.data.DitheringStrength
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.PaperTone
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Non-interactive system-wide optical veil rendered over all apps when Paper Mode is active.
 * Combines:
 *  1) Warm matte paper tinting (Cream, Grey, Night Ink) modulated by warmth
 *  2) Flicker-safe software luminance attenuation (brightness control)
 *  3) Density-scaled tiled monochrome paper-fiber dithering
 */
class PaperOverlayView(context: Context) : View(context) {

    private val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grainPaint = Paint()

    private var currentSettings: PaperSettings = PaperSettings()
    private val grainShader: BitmapShader = createPaperGrainShader(
        cellPx = (context.resources.displayMetrics.density * 1.2f).roundToInt().coerceIn(1, 3)
    )

    init {
        isClickable = false
        isFocusable = false
        grainPaint.shader = grainShader
        updateFromSettings(currentSettings)
    }

    fun updateFromSettings(settings: PaperSettings) {
        currentSettings = settings
        val warmth = settings.warmthPercent / 100f
        val brightness = settings.brightnessPercent / 100f

        val tintColor = when (settings.paperTone) {
            PaperTone.CREAM -> {
                val alpha = ((0.18f + warmth * 0.22f) * 255).roundToInt().coerceIn(36, 108)
                val r = 244
                val g = (238 - warmth * 20).roundToInt()
                val b = (224 - warmth * 56).roundToInt()
                Color.argb(alpha, r, g, b)
            }
            PaperTone.GREY -> {
                val alpha = ((0.20f + warmth * 0.14f) * 255).roundToInt().coerceIn(38, 96)
                Color.argb(alpha, 229, 226, 225)
            }
            PaperTone.NIGHT_INK -> {
                val alpha = ((0.42f + (1f - brightness) * 0.28f) * 255).roundToInt().coerceIn(96, 182)
                Color.argb(alpha, 26, 25, 23)
            }
        }
        tintPaint.color = tintColor

        // Software dimming layer avoids aggressive low-duty-cycle OLED PWM flicker
        val dimAlpha = if (settings.paperTone == PaperTone.NIGHT_INK) {
            ((1f - brightness) * 0.26f * 255).roundToInt().coerceIn(0, 72)
        } else {
            ((1f - brightness) * 0.50f * 255).roundToInt().coerceIn(0, 132)
        }
        dimPaint.color = Color.argb(dimAlpha, 24, 22, 20)

        grainPaint.alpha = when (settings.ditheringStrength) {
            DitheringStrength.SUBTLE -> 18
            DitheringStrength.MEDIUM -> 34
            DitheringStrength.CRISP -> 54
        }

        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), tintPaint)
        if (dimPaint.alpha > 0) {
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), grainPaint)
    }

    private fun createPaperGrainShader(cellPx: Int): BitmapShader {
        val cells = 48
        val size = cells * cellPx
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rng = Random(42)
        val pixels = IntArray(size * size)
        for (cy in 0 until cells) {
            for (cx in 0 until cells) {
                val luma = if (rng.nextBoolean()) 244 else 26
                val alpha = rng.nextInt(45, 200)
                val color = Color.argb(alpha, luma, luma, luma)
                for (dy in 0 until cellPx) {
                    val rowOffset = (cy * cellPx + dy) * size + (cx * cellPx)
                    for (dx in 0 until cellPx) {
                        pixels[rowOffset + dx] = color
                    }
                }
            }
        }
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        return BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
}
