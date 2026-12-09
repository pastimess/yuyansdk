package com.yuyan.imemodule.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Paint.FontMetricsInt
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import com.yuyan.imemodule.data.theme.Theme
import com.yuyan.imemodule.data.theme.ThemeManager.activeTheme
import com.yuyan.imemodule.data.theme.ThemeManager.prefs
import com.yuyan.imemodule.entity.keyboard.SoftKey
import com.yuyan.imemodule.entity.keyboard.SoftKeyToggle
import com.yuyan.imemodule.entity.keyboard.SoftKeyboard
import com.yuyan.imemodule.manager.InputModeSwitcher
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.service.DictDecoder
import com.yuyan.imemodule.singleton.EnvironmentSingleton.Companion.instance
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.PI
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.yuyan.imemodule.prefs.behavior.SkbStyleMode
import com.yuyan.imemodule.service.InputDispatcher

/**
 * 软件盘视图
 */
open class TextKeyboard(context: Context?) : BaseKeyboardView(context){
    private var mKeyboardChanged = false
    private var mBuffer: Bitmap? = null
    private var mCanvas: Canvas? = null
    private var mNormalKeyTextSize = 0   //正常按键的文本大小
    private var mNormalKeyTextSizeSmall = 0  //正常按键的文本大小(小值)
    private val mPaint: Paint = Paint()   //绘制按键的画笔
    private val mFmi: FontMetricsInt
    private var isKeyBorder = false // 启用按键边框
    protected lateinit var mActiveTheme: Theme
    private var keyRadius = 0
    private var keyboardFontBold = false
    private var keyboardSymbol = false
    private var keyboardMnemonic = false
    protected var mDirtyRect = Rect()
    private var skbStyleMode: SkbStyleMode = prefs.skbStyleMode.getValue()

    /**
     * 构造方法
     */
    init {
        mPaint.isAntiAlias = true
        mFmi = mPaint.fontMetricsInt
        keyboardFontBold = prefs.keyboardFontBold.getValue()
        keyboardSymbol = prefs.keyboardSymbol.getValue()
        keyboardMnemonic = AppPrefs.getInstance().keyboardSetting.keyboardMnemonic.getValue()
    }

    /**
     * 设置键盘实体
     *
     * @param softSkb 键盘
     */
    override fun setSoftKeyboard(softSkb: SoftKeyboard) {
        super.setSoftKeyboard(softSkb)
        isKeyBorder = prefs.keyBorder.getValue()
        keyRadius = prefs.keyRadius.getValue()
        mActiveTheme = activeTheme
        mPaint.color = mActiveTheme.keyTextColor
        mKeyboardChanged = true
        invalidateView()
    }

    /**
     * 刷新按键状态
     */
    fun updateStates() {
        var softKey = mSoftKeyboard?.getKeyByCode(KeyEvent.KEYCODE_ENTER) as? SoftKeyToggle
        softKey?.enableToggleState(if (InputModeSwitcher.isPhrasesEditing) EditorInfo.IME_ACTION_DONE else InputModeSwitcher.mToggleStates.imeAction)
        softKey = mSoftKeyboard?.getKeyByCode(KeyEvent.KEYCODE_SHIFT_LEFT) as? SoftKeyToggle
        val isEnglishCell = AppPrefs.getInstance().input.abcSearchEnglishCell.getValue()
        softKey?.enableToggleState(InputModeSwitcher.mToggleStates.modifiers + if(isEnglishCell) 3 else 0)
        invalidateView()
    }

    /**
     * 重置主题
     */
    open fun setTheme(theme: Theme) {
        isKeyBorder = prefs.keyBorder.getValue()
        keyRadius = prefs.keyRadius.getValue()
        mActiveTheme = theme
        mPaint.color = mActiveTheme.keyTextColor
        invalidateView()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        var measuredWidth = 0
        var measuredHeight = 0
        if (null != mSoftKeyboard) {
            measuredWidth = instance.skbWidth +  paddingLeft + paddingRight
            measuredHeight = instance.skbHeight + paddingTop + paddingBottom
        }
        setMeasuredDimension(measuredWidth, measuredHeight)
    }

