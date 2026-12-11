package com.yuyan.imemodule.ui.fragment.theme

import android.graphics.Color
import android.text.InputType
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import androidx.preference.SeekBarPreference
import androidx.preference.SwitchPreferenceCompat
import com.yuyan.imemodule.data.theme.ThemeManager
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.prefs.LiquidGlassPrefs
import com.yuyan.imemodule.prefs.behavior.SkbStyleMode
import com.yuyan.imemodule.singleton.EnvironmentSingleton
import com.yuyan.imemodule.ui.fragment.base.ManagedPreferenceFragment
import com.yuyan.imemodule.utils.KeyboardLoaderUtil
import com.yuyan.imemodule.utils.addCategory
import com.yuyan.imemodule.view.preference.ManagedPreference

private val skbStyleMode = ThemeManager.prefs.skbStyleMode

private val skbStyleModeListener = ManagedPreference.OnChangeListener<SkbStyleMode> { _, value ->
    when (value) {
        SkbStyleMode.Samsung -> AppPrefs.getInstance().keyboardSetting.abcNumberLine.setValue(true)
        else -> AppPrefs.getInstance().keyboardSetting.abcNumberLine.setValue(false)
    }
    EnvironmentSingleton.instance.initData()
    KeyboardLoaderUtil.instance.clearKeyboardMap()
    KeyboardManager.instance.clearKeyboard()
}

class ThemeSettingsFragment : ManagedPreferenceFragment(ThemeManager.prefs) {

    private lateinit var glass: LiquidGlassPrefs

    override fun onCreatePreferences(savedInstanceState: android.os.Bundle?, rootKey: String?) {
        glass = LiquidGlassPrefs.get(requireContext())
        super.onCreatePreferences(savedInstanceState, rootKey)
    }

    override fun onPreferenceUiCreated(screen: PreferenceScreen) {
        super.onPreferenceUiCreated(screen)
        // Keep all Liquid Glass controls in the original Theme > Theme settings page.
        screen.addCategory("液态玻璃特效") {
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
            addGlassSlider("模糊半径", "glass_blur_ui", 0, 60, glass.glassBlur.toInt()) { glass.glassBlur = it.toFloat() }
            addGlassSlider("玻璃填充透明度", "glass_bg_alpha_ui", 0, 50, (glass.glassBgAlpha * 100).toInt()) { glass.glassBgAlpha = it / 100f }
            addGlassSlider("描边透明度", "glass_border_alpha_ui", 0, 100, (glass.borderAlpha * 100).toInt()) { glass.borderAlpha = it / 100f }
            addGlassSlider("描边宽度（dp）", "glass_border_width_ui", 0, 30, (glass.borderWidth * 10).toInt()) { glass.borderWidth = it / 10f }
            addGlassSlider("边缘高光", "glass_highlight_ui", 0, 20, (glass.highlight * 10).toInt()) { glass.highlight = it / 10f }
            addGlassSlider("阴影柔和度（dp）", "glass_shadow_blur_ui", 0, 30, glass.shadowBlur.toInt()) { glass.shadowBlur = it.toFloat() }
            addGlassSlider("按键圆角（dp）", "glass_key_radius_ui", 8, 40, glass.keyRadius.toInt()) { glass.keyRadius = it.toFloat() }
            addGlassSlider("按键间距（dp）", "glass_key_gap_ui", 0, 16, glass.keyGap.toInt()) { glass.keyGap = it.toFloat() }
            addGlassSlider("按键可视高度（dp）", "glass_key_height_ui", 36, 60, glass.keyHeight.toInt()) { glass.keyHeight = it.toFloat() }
            addGlassSlider("按压反馈强度", "glass_press_strength_ui", 0, 100, (glass.pressStrength * 100).toInt()) { glass.pressStrength = it / 100f }
            addGlassSlider("按键文字大小（sp）", "glass_key_font_size_ui", 14, 24, glass.keyFontSize.toInt()) { glass.keyFontSize = it.toFloat() }
            addGlassSlider("文字对比度增强", "glass_text_contrast_ui", 0, 100, (glass.textContrast * 100).toInt()) { glass.textContrast = it / 100f }
            addGlassSlider("背景暗度", "glass_bg_darken_ui", 0, 100, (glass.bgDarken * 100).toInt()) { glass.bgDarken = it / 100f }

            addPreference(Preference(context).apply {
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
            })
            addPreference(Preference(context).apply {
                key = "liquid_glass_text_custom_color_ui"
                title = "自定义文字颜色（Hex）"
                isPersistent = false
                summary = String.format("#%08X", glass.textCustomColor)
                setOnPreferenceClickListener {
                    showCustomColorDialog()
                    true
                }
            })
        }
    }

    private fun PreferenceGroup.addGlassSlider(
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
                        7, 9 -> Color.parseColor(raw)
                        else -> throw IllegalArgumentException("Expected #RRGGBB or #AARRGGBB")
                    }
                }.getOrNull()
                if (color != null) {
                    glass.textCustomColor = color
                    glass.textColorMode = 2
                    findPreference<Preference>("liquid_glass_text_color_mode_ui")?.summary = textColorModeLabel(2)
                    findPreference<Preference>("liquid_glass_text_custom_color_ui")?.summary = String.format("#%08X", color)
                } else {
                    editor.error = "颜色格式应为 #RRGGBB 或 #AARRGGBB"
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onStart() {
        super.onStart()
        skbStyleMode.registerOnChangeListener(skbStyleModeListener)
    }

    override fun onStop() {
        super.onStop()
        skbStyleMode.unregisterOnChangeListener(skbStyleModeListener)
    }
}
