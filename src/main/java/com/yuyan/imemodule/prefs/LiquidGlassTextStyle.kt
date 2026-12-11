package com.yuyan.imemodule.prefs

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.widget.TextView
import kotlin.math.max

/** Shared text renderer for keyboard keys, candidates, prefix rail and settings preview. */
object LiquidGlassTextStyle {
    fun color(prefs: LiquidGlassPrefs, fallback: Int = Color.WHITE): Int = when (prefs.textColorMode) {
        1 -> Color.BLACK
        2 -> prefs.textCustomColor
        else -> if (prefs.textColorMode in 3..5) fallback else Color.WHITE
    }

    fun palette(mode: Int): IntArray = when (mode) {
        4 -> intArrayOf(0xFFFF2BD6.toInt(), 0xFF8A2EFF.toInt(), 0xFF00C8FF.toInt(), 0xFFFF2BD6.toInt())
        5 -> intArrayOf(0xFFFF75B7.toInt(), 0xFFFFD166.toInt(), 0xFF62E6D5.toInt(), 0xFFFF75B7.toInt())
        else -> intArrayOf(
            Color.RED, 0xFFFF9800.toInt(), Color.YELLOW, Color.GREEN,
            Color.CYAN, Color.BLUE, 0xFF9C27B0.toInt(), Color.RED
        )
    }

    fun apply(
        paint: Paint,
        prefs: LiquidGlassPrefs,
        width: Float,
        height: Float,
        density: Float,
        fallbackColor: Int = Color.WHITE
    ) {
        paint.alpha = 255
        paint.shader = null
        paint.color = when (prefs.textColorMode) {
            1 -> Color.BLACK
            2 -> prefs.textCustomColor
            else -> Color.WHITE
        }
        if (prefs.textColorMode in 3..5) {
            paint.shader = LinearGradient(
                0f, 0f, max(1f, width), 0f,
                palette(prefs.textColorMode), null, Shader.TileMode.REPEAT
            )
        }
        paint.clearShadowLayer()
        val contrast = prefs.textContrast.coerceIn(0f, 1f)
        if (contrast > 0f) {
            val base = when (prefs.textColorMode) {
                1 -> Color.BLACK
                2 -> prefs.textCustomColor
                else -> Color.WHITE
            }
            val luminance = (0.2126f * Color.red(base) + 0.7152f * Color.green(base) + 0.0722f * Color.blue(base)) / 255f
            val shadow = if (luminance >= 0.5f) Color.BLACK else Color.WHITE
            paint.setShadowLayer(
                (1.5f + contrast * 5f) * density,
                0f, 0f,
                Color.argb((150 + contrast * 105f).toInt().coerceIn(0, 255), Color.red(shadow), Color.green(shadow), Color.blue(shadow))
            )
        }
    }

    fun apply(textView: TextView, prefs: LiquidGlassPrefs, fallbackColor: Int = Color.WHITE) {
        val measured = max(textView.width.toFloat(), textView.paint.measureText(textView.text?.toString().orEmpty()))
        apply(textView.paint, prefs, max(1f, measured), max(1f, textView.height.toFloat()),
            textView.resources.displayMetrics.density, fallbackColor)
        textView.invalidate()
    }

    /** A translucent opposite-tone backing keeps both white and black text readable. */
    fun candidateBackground(prefs: LiquidGlassPrefs): Int {
        val foreground = when (prefs.textColorMode) {
            1 -> Color.BLACK
            2 -> prefs.textCustomColor
            else -> Color.WHITE
        }
        val lum = (0.2126f * Color.red(foreground) + 0.7152f * Color.green(foreground) + 0.0722f * Color.blue(foreground)) / 255f
        val alpha = (18 + prefs.bgDarken.coerceIn(0f, 1f) * 72f).toInt()
        return if (lum >= 0.5f) Color.argb(alpha, 0, 0, 0) else Color.argb(alpha, 255, 255, 255)
    }
}
