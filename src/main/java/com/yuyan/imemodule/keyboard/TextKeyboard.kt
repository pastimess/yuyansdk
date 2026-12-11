package com.yuyan.imemodule.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Paint
import android.graphics.Paint.FontMetricsInt
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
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
import com.yuyan.imemodule.prefs.LiquidGlassPrefs
import com.yuyan.imemodule.prefs.LiquidGlassTextStyle
import com.yuyan.imemodule.service.DictDecoder
import com.yuyan.imemodule.singleton.EnvironmentSingleton.Companion.instance
import kotlin.math.max
import kotlin.math.min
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
    private val glassPrefs = LiquidGlassPrefs.get(context ?: throw IllegalArgumentException("TextKeyboard requires a context"))
    private val glassBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glassBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glassHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glassOverlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var rainbowTextShader: Shader? = null
    private var rainbowShaderWidth = 0
    private val glassChangedListener: () -> Unit = {
        mKeyboardChanged = true
        invalidateKey()
    }

    /**
     * 构造方法
     */
    init {
        mPaint.isAntiAlias = true
        mFmi = mPaint.fontMetricsInt
        keyboardFontBold = prefs.keyboardFontBold.getValue()
        keyboardSymbol = prefs.keyboardSymbol.getValue()
        keyboardMnemonic = AppPrefs.getInstance().keyboardSetting.keyboardMnemonic.getValue()
        glassPrefs.addOnChangedListener(glassChangedListener)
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
            mNormalKeyTextSize = env.keyTextSize
            mNormalKeyTextSizeSmall = env.keyTextSmallSize
            val keyXMargin = mSoftKeyboard!!.keyXMargin
            val keyYMargin = if(skbStyleMode == SkbStyleMode.Google && InputModeSwitcher.isQwert) mSoftKeyboard!!.keyYMargin * 1.5
                else mSoftKeyboard!!.keyYMargin
            for (softKeys in mSoftKeyboard!!.mKeyRows) {
                for (softKey in softKeys) {
                    // Drawing-only guards: do not alter row geometry, measurement, or layout.
                    if (softKey == null) continue
                    if (softKey.width() <= 0 || softKey.height() <= 0) continue

                    // A true empty spacer has no drawable content; skip only its draw pass.
                    // code == 0 alone is NOT enough: Unicode/text keys can also use code 0.
                    if (softKey.isSpacer) continue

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
        // Geometry guard only. Never filter a key because its label is empty.
        if (softKey.width() <= 0 || softKey.height() <= 0 ||
            softKey.mRight <= softKey.mLeft || softKey.mBottom <= softKey.mTop) return
        // Only suppress glass decoration for a true empty layout spacer.
        // Keep the cell and its key-dispatch path intact.
        if (!softKey.isSpacer) {
            val glassEnabled = glassPrefs.isEnabled
            val density = resources.displayMetrics.density
            val gap = if (glassEnabled) glassPrefs.keyGap * density else 0f
            val availableHeight = (softKey.height() - keyYMargin * 2).toFloat().coerceAtLeast(0f)
            // keyHeight affects only the visible glass cap; hit boxes and keyboard measurements stay intact.
            val visualHeight = if (glassEnabled) min(availableHeight, glassPrefs.keyHeight * density) else availableHeight
            val verticalInset = ((availableHeight - visualHeight) / 2f).coerceAtLeast(0f)
            val left = softKey.mLeft + keyXMargin + gap / 2f
            val top = softKey.mTop + keyYMargin + verticalInset + gap / 2f
            val right = softKey.mRight - keyXMargin - gap / 2f
            val bottom = softKey.mBottom - keyYMargin - verticalInset - gap / 2f
            // Invalid visual bounds suppress only the glass decoration, never the key label/action.
            if (right > left && bottom > top) {
            val radius = if (glassEnabled) glassPrefs.keyRadius * resources.displayMetrics.density else 20f * resources.displayMetrics.density
            val pressed = softKey.pressed || (mService?.hasSelection == true && softKey.code == InputModeSwitcher.USER_KEYCODE_SELECT_MODE)
            val pressBoost = if (glassEnabled && pressed) glassPrefs.pressStrength * 0.22f else 0f
            val corner = RectF(left, top, right, bottom)
    
            glassBackgroundPaint.style = Paint.Style.FILL
            glassBackgroundPaint.color = if (glassEnabled) Color.argb(
                ((glassPrefs.glassBgAlpha + pressBoost).coerceIn(0f, 0.72f) * 255).toInt(), 255, 255, 255
    ) else if (pressed) Color.argb(48, 255, 255, 255) else Color.argb(20, 255, 255, 255)
            glassBackgroundPaint.clearShadowLayer()
            if (glassEnabled && glassPrefs.shadowBlur > 0f) {
                glassBackgroundPaint.setShadowLayer(
                    glassPrefs.shadowBlur * resources.displayMetrics.density, 0f,
                    resources.displayMetrics.density * 1.5f, Color.argb(72, 0, 0, 0)
                )
            }
            canvas.drawRoundRect(corner, radius, radius, glassBackgroundPaint)
            glassBackgroundPaint.clearShadowLayer()
    
            glassOverlayPaint.style = Paint.Style.FILL
            glassOverlayPaint.color = Color.argb(if (glassEnabled) (glassPrefs.bgDarken * 255f).toInt().coerceIn(0, 255) else 0, 0, 0, 0)
            canvas.drawRoundRect(corner, radius, radius, glassOverlayPaint)
            if (glassEnabled && glassPrefs.shadowBlur > 0f) {
                val fadeHeight = (glassPrefs.shadowBlur * resources.displayMetrics.density).coerceAtMost(bottom - top)
                glassOverlayPaint.shader = LinearGradient(
                    0f, bottom - fadeHeight, 0f, bottom,
                    intArrayOf(Color.TRANSPARENT, Color.argb(92, 0, 0, 0)),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(corner, radius, radius, glassOverlayPaint)
                glassOverlayPaint.shader = null
            }
            if (glassEnabled && pressed) {
                glassOverlayPaint.color = Color.argb((glassPrefs.pressStrength * 42f).toInt(), 255, 255, 255)
                canvas.drawRoundRect(corner, radius, radius, glassOverlayPaint)
            }
    
            val highlightAlpha = if (glassEnabled) (glassPrefs.highlight * 72f).toInt().coerceIn(0, 144) else 0
            if (highlightAlpha > 0) {
                glassHighlightPaint.style = Paint.Style.FILL
                glassHighlightPaint.shader = LinearGradient(
                    0f, top, 0f, top + (bottom - top) * 0.30f,
                    intArrayOf(Color.argb(highlightAlpha, 255, 255, 255), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(corner, radius, radius, glassHighlightPaint)
                glassHighlightPaint.shader = null
            }
            if (glassEnabled && glassPrefs.borderWidth > 0f && glassPrefs.borderAlpha > 0f) {
                glassBorderPaint.style = Paint.Style.STROKE
                glassBorderPaint.strokeWidth = glassPrefs.borderWidth * resources.displayMetrics.density
                glassBorderPaint.color = Color.argb((glassPrefs.borderAlpha * 255).toInt(), 255, 255, 255)
                canvas.drawRoundRect(corner, radius, radius, glassBorderPaint)
            }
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
        val textColor = resolveGlassTextColor()
        if(softKey.code == KeyEvent.KEYCODE_SHIFT_LEFT && InputModeSwitcher.isChinese && !InputDispatcher.isFinish){
            keyLabel = "分词"
            keyIcon = null
        }
        if (keyboardSymbol && !TextUtils.isEmpty(keyLabelSmall)) {
            applyGlassTextPaint()
            mPaint.setTypeface(Typeface.DEFAULT)
            if(skbStyleMode == SkbStyleMode.Samsung)mPaint.alpha = 128
            mPaint.textSize = glassPrefs.keyFontSize * resources.displayMetrics.scaledDensity * 0.62f
            val x = when(prefs.skbStyleMode.getValue()){
                SkbStyleMode.Yuyan -> softKey.mLeft + (softKey.width() - mPaint.measureText(keyLabelSmall)) / 2.0f
                SkbStyleMode.Samsung -> softKey.mRight - mPaint.measureText(keyLabelSmall) - keyXMargin * 2
                SkbStyleMode.Google -> softKey.mRight - mPaint.measureText(keyLabelSmall) - keyXMargin * 2
            }
            val y = softKey.mTop + weightHeigth * 1.1f
            canvas.drawText(keyLabelSmall, x, y, mPaint)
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
            keyIcon.setBounds(softKey.mLeft + marginLeft, softKey.mTop + marginTop, softKey.mRight - marginRight, softKey.mBottom - marginBottom)
            val iconBounds = RectF(
                (softKey.mLeft + marginLeft).toFloat(), (softKey.mTop + marginTop).toFloat(),
                (softKey.mRight - marginRight).toFloat(), (softKey.mBottom - marginBottom).toFloat()
            )
            if (glassPrefs.textColorMode in 3..5) {
                // Render the drawable as an alpha mask so gradient modes cover function-key icons too.
                val layer = canvas.saveLayer(iconBounds, null)
                keyIcon.setTint(Color.WHITE)
                keyIcon.draw(canvas)
                applyGlassTextPaint()
                mPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                canvas.drawRect(iconBounds, mPaint)
                mPaint.xfermode = null
                canvas.restoreToCount(layer)
            } else {
                keyIcon.setTint(resolveGlassTextColor())
                keyIcon.draw(canvas)
            }
        } else if (!TextUtils.isEmpty(keyLabel)) { //Label位于中间
            applyGlassTextPaint()
            if(keyboardFontBold) mPaint.typeface = Typeface.DEFAULT_BOLD
            mPaint.textSize = glassPrefs.keyFontSize * resources.displayMetrics.scaledDensity
            val x = softKey.mLeft + (softKey.width() - mPaint.measureText(keyLabel)) / 2.0f
            val fontHeight = mFmi.bottom - mFmi.top
            val y = if(keyLabelSmall.isEmpty()) (softKey.mTop + softKey.mBottom) / 2.0f + fontHeight
            else  (softKey.mTop + softKey.mBottom) / 2.0f + fontHeight *1.5f
            canvas.drawText(keyLabel, x, y, mPaint)
        }
        if (keyboardMnemonic && !TextUtils.isEmpty(keyMnemonic)) {  //助记符位于中下方
            applyGlassTextPaint()
            mPaint.typeface = Typeface.DEFAULT
            mPaint.textSize = glassPrefs.keyFontSize * resources.displayMetrics.scaledDensity * 0.55f
            val x = softKey.mLeft + (softKey.width() - mPaint.measureText(keyMnemonic)) / 2.0f
            val y = softKey.mTop + weightHeigth * 3 + weightHeigth / 2.0f
            canvas.drawText(keyMnemonic, x, y, mPaint)
        }
    }

    private fun resolveGlassTextColor(): Int = LiquidGlassTextStyle.color(glassPrefs)

    private fun applyGlassTextPaint() {
        LiquidGlassTextStyle.apply(
            mPaint, glassPrefs,
            width.toFloat().coerceAtLeast(1f),
            height.toFloat().coerceAtLeast(1f),
            resources.displayMetrics.density,
            mActiveTheme.keyTextColor
        )
    }

    override fun onDetachedFromWindow() {
        glassPrefs.removeOnChangedListener(glassChangedListener)
        super.onDetachedFromWindow()
        closing()
    }

    override fun closing() {
        super.closing()
        mBuffer = null
        mCanvas = null
    }
}
