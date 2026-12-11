package com.yuyan.imemodule.application

import com.yuyan.imemodule.data.flower.FlowerTypefaceMode
import androidx.preference.PreferenceManager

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

    // 当前花漾字状态（当前会话）
    var flowerTypeface = FlowerTypefaceMode.Disabled

    private val flowerPrefs by lazy {
        PreferenceManager.getDefaultSharedPreferences(Launcher.instance.context)
    }

    /** 用户选择的默认花漾字，跨重启保存。 */
    var defaultFlowerTypeface: FlowerTypefaceMode
        get() = runCatching {
            FlowerTypefaceMode.valueOf(flowerPrefs.getString("flower_typeface_default", FlowerTypefaceMode.Mars.name)!!)
        }.getOrDefault(FlowerTypefaceMode.Mars)
        set(value) { flowerPrefs.edit().putString("flower_typeface_default", value.name).apply() }

    var customFlowerPrefix: String
        get() = flowerPrefs.getString("flower_custom_prefix", "") ?: ""
        set(value) { flowerPrefs.edit().putString("flower_custom_prefix", value).apply() }
    var customFlowerSeparator: String
        get() = flowerPrefs.getString("flower_custom_separator", "") ?: ""
        set(value) { flowerPrefs.edit().putString("flower_custom_separator", value).apply() }
    var customFlowerSuffix: String
        get() = flowerPrefs.getString("flower_custom_suffix", "") ?: ""
        set(value) { flowerPrefs.edit().putString("flower_custom_suffix", value).apply() }
    // 剪切板/常用语界面锁定
    var lockClipBoardEnable = false
}