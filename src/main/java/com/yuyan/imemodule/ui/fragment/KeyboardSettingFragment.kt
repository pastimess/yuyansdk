package com.yuyan.imemodule.ui.fragment

import android.graphics.Color
import android.text.InputType
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.preference.Preference
import androidx.preference.ListPreference
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceScreen
import androidx.preference.SeekBarPreference
import androidx.preference.SwitchPreferenceCompat
import com.yuyan.imemodule.application.CustomConstant
import com.yuyan.imemodule.data.flower.FlowerTypefaceMode
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.prefs.LiquidGlassPrefs
import com.yuyan.imemodule.singleton.EnvironmentSingleton
import com.yuyan.imemodule.ui.fragment.base.ManagedPreferenceFragment
import com.yuyan.imemodule.utils.KeyboardLoaderUtil
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.utils.addCategory
import com.yuyan.imemodule.view.preference.LiquidGlassPreviewPreference

class KeyboardSettingFragment : ManagedPreferenceFragment(AppPrefs.getInstance().keyboardSetting) {

    private lateinit var glass: LiquidGlassPrefs

    override fun onCreatePreferences(savedInstanceState: android.os.Bundle?, rootKey: String?) {
        glass = LiquidGlassPrefs.get(requireContext())
        super.onCreatePreferences(savedInstanceState, rootKey)
    }

    override fun onPreferenceUiCreated(screen: PreferenceScreen) {
        super.onPreferenceUiCreated(screen)
        screen.addPreference(LiquidGlassPreviewPreference(requireContext(), glass))
        screen.addCategory("花漾字默认与自定义") {
            val flowerModes = arrayOf("火星文", "花藤字", "凌乱字", "发芽字", "雾霾字", "禁止查阅", "长草字", "起风了", "自定义花漾字", "关闭")
            val flowerValues = arrayOf(
                FlowerTypefaceMode.Mars.name, FlowerTypefaceMode.FlowerVine.name,
                FlowerTypefaceMode.Messy.name, FlowerTypefaceMode.Germinate.name,
                FlowerTypefaceMode.Fog.name, FlowerTypefaceMode.ProhibitAccess.name,
                FlowerTypefaceMode.Grass.name, FlowerTypefaceMode.Wind.name,
                FlowerTypefaceMode.Custom.name, FlowerTypefaceMode.Disabled.name
            )
            addPreference(ListPreference(context).apply {
                key = "flower_typeface_default"
                title = "默认花漾字字体"
                entries = flowerModes
                entryValues = flowerValues
                setDefaultValue(FlowerTypefaceMode.Mars.name)
                value = CustomConstant.defaultFlowerTypeface.name
                setOnPreferenceChangeListener { _, newValue ->
                    runCatching { FlowerTypefaceMode.valueOf(newValue.toString()) }
                        .getOrNull()?.let { CustomConstant.defaultFlowerTypeface = it }
                    true
                }
            })
            addPreference(EditTextPreference(context).apply {
                key = "flower_custom_prefix"
                title = "自定义花漾字前缀"
                dialogTitle = "输入每段文字前缀"
                setDefaultValue("")
                summary = "可留空，例如：꧁"
            })
            addPreference(EditTextPreference(context).apply {
                key = "flower_custom_separator"
                title = "自定义花漾字分隔符"
                dialogTitle = "输入字符间分隔符"
                setDefaultValue("")
                summary = "可留空，例如：҉"
            })
            addPreference(EditTextPreference(context).apply {
                key = "flower_custom_suffix"
                title = "自定义花漾字后缀"
                dialogTitle = "输入每段文字后缀"
                setDefaultValue("")
                summary = "可留空，例如：꧂"
            })
        }
        screen.addCategory("液态玻璃 · 特效总控") {
            addPreference(SwitchPreferenceCompat(context).apply {
                key = "liquid_glass_enabled_ui"
                title = "启用液态玻璃"
                isPersistent = false
                isChecked = glass.isEnabled
                setOnPreferenceChangeListener { _, value ->
                    glass.isEnabled = value as Boolean
                    true
                }
            })
        }
        screen.addCategory("玻璃材质") {
            addGlassSlider( "模糊半径", "glass_blur_ui", 0, 60, glass.glassBlur.toInt()) { glass.glassBlur = it.toFloat() }
            addGlassSlider( "玻璃填充透明度", "glass_bg_alpha_ui", 0, 50, (glass.glassBgAlpha * 100).toInt()) { glass.glassBgAlpha = it / 100f }
            addGlassSlider( "描边透明度", "glass_border_alpha_ui", 0, 100, (glass.borderAlpha * 100).toInt()) { glass.borderAlpha = it / 100f }
            addGlassSlider( "描边宽度（dp）", "glass_border_width_ui", 0, 30, (glass.borderWidth * 10).toInt()) { glass.borderWidth = it / 10f }
            addGlassSlider( "边缘高光", "glass_highlight_ui", 0, 20, (glass.highlight * 10).toInt()) { glass.highlight = it / 10f }
            addGlassSlider( "内外阴影柔和度（dp）", "glass_shadow_blur_ui", 0, 30, glass.shadowBlur.toInt()) { glass.shadowBlur = it.toFloat() }
            addGlassSlider( "按键圆角（dp）", "glass_key_radius_ui", 8, 40, glass.keyRadius.toInt()) { glass.keyRadius = it.toFloat() }
        }
        screen.addCategory("键盘观感") {
            addGlassSlider( "按键间距（dp）", "glass_key_gap_ui", 0, 16, glass.keyGap.toInt()) { glass.keyGap = it.toFloat() }
            addGlassSlider( "按键高度（dp，保留布局尺寸）", "glass_key_height_ui", 36, 60, glass.keyHeight.toInt()) { glass.keyHeight = it.toFloat() }
            addGlassSlider( "按压反馈强度", "glass_press_strength_ui", 0, 100, (glass.pressStrength * 100).toInt()) { glass.pressStrength = it / 100f }
            addGlassSlider( "按键文字大小（sp）", "glass_key_font_size_ui", 14, 24, glass.keyFontSize.toInt()) { glass.keyFontSize = it.toFloat() }
        }
        screen.addCategory("背景与可读性") {
            addGlassSlider( "文字对比度增强", "glass_text_contrast_ui", 0, 100, (glass.textContrast * 100).toInt()) { glass.textContrast = it / 100f }
            addGlassSlider( "背景暗度", "glass_bg_darken_ui", 0, 100, (glass.bgDarken * 100).toInt()) { glass.bgDarken = it / 100f }
        }
        screen.addCategory("文字色彩") {
            val mode = Preference(context).apply {
                key = "liquid_glass_text_color_mode_ui"
                title = "文字颜色模式"
                isPersistent = false
                summary = textColorModeLabel(glass.textColorMode)
                setOnPreferenceClickListener {
                    val labels = arrayOf("纯白", "纯黑", "自定义纯色", "七彩霓虹渐变", "赛博朋克渐变", "糖果渐变")
                    AlertDialog.Builder(context)
                        .setTitle("选择文字颜色")
                        .setSingleChoiceItems(labels, glass.textColorMode) { dialog, which ->
                            glass.textColorMode = which
                            summary = textColorModeLabel(which)
                            dialog.dismiss()
                            if (which == 2) showCustomColorDialog()
                        }
                        .setNegativeButton(android.R.string.cancel, null)
                        .show()
                    true
                }
            }
            addPreference(mode)
            val custom = Preference(context).apply {
                title = "自定义文字颜色（Hex）"
                summary = String.format("#%08X", glass.textCustomColor)
                isPersistent = false
                setOnPreferenceClickListener {
                    showCustomColorDialog()
                    true
                }
            }
            addPreference(custom)
        }
    }

