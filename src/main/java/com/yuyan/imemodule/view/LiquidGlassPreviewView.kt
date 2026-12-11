package com.yuyan.imemodule.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import com.yuyan.imemodule.prefs.LiquidGlassPrefs
import com.yuyan.imemodule.prefs.LiquidGlassTextStyle

/** Live, standalone preview; updates while preferences are dragged in SettingsActivity. */
class LiquidGlassPreviewView(context: Context, private val prefs: LiquidGlassPrefs) : View(context) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val listener: () -> Unit = { postInvalidateOnAnimation() }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        prefs.addOnChangedListener(listener)
        contentDescription = "液态玻璃键盘实时预览"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d = resources.displayMetrics.density
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(0xFF202632.toInt())
        fill.color = Color.argb((prefs.glassBgAlpha * 255).toInt().coerceIn(0, 180), 255, 255, 255)
        fill.setShadowLayer(prefs.shadowBlur * d, 0f, 2f * d, 0x66000000)
        val gap = prefs.keyGap * d
        val radius = prefs.keyRadius * d
        val keyH = (prefs.keyHeight * d).coerceAtMost(h * 0.42f)
        val top = h * 0.43f
        val labels = arrayOf("Q", "W", "E", "空格", "↵")
        val widths = floatArrayOf(0.15f, 0.15f, 0.15f, 0.32f, 0.15f)
        var x = gap
        labels.forEachIndexed { index, label ->
            val keyW = (w - gap * 6f) * widths[index]
            val rect = RectF(x, top, x + keyW, top + keyH)
            canvas.drawRoundRect(rect, radius, radius, fill)
            fill.clearShadowLayer()
            stroke.style = Paint.Style.STROKE
            stroke.strokeWidth = prefs.borderWidth * d
            stroke.color = Color.argb((prefs.borderAlpha * 255).toInt().coerceIn(0,255), 255,255,255)
            canvas.drawRoundRect(rect, radius, radius, stroke)
            val mode = prefs.textColorMode
            text.textSize = prefs.keyFontSize * d * if (label.length > 1) 0.58f else 0.9f
            text.typeface = android.graphics.Typeface.DEFAULT_BOLD
            LiquidGlassTextStyle.apply(text, prefs, keyW, keyH, d)
            canvas.drawText(label, rect.centerX(), rect.centerY() - (text.ascent() + text.descent()) / 2f, text)
            x += keyW + gap
        }
        // Candidate strip sample
        fill.shader = null
        fill.clearShadowLayer()
        fill.style = Paint.Style.FILL
        fill.color = LiquidGlassTextStyle.candidateBackground(prefs)
        val candidate = RectF(gap, h * 0.12f, w - gap, h * 0.34f)
        canvas.drawRoundRect(candidate, 12f * d, 12f * d, fill)
        text.textSize = 15f * d
        text.typeface = android.graphics.Typeface.DEFAULT
        LiquidGlassTextStyle.apply(text, prefs, w - gap * 2f, candidate.height(), d)
        canvas.drawText("拼音  候选词  语燕", candidate.centerX(), candidate.centerY() - (text.ascent() + text.descent()) / 2f, text)
        fill.shader = null
        stroke.shader = null
    }

    override fun onDetachedFromWindow() {
        prefs.removeOnChangedListener(listener)
        super.onDetachedFromWindow()
    }
}
