package com.yuyan.imemodule.application

import com.yuyan.imemodule.data.flower.FlowerTypefaceMode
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

    // 本项目所有者与官方反馈入口统一指向 pastimess 的 GitHub 仓库
    const val YUYAN_IME_REPO = "https://github.com/pastimess/YuyanIme-android"
    const val LICENSE_URL = "https://github.com/pastimess/YuyanIme-android/blob/master/LICENSE"
    const val FEEDBACK_TXC_REPO = "https://github.com/pastimess/YuyanIme-android/issues"

    // 花漾字状态：当前启用模式与上次选择模式分开保存，关闭后再次开启恢复上次选择
    var flowerTypeface = FlowerTypefaceMode.Disabled
        private set
    var lastFlowerTypeface = FlowerTypefaceMode.Mars
        private set

    fun restoreFlowerTypefacePreferences() {
        val prefs = AppPrefs.getInstance().internal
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