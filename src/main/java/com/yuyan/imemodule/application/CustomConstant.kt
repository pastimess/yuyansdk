package com.yuyan.imemodule.application

import androidx.preference.PreferenceManager
import com.yuyan.imemodule.data.flower.FlowerTypefaceMode
import com.yuyan.imemodule.data.flower.FlowerTypefaceStyleManager
import com.yuyan.imemodule.prefs.AppPrefs

/**
 * 用户自定义常量类
 */
object CustomConstant {
    var RIME_DICT_PATH = Launcher.instance.context.getExternalFilesDir("rime").toString()
    const val SCHEMA_ZH_T9 = "t9_pinyin" // 拼音九键
    const val SCHEMA_ZH_QWERTY = "pinyin" // 拼音全键
    const val SCHEMA_EN = "english"         // 英语方案
    const val SCHEMA_ZH_HANDWRITING = "handwriting" // 手写输入
    const val SCHEMA_ZH_DOUBLE_FLYPY = "double_pinyin_" // 小鹤双拼
    const val SCHEMA_ZH_DOUBLE_LX17 = "double_pinyin_ls17" // 乱序17双拼
    const val SCHEMA_ZH_STROKE = "stroke" // 五笔画
    const val CURRENT_RIME_DICT_DATA_VERSIOM = 20260325
    const val CURRENT_HANDWRITING_MODEL_VERSION = 20261105
    const val YUYAN_IME_REPO = "https://github.com/gurecn/YuyanIme"
    const val LICENSE_URL = "https://opensource.org/license/bsd-3-clause"
    const val FEEDBACK_TXC_REPO = "https://github.com/gurecn/YuyanIme/issues"

    // 花漾字状态：当前启用模式与上次选择模式分开保存，关闭后再次开启恢复上次选择
    var flowerTypeface = FlowerTypefaceMode.Disabled
        private set
    var lastFlowerTypeface = FlowerTypefaceMode.Mars
        private set

    fun restoreFlowerTypefacePreferences() {
        val prefs = AppPrefs.getInstance().internal
        val legacy = PreferenceManager.getDefaultSharedPreferences(Launcher.instance.context)

        // Migrate the previous release's saved default mode and simple custom decorations once.
        if (!legacy.contains("flower_typeface_mode")) {
            legacy.getString("flower_typeface_default", null)?.let { oldMode ->
                runCatching { FlowerTypefaceMode.valueOf(oldMode) }.getOrNull()?.let {
                    prefs.flowerTypefaceMode.setValue(it.name)
                }
            }
        }
        if (prefs.flowerTypefaceStyles.getValue() == "[]") {
            val prefix = legacy.getString("flower_custom_prefix", "").orEmpty()
            val separator = legacy.getString("flower_custom_separator", "").orEmpty()
            val suffix = legacy.getString("flower_custom_suffix", "").orEmpty()
            if (prefix.isNotEmpty() || separator.isNotEmpty() || suffix.isNotEmpty()) {
                val migratedId = FlowerTypefaceStyleManager.save(null, "旧版自定义", prefix, separator, suffix, "")
                FlowerTypefaceStyleManager.setDefault(migratedId)
            }
        }

        lastFlowerTypeface = runCatching {
            FlowerTypefaceMode.valueOf(prefs.flowerTypefaceMode.getValue())
        }.getOrDefault(FlowerTypefaceMode.Mars).let {
            if (it == FlowerTypefaceMode.Disabled) FlowerTypefaceMode.Mars else it
        }
        flowerTypeface = if (prefs.flowerTypefaceEnabled.getValue()) lastFlowerTypeface else FlowerTypefaceMode.Disabled
    }

    fun setFlowerTypeface(mode: FlowerTypefaceMode) {
        if (mode != FlowerTypefaceMode.Disabled) lastFlowerTypeface = mode
        flowerTypeface = mode
        val prefs = AppPrefs.getInstance().internal
        prefs.flowerTypefaceMode.setValue(lastFlowerTypeface.name)
        prefs.flowerTypefaceEnabled.setValue(mode != FlowerTypefaceMode.Disabled)
    }

    fun toggleFlowerTypeface() {
        setFlowerTypeface(if (flowerTypeface == FlowerTypefaceMode.Disabled) lastFlowerTypeface else FlowerTypefaceMode.Disabled)
    }
    // 剪切板/常用语界面锁定
    var lockClipBoardEnable = false
}