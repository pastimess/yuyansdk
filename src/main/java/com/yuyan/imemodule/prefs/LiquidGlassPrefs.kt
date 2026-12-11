package com.yuyan.imemodule.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Liquid Glass appearance preferences. All reads are defensive and all values are clamped
 * to the documented range so missing/corrupt preferences never break keyboard startup.
 */
class LiquidGlassPrefs private constructor(context: Context) {
    private val preferences: SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
    private val listeners = CopyOnWriteArraySet<() -> Unit>()
    private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key in ALL_KEYS) listeners.forEach { it.invoke() }
    }

    init { preferences.registerOnSharedPreferenceChangeListener(preferenceListener) }

    var isEnabled: Boolean
        get() = preferences.getBoolean(KEY_ENABLED, true)
        set(value) = preferences.edit().putBoolean(KEY_ENABLED, value).apply()

    var glassBlur: Float
        get() = float(KEY_BLUR, 24f, 0f, 60f)
        set(value) = putFloat(KEY_BLUR, value, 0f, 60f)
    var glassBgAlpha: Float
        get() = float(KEY_BG_ALPHA, 0.08f, 0f, 0.5f)
        set(value) = putFloat(KEY_BG_ALPHA, value, 0f, 0.5f)
    var borderAlpha: Float
        get() = float(KEY_BORDER_ALPHA, 0.6f, 0f, 1f)
        set(value) = putFloat(KEY_BORDER_ALPHA, value, 0f, 1f)
    var borderWidth: Float
        get() = float(KEY_BORDER_WIDTH, 1.5f, 0f, 3f)
        set(value) = putFloat(KEY_BORDER_WIDTH, value, 0f, 3f)
    var highlight: Float
        get() = float(KEY_HIGHLIGHT, 1f, 0f, 2f)
        set(value) = putFloat(KEY_HIGHLIGHT, value, 0f, 2f)
    var shadowBlur: Float
        get() = float(KEY_SHADOW_BLUR, 16f, 0f, 30f)
        set(value) = putFloat(KEY_SHADOW_BLUR, value, 0f, 30f)
    var keyRadius: Float
        get() = float(KEY_KEY_RADIUS, 20f, 8f, 40f)
        set(value) = putFloat(KEY_KEY_RADIUS, value, 8f, 40f)
    var keyGap: Float
        get() = float(KEY_KEY_GAP, 8f, 0f, 16f)
        set(value) = putFloat(KEY_KEY_GAP, value, 0f, 16f)
    var keyHeight: Float
        get() = float(KEY_KEY_HEIGHT, 48f, 36f, 60f)
        set(value) = putFloat(KEY_KEY_HEIGHT, value, 36f, 60f)
    var pressStrength: Float
        get() = float(KEY_PRESS_STRENGTH, 0.8f, 0f, 1f)
        set(value) = putFloat(KEY_PRESS_STRENGTH, value, 0f, 1f)
    var keyFontSize: Float
        get() = float(KEY_FONT_SIZE, 18f, 14f, 24f)
        set(value) = putFloat(KEY_FONT_SIZE, value, 14f, 24f)
    var textContrast: Float
        get() = float(KEY_TEXT_CONTRAST, 0.8f, 0f, 1f)
        set(value) = putFloat(KEY_TEXT_CONTRAST, value, 0f, 1f)
    var bgDarken: Float
        get() = float(KEY_BG_DARKEN, 0.1f, 0f, 1f)
        set(value) = putFloat(KEY_BG_DARKEN, value, 0f, 1f)

    var textColorMode: Int
        get() = preferences.getInt(KEY_TEXT_COLOR_MODE, 0).coerceIn(0, 5)
        set(value) = preferences.edit().putInt(KEY_TEXT_COLOR_MODE, value.coerceIn(0, 3)).apply()
    var textCustomColor: Int
        get() = preferences.getInt(KEY_TEXT_CUSTOM_COLOR, 0xFFFFFFFF.toInt())
        set(value) = preferences.edit().putInt(KEY_TEXT_CUSTOM_COLOR, value).apply()

    fun addOnChangedListener(listener: () -> Unit) { listeners.add(listener) }
    fun removeOnChangedListener(listener: () -> Unit) { listeners.remove(listener) }

    private fun float(key: String, fallback: Float, min: Float, max: Float): Float =
        runCatching { preferences.getFloat(key, fallback) }.getOrDefault(fallback).coerceIn(min, max)

    private fun putFloat(key: String, value: Float, min: Float, max: Float) {
        preferences.edit().putFloat(key, value.coerceIn(min, max)).apply()
    }

    companion object {
        private const val KEY_ENABLED = "liquid_glass_enabled"
        private const val KEY_BLUR = "liquid_glass_blur"
        private const val KEY_BG_ALPHA = "liquid_glass_bg_alpha"
        private const val KEY_BORDER_ALPHA = "liquid_glass_border_alpha"
        private const val KEY_BORDER_WIDTH = "liquid_glass_border_width"
        private const val KEY_HIGHLIGHT = "liquid_glass_highlight"
        private const val KEY_SHADOW_BLUR = "liquid_glass_shadow_blur"
        private const val KEY_KEY_RADIUS = "liquid_glass_key_radius"
        private const val KEY_KEY_GAP = "liquid_glass_key_gap"
        private const val KEY_KEY_HEIGHT = "liquid_glass_key_height"
        private const val KEY_PRESS_STRENGTH = "liquid_glass_press_strength"
        private const val KEY_FONT_SIZE = "liquid_glass_font_size"
        private const val KEY_TEXT_CONTRAST = "liquid_glass_text_contrast"
        private const val KEY_BG_DARKEN = "liquid_glass_bg_darken"
        private const val KEY_TEXT_COLOR_MODE = "liquid_glass_text_color_mode"
        private const val KEY_TEXT_CUSTOM_COLOR = "liquid_glass_text_custom_color"
        private val ALL_KEYS = setOf(
            KEY_ENABLED, KEY_BLUR, KEY_BG_ALPHA, KEY_BORDER_ALPHA, KEY_BORDER_WIDTH,
            KEY_HIGHLIGHT, KEY_SHADOW_BLUR, KEY_KEY_RADIUS, KEY_KEY_GAP, KEY_KEY_HEIGHT,
            KEY_PRESS_STRENGTH, KEY_FONT_SIZE, KEY_TEXT_CONTRAST, KEY_BG_DARKEN,
            KEY_TEXT_COLOR_MODE, KEY_TEXT_CUSTOM_COLOR
        )
        @Volatile private var instance: LiquidGlassPrefs? = null
        fun get(context: Context): LiquidGlassPrefs =
            instance ?: synchronized(this) {
                instance ?: LiquidGlassPrefs(context).also { instance = it }
            }
    }
}