    private fun androidx.preference.PreferenceGroup.addGlassSlider(
        titleText: String,
        preferenceKey: String,
        minValue: Int,
        maxValue: Int,
        initialValue: Int,
        onValue: (Int) -> Unit
    ) {
        addPreference(SeekBarPreference(context).apply {
            key = preferenceKey
            title = titleText
            min = minValue
            max = maxValue
            setDefaultValue(initialValue.coerceIn(minValue, maxValue))
            value = initialValue.coerceIn(minValue, maxValue)
            showSeekBarValue = true
            updatesContinuously = true
            isPersistent = false
            setOnPreferenceChangeListener { _, newValue ->
                (newValue as? Int)?.let(onValue)
                true
            }
        })
    }

    private fun textColorModeLabel(mode: Int): String =
        arrayOf("纯白", "纯黑", "自定义纯色", "七彩霓虹渐变", "赛博朋克渐变", "糖果渐变").getOrElse(mode) { "纯白" }

    private fun showCustomColorDialog() {
        val editor = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            setText(String.format("#%08X", glass.textCustomColor))
            hint = "#FFFFFFFF"
        }
        AlertDialog.Builder(requireContext())
            .setTitle("输入 ARGB Hex 颜色")
            .setView(editor)
            .setPositiveButton("应用") { _, _ ->
                val raw = editor.text.toString().trim()
                val color = runCatching {
                    when (raw.length) {
                        7 -> Color.parseColor(raw)
                        9 -> Color.parseColor(raw)
                        else -> throw IllegalArgumentException("Expected #RRGGBB or #AARRGGBB")
                    }
                }.getOrNull()
                if (color != null) {
                    glass.textCustomColor = color
                    glass.textColorMode = 2
                } else {
                    editor.error = "颜色格式应为 #RRGGBB 或 #AARRGGBB"
                    showCustomColorDialog()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onStop() {
        super.onStop()
        EnvironmentSingleton.instance.initData()
        KeyboardLoaderUtil.instance.clearKeyboardMap()
        KeyboardManager.instance.clearKeyboard()
    }
}
