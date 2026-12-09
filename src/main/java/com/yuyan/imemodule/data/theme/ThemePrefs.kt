package com.yuyan.imemodule.data.theme

import android.content.SharedPreferences
import androidx.annotation.StringRes
import com.yuyan.imemodule.R
import com.yuyan.imemodule.prefs.ManagedPreferenceCategory
import com.yuyan.imemodule.prefs.behavior.KeyboardSymbolSlideUpMod
import com.yuyan.imemodule.prefs.behavior.SkbStyleMode
import com.yuyan.imemodule.view.preference.ManagedPreference

class ThemePrefs(sharedPreferences: SharedPreferences) :
    ManagedPreferenceCategory(R.string.theme, sharedPreferences) {

    private fun themePreference(
        @StringRes
        title: Int,
        key: String,
        defaultValue: Theme,
        @StringRes
        summary: Int? = null,
        enableUiOn: (() -> Boolean)? = null
    ): ManagedThemePreference {
        val pref = ManagedThemePreference(sharedPreferences, key, defaultValue)
        val ui = ManagedThemePreferenceUi(title, key, defaultValue, summary, enableUiOn)
        pref.register()
        ui.registerUi()
        return pref
    }

    // 主题设置title
    val themeSetting = category(R.string.theme_select)
    /**
     * When [followSystemDayNightTheme] is disabled, this theme is used.
     * This is effectively an internal preference which does not need UI.
     */
    val normalModeTheme = ManagedThemePreference(
        sharedPreferences, "normal_mode_theme", ThemeManager.DefaultTheme
    ).also {
        it.register()
    }

    val skbStyleMode = list(
        R.string.keyboard_style_mod,
        "keyboard_style_mod",
        SkbStyleMode.Yuyan,
        SkbStyleMode,
        listOf(
            SkbStyleMode.Yuyan,
            SkbStyleMode.Google,
            SkbStyleMode.Samsung
        ),
        listOf(
            R.string.keyboard_style_mod_yuyan,
            R.string.keyboard_style_mod_google,
            R.string.keyboard_style_mod_samsung,
        )
    )

    val followSystemDayNightTheme = switch(
        R.string.follow_system_day_night_theme,
        "follow_system_dark_mode",
        true,
        summary = R.string.follow_system_day_night_theme_summary
    )

    val lightModeTheme = themePreference(
        R.string.light_mode_theme,
        "light_mode_theme",
        ThemePreset.MaterialLight,
        enableUiOn = {
            followSystemDayNightTheme.getValue()
        })

    val darkModeTheme = themePreference(
        R.string.dark_mode_theme,
        "dark_mode_theme",
        ThemePreset.MaterialDark,
        enableUiOn = {
            followSystemDayNightTheme.getValue()
        })

    val dayNightModePrefNames = setOf(
        followSystemDayNightTheme.key,
        lightModeTheme.key,
        darkModeTheme.key
    )


    // Liquid Glass appearance controls. Integer values keep settings compatible with Android 10.
    val liquidGlassMaterial = category(R.string.liquid_glass_material)
    val liquidGlassEnabled = switch(R.string.liquid_glass_enabled, "liquid_glass_enabled", true)
    val liquidGlassOpacity = int(R.string.liquid_glass_opacity, "liquid_glass_opacity", 14, 4, 24, "%")
    val liquidGlassBlur = int(R.string.liquid_glass_blur, "liquid_glass_blur", 22, 0, 40, "px")
    val liquidGlassSaturation = int(R.string.liquid_glass_saturation, "liquid_glass_saturation", 165, 100, 220, "%")
    val liquidGlassBorderOpacity = int(R.string.liquid_glass_border_opacity, "liquid_glass_border_opacity", 24, 0, 50, "%")
    val liquidGlassBorderWidth = int(R.string.liquid_glass_border_width, "liquid_glass_border_width", 10, 0, 15, "0.1px")
    val liquidGlassHighlight = int(R.string.liquid_glass_highlight, "liquid_glass_highlight", 72, 0, 100, "%")
    val liquidGlassInnerShadow = int(R.string.liquid_glass_inner_shadow, "liquid_glass_inner_shadow", 12, 0, 24, "dp")
    val liquidGlassKeyRadius = int(R.string.liquid_glass_key_radius, "liquid_glass_key_radius", 18, 8, 28, "dp")

    val liquidGlassKeyboard = category(R.string.liquid_glass_keyboard)
    val liquidGlassKeyGap = int(R.string.liquid_glass_key_gap, "liquid_glass_key_gap", 6, 0, 12, "dp")
    val liquidGlassKeyHeight = int(R.string.liquid_glass_key_height, "liquid_glass_key_height", 48, 36, 56, "dp")
    val liquidGlassCandidateHeight = int(R.string.liquid_glass_candidate_height, "liquid_glass_candidate_height", 42, 32, 56, "dp")
    val liquidGlassPressFeedback = int(R.string.liquid_glass_press_feedback, "liquid_glass_press_feedback", 58, 0, 100, "%")
    val liquidGlassFontScale = int(R.string.liquid_glass_font_scale, "liquid_glass_font_scale", 100, 74, 116, "%")

    val liquidGlassLighting = category(R.string.liquid_glass_lighting)
    val liquidGlassFlow = switch(R.string.liquid_glass_flow, "liquid_glass_flow", true)
    val liquidGlassOrb = int(R.string.liquid_glass_orb, "liquid_glass_orb", 42, 0, 100, "%")
    val liquidGlassOrbSpeed = int(R.string.liquid_glass_orb_speed, "liquid_glass_orb_speed", 32, 10, 60, "s")
    val liquidGlassDarkness = int(R.string.liquid_glass_darkness, "liquid_glass_darkness", 22, 0, 60, "%")

    val liquidGlassReadability = category(R.string.liquid_glass_readability)
    val liquidGlassTextContrast = int(R.string.liquid_glass_text_contrast, "liquid_glass_text_contrast", 76, 0, 100, "%")
    val liquidGlassAutoShadow = switch(R.string.liquid_glass_auto_shadow, "liquid_glass_auto_shadow", true)
    val liquidGlassOpacityGuard = switch(R.string.liquid_glass_opacity_guard, "liquid_glass_opacity_guard", true)
    val liquidGlassLightMode = switch(R.string.liquid_glass_light_mode, "liquid_glass_light_mode", false)

    val liquidGlassPreset = list(
        R.string.liquid_glass_preset,
        "liquid_glass_preset",
        LiquidGlassPreset.Clear,
        LiquidGlassPreset,
        listOf(LiquidGlassPreset.Clear, LiquidGlassPreset.Frosted, LiquidGlassPreset.HighContrast, LiquidGlassPreset.Midnight),
        listOf(R.string.liquid_glass_preset_clear, R.string.liquid_glass_preset_frosted, R.string.liquid_glass_preset_high, R.string.liquid_glass_preset_night)
    )
    val liquidGlassLivePreview = switch(R.string.liquid_glass_live_preview, "liquid_glass_live_preview", true)

    // 键盘设置title
    val titleKeyboardSetting = category(R.string.setting_ime_keyboard_show)


    val keyboardFontBold =
        switch(R.string.keyboard_font_bold, "keyboard_font_bold_enable", true)

    val keyboardFontSize = int(
        R.string.keyboard_font_size,
        "keyboard_font_size",
        100,
        70,
        170,
        "%"
    )

    val keyboardSymbol =
        switch(R.string.keyboard_symbol_show, "keyboard_symbol_show_enable", true)

    val symbolSlideUpMod = list(
        R.string.keyboard_symbol_slide_up_mod,
        "keyboard_symbol_slide_up_mod",
        KeyboardSymbolSlideUpMod.MEDIUM,
        KeyboardSymbolSlideUpMod,
        listOf(
            KeyboardSymbolSlideUpMod.SHORT,
            KeyboardSymbolSlideUpMod.MEDIUM,
            KeyboardSymbolSlideUpMod.LONG
        ),
        listOf(
            R.string.keyboard_symbol_slide_up_short,
            R.string.keyboard_symbol_slide_up_medium,
            R.string.keyboard_symbol_slide_up_long,
        )
    ) {
        keyboardSymbol.getValue()
    }

    val keyBorder = switch(R.string.key_border, "key_border", true)

    val keyXMargin: ManagedPreference.PInt
    val keyYMargin: ManagedPreference.PInt

    init {
        val (primary, secondary) = twinInt(
            R.string.keyboard_key_margin,
            R.string.key_horizontal_margin,
            "keyboard_key_margin_x",
            10,
            R.string.key_vertical_margin,
            "keyboard_key_margin_y",
            20,
            0,
            100,
            "",
            defaultLabel = R.string.system_default
        ) {
            keyBorder.getValue()
        }
        keyXMargin = primary
        keyYMargin = secondary
    }

    val keyRadius = int(
        R.string.key_radius,
        "key_radius",
        20,
        0,
        60,
        "dp"
    ) {
        keyBorder.getValue()
    }
}