    private fun invalidateView() {
        requestLayout()
        invalidateKey()
    }

    public override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        mBuffer = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        mDirtyRect.union(0, 0, width, height)
        if (mDrawPending || mBuffer == null || mKeyboardChanged) {
            onBufferDraw()
        }
        canvas.drawBitmap(mBuffer!!, 0f, 0f, null)
        if (prefs.liquidGlassEnabled.getValue() && prefs.liquidGlassFlow.getValue() && prefs.liquidGlassOrb.getValue() > 0) {
            mDrawPending = true
            postInvalidateDelayed(500L)
        }
    }

    override fun onBufferDraw() {
        if (mBuffer == null || mKeyboardChanged) {
            if (mBuffer == null || mBuffer!!.width != width || mBuffer!!.height != height) {
                val width = max(1.0, width.toDouble()).toInt()
                val height = max(1.0, height.toDouble()).toInt()
                mBuffer = createBitmap(width, height)
                mCanvas = Canvas(mBuffer!!)
            }
            invalidateKey()
            mKeyboardChanged = false
        }
        if (mSoftKeyboard == null) return
        mCanvas!!.withSave {
            val canvas = mCanvas
            canvas?.clipRect(mDirtyRect)
            canvas?.drawColor(0x00000000, PorterDuff.Mode.CLEAR)
            val env = instance
            val glassEnabled = prefs.liquidGlassEnabled.getValue()
            val density = resources.displayMetrics.density
            val scaledDensity = resources.displayMetrics.scaledDensity
            mNormalKeyTextSize = if (glassEnabled) (prefs.liquidGlassFontScale.getValue() * scaledDensity).toInt() else env.keyTextSize
            mNormalKeyTextSizeSmall = if (glassEnabled) (mNormalKeyTextSize * 0.58f).toInt() else env.keyTextSmallSize
            val glassGap = if (glassEnabled) (prefs.liquidGlassKeyGap.getValue() * density / 2f).toInt() else 0
            val keyXMargin = mSoftKeyboard!!.keyXMargin + glassGap
            val glassGapY = glassGap
            val keyYMargin = (if(skbStyleMode == SkbStyleMode.Google && InputModeSwitcher.isQwert) mSoftKeyboard!!.keyYMargin * 1.5f
                else mSoftKeyboard!!.keyYMargin.toFloat()) + glassGapY.toFloat()
            if (glassEnabled) canvas?.let { drawLiquidGlassBackdrop(it) }
            for (softKeys in mSoftKeyboard!!.mKeyRows) {
                for (softKey in softKeys) {
                    canvas?.let { drawSoftKey(it, softKey, keyXMargin, keyYMargin.toInt()) }
                }
            }
            mCanvas!!
        }
        mDrawPending = false
        mDirtyRect.setEmpty()
    }

    /**
     * 在画布上画一个按键
     *
     * @param canvas     画布
     * @param softKey    需绘制的按键
     * @param keyXMargin 按键左右边间距
     * @param keyYMargin 按键上下边间距
     */
    private fun drawSoftKey(canvas: Canvas, softKey: SoftKey, keyXMargin: Int, keyYMargin: Int) {
        val bg = GradientDrawable()
        bg.shape = GradientDrawable.RECTANGLE
        val glassEnabled = prefs.liquidGlassEnabled.getValue()
        val activePressed = softKey.pressed || (mService?.hasSelection == true && softKey.code == InputModeSwitcher.USER_KEYCODE_SELECT_MODE)
        val background = when (softKey.code) {
            KeyEvent.KEYCODE_ENTER -> mActiveTheme.accentKeyBackgroundColor
            KeyEvent.KEYCODE_SPACE -> mActiveTheme.functionKeyBackgroundColor
            else -> mActiveTheme.keyBackgroundColor
        }
        val density = resources.displayMetrics.density
        val configuredHeight = prefs.liquidGlassKeyHeight.getValue() * density
        val visualHeight = if (glassEnabled) min(softKey.height().toFloat(), configuredHeight) else softKey.height().toFloat()
        val centerY = (softKey.mTop + softKey.mBottom) / 2f
        val top = centerY - visualHeight / 2f + keyYMargin
        val bottom = centerY + visualHeight / 2f - keyYMargin
        val bounds = RectF((softKey.mLeft + keyXMargin).toFloat(), top, (softKey.mRight - keyXMargin).toFloat(), bottom)
        val radius = if (glassEnabled) prefs.liquidGlassKeyRadius.getValue() * density else keyRadius.toFloat()
        if (glassEnabled) {
            val feedback = prefs.liquidGlassPressFeedback.getValue() / 100f
            val scale = if (activePressed) 1f - feedback * 0.045f else 1f
            canvas.save()
            canvas.scale(scale, scale, bounds.centerX(), bounds.centerY())
            drawLiquidGlassKey(canvas, bounds, background, activePressed, radius)
            canvas.restore()
        } else {
            bg.cornerRadius = keyRadius.toFloat()
            bg.setBounds(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt())
            if (activePressed) {
                bg.setColor(mActiveTheme.keyPressHighlightColor)
                bg.draw(canvas)
            } else if (isKeyBorder) {
                bg.setColor(background)
                bg.draw(canvas)
            } else if (softKey.code == KeyEvent.KEYCODE_ENTER) {
                bg.setColor(mActiveTheme.accentKeyBackgroundColor)
                bg.shape = GradientDrawable.OVAL
                val bgWidth = softKey.width() - keyXMargin
                val bgHeight = softKey.height() - keyYMargin
                val ovalRadius = min(bgWidth, bgHeight) * 3 / 4
                val keyMarginX = (bgWidth - ovalRadius) / 2
                val keyMarginY = (bgHeight - ovalRadius) / 2
                bg.setBounds(softKey.mLeft + keyMarginX, softKey.mTop + keyMarginY, softKey.mRight - keyMarginX, softKey.mBottom - keyMarginY)
                bg.draw(canvas)
            }
        }
        var keyLabel = if(skbStyleMode == SkbStyleMode.Google){
            if(InputModeSwitcher.isLower) softKey.keyLabel.lowercase() else softKey.keyLabel
        } else {
            if(InputModeSwitcher.isLower && InputModeSwitcher.isEnglish) softKey.keyLabel.lowercase() else softKey.keyLabel
        }
        val keyLabelSmall = softKey.getmKeyLabelSmall()
        val keyMnemonic = softKey.keyMnemonic
        var keyIcon = if(skbStyleMode == SkbStyleMode.Google && softKey.code == KeyEvent.KEYCODE_SPACE) null
            else if(skbStyleMode == SkbStyleMode.Google && softKey.code == InputModeSwitcher.USER_KEYCODE_CURSOR_DIRECTION && !DictDecoder.isCandidatesEmpty) null
            else softKey.keyIcon
        val weightHeigth = softKey.height() / 4f
        val textColor = if (glassEnabled && prefs.liquidGlassLightMode.getValue()) Color.rgb(22, 42, 62) else mActiveTheme.keyTextColor
        if(softKey.code == KeyEvent.KEYCODE_SHIFT_LEFT && InputModeSwitcher.isChinese && !InputDispatcher.isFinish){
            keyLabel = "分词"
            keyIcon = null
        }
        if (keyboardSymbol && !TextUtils.isEmpty(keyLabelSmall)) {
            mPaint.color = textColor
            mPaint.setTypeface(Typeface.DEFAULT)
            if(skbStyleMode == SkbStyleMode.Samsung)mPaint.alpha = 128
            mPaint.textSize = mNormalKeyTextSizeSmall.toFloat()
            val x = when(prefs.skbStyleMode.getValue()){
                SkbStyleMode.Yuyan -> softKey.mLeft + (softKey.width() - mPaint.measureText(keyLabelSmall)) / 2.0f
                SkbStyleMode.Samsung -> softKey.mRight - mPaint.measureText(keyLabelSmall) - keyXMargin * 2
                SkbStyleMode.Google -> softKey.mRight - mPaint.measureText(keyLabelSmall) - keyXMargin * 2
            }
            val y = softKey.mTop + weightHeigth * 1.1f
            if (glassEnabled) applyLiquidGlassTextShadow()
            canvas.drawText(keyLabelSmall, x, y, mPaint)
            mPaint.clearShadowLayer()
        }
        if (null != keyIcon) {
            var  intrinsicWidth = keyIcon.intrinsicWidth
            var  intrinsicHeight = keyIcon.intrinsicHeight
            while(softKey.width() < intrinsicWidth || softKey.height() < intrinsicHeight){
                intrinsicWidth /= 2
                intrinsicHeight /= 2
            }
            val marginLeft = (softKey.width() - intrinsicWidth) / 2
            val marginRight = softKey.width() - intrinsicWidth - marginLeft
            val marginTop = (softKey.height() - intrinsicHeight) / 2
            val marginBottom = softKey.height() - intrinsicHeight - marginTop
            keyIcon.setTint(textColor)
            keyIcon.setBounds(softKey.mLeft + marginLeft, softKey.mTop + marginTop, softKey.mRight - marginRight, softKey.mBottom - marginBottom)
            keyIcon.draw(canvas)
        } else if (!TextUtils.isEmpty(keyLabel)) { //Label位于中间
            mPaint.color = textColor
            if(keyboardFontBold) mPaint.typeface = Typeface.DEFAULT_BOLD
            mPaint.textSize =  mNormalKeyTextSize.toFloat()
            val x = softKey.mLeft + (softKey.width() - mPaint.measureText(keyLabel)) / 2.0f
            val fontHeight = mFmi.bottom - mFmi.top
            val y = if(keyLabelSmall.isEmpty()) (softKey.mTop + softKey.mBottom) / 2.0f + fontHeight
            else  (softKey.mTop + softKey.mBottom) / 2.0f + fontHeight *1.5f
            if (glassEnabled) applyLiquidGlassTextShadow()
            canvas.drawText(keyLabel, x, y, mPaint)
            mPaint.clearShadowLayer()
        }
        if (keyboardMnemonic && !TextUtils.isEmpty(keyMnemonic)) {  //助记符位于中下方
            mPaint.color = textColor
            mPaint.typeface = Typeface.DEFAULT
            mPaint.textSize = mNormalKeyTextSizeSmall.toFloat() * 0.7f
            val x = softKey.mLeft + (softKey.width() - mPaint.measureText(keyMnemonic)) / 2.0f
            val y = softKey.mTop + weightHeigth * 3 + weightHeigth / 2.0f
            if (glassEnabled) applyLiquidGlassTextShadow()
            canvas.drawText(keyMnemonic, x, y, mPaint)
            mPaint.clearShadowLayer()
        }
    }

    private fun drawLiquidGlassBackdrop(canvas: Canvas) {
        if (!prefs.liquidGlassEnabled.getValue()) return
        val darkness = prefs.liquidGlassDarkness.getValue().coerceIn(0, 60)
        if (darkness > 0) {
            val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((darkness * 1.15f).toInt().coerceIn(0, 150), 5, 14, 28)
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shade)
        }
        val strength = prefs.liquidGlassOrb.getValue().coerceIn(0, 100) / 100f
        if (strength <= 0f || width <= 0 || height <= 0) return
        val speed = prefs.liquidGlassOrbSpeed.getValue().coerceIn(10, 60) * 1000f
        val phase = if (prefs.liquidGlassFlow.getValue()) (SystemClock.uptimeMillis() % speed) / speed else 0f
        val x = width * (0.25f + 0.5f * (0.5f + 0.5f * sin(phase * 2f * PI).toFloat()) )
        val y = height * (0.22f + 0.35f * (0.5f + 0.5f * sin((phase + 0.28f) * 2f * PI).toFloat()) )
        val saturation = prefs.liquidGlassSaturation.getValue().coerceIn(100, 220) / 165f
        val blurSpread = prefs.liquidGlassBlur.getValue().coerceIn(0, 40) / 100f
        val alpha = (strength * 46f).toInt().coerceIn(0, 46)
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                x, y, max(width, height) * (0.48f + blurSpread),
                intArrayOf(
                    Color.argb(alpha, (126 * saturation).toInt().coerceIn(0, 255), 194, 255),
                    Color.argb(alpha / 3, 154, 164, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), orbPaint)
    }

    private fun drawLiquidGlassKey(canvas: Canvas, bounds: RectF, baseColor: Int, pressed: Boolean, radius: Float) {
        val configuredOpacity = prefs.liquidGlassOpacity.getValue().coerceIn(4, 24)
        val blur = prefs.liquidGlassBlur.getValue().coerceIn(0, 40)
        val riskyBackground = configuredOpacity < 12 || blur > 30 || prefs.liquidGlassDarkness.getValue() < 12
        val guard = prefs.liquidGlassOpacityGuard.getValue()
        val opacity = if (guard && riskyBackground) max(configuredOpacity, 17) else configuredOpacity
        val feedback = prefs.liquidGlassPressFeedback.getValue() / 100f
        val alpha = ((opacity / 100f) * 255f * if (pressed) (1f + feedback * 0.45f) else 1f).toInt().coerceIn(0, 150)
        val lightMode = prefs.liquidGlassLightMode.getValue()
        val color = if (lightMode) Color.rgb(235, 246, 255) else baseColor
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bounds.left, bounds.top, bounds.right, bounds.bottom,
                Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color)),
                Color.argb((alpha * 0.70f).toInt(), Color.red(color), Color.green(color), Color.blue(color)),
                Shader.TileMode.CLAMP
            )
            val inner = prefs.liquidGlassInnerShadow.getValue() * resources.displayMetrics.density
            if (inner > 0f) setShadowLayer(inner * 0.22f, 0f, inner * 0.10f, Color.argb(24, 0, 0, 0))
        }
        canvas.drawRoundRect(bounds, radius, radius, fill)
        fill.clearShadowLayer()
        fill.shader = null

        val highlightStrength = prefs.liquidGlassHighlight.getValue() / 100f
        val highlightAlpha = (highlightStrength * if (pressed) 118f else 78f).toInt()
        val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bounds.left, bounds.top, bounds.left, bounds.top + bounds.height() * 0.48f,
                Color.argb(highlightAlpha, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bounds.left + 1f, bounds.top + 1f, bounds.right - 1f, bounds.top + bounds.height() * 0.48f, radius, radius, highlight)

        val borderAlpha = prefs.liquidGlassBorderOpacity.getValue().coerceIn(0, 50)
        val borderWidth = prefs.liquidGlassBorderWidth.getValue() / 10f * resources.displayMetrics.density
        if (borderAlpha > 0 && borderWidth > 0f) {
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderWidth
                this.color = Color.argb((borderAlpha / 100f * 255f).toInt(), 255, 255, 255)
            }
            canvas.drawRoundRect(bounds, radius, radius, border)
        }
    }

    private fun applyLiquidGlassTextShadow() {
        val contrast = prefs.liquidGlassTextContrast.getValue().coerceIn(0, 100) / 100f
        val enabled = prefs.liquidGlassAutoShadow.getValue()
        val guard = prefs.liquidGlassOpacityGuard.getValue()
        val opacity = prefs.liquidGlassOpacity.getValue()
        val blur = prefs.liquidGlassBlur.getValue()
        val risky = opacity < 12 || blur > 30
        if (enabled || (guard && risky)) {
            val alpha = (70 + contrast * 150f + if (risky) 30f else 0f).toInt().coerceIn(0, 245)
            mPaint.setShadowLayer(1.2f + contrast * 2.8f, 0f, 0.8f, Color.argb(alpha, 0, 0, 0))
        }
    }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        closing()
    }

    override fun closing() {
        super.closing()
        mBuffer = null
        mCanvas = null
    }
}
