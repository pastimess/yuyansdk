package com.yuyan.imemodule.ui.fragment.theme

import android.content.SharedPreferences
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import com.yuyan.imemodule.data.theme.ThemeManager
import com.yuyan.imemodule.data.theme.LiquidGlassPreset
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.prefs.behavior.SkbStyleMode
import com.yuyan.imemodule.singleton.EnvironmentSingleton
import com.yuyan.imemodule.ui.fragment.base.ManagedPreferenceFragment
import com.yuyan.imemodule.ui.fragment.ThemeFragment
import com.yuyan.imemodule.utils.KeyboardLoaderUtil
import com.yuyan.imemodule.view.preference.ManagedPreference


private val skbStyleMode = ThemeManager.prefs.skbStyleMode

private val skbStyleModeListener = ManagedPreference.OnChangeListener<SkbStyleMode> { _, value ->
   when(value){
       SkbStyleMode.Samsung ->{
           AppPrefs.getInstance().keyboardSetting.abcNumberLine.setValue(true)
       }
       else ->{
           AppPrefs.getInstance().keyboardSetting.abcNumberLine.setValue(false)
       }
   }
    EnvironmentSingleton.instance.initData()
    KeyboardLoaderUtil.instance.clearKeyboardMap()
    KeyboardManager.instance.clearKeyboard()
}


class ThemeSettingsFragment : ManagedPreferenceFragment(ThemeManager.prefs){

    private val liquidGlassSharedPrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key?.startsWith("liquid_glass_") == true && ThemeManager.prefs.liquidGlassLivePreview.getValue()) {
            KeyboardManager.instance.clearKeyboard()
            (parentFragment as? ThemeFragment)?.refreshLiquidGlassPreview()
        }
    }

    private val liquidGlassPresetListener = ManagedPreference.OnChangeListener<LiquidGlassPreset> { _, preset ->
        val p = ThemeManager.prefs
        when (preset) {
            LiquidGlassPreset.Clear -> {
                p.liquidGlassOpacity.setValue(9); p.liquidGlassBlur.setValue(16); p.liquidGlassSaturation.setValue(185)
                p.liquidGlassBorderOpacity.setValue(28); p.liquidGlassBorderWidth.setValue(9); p.liquidGlassHighlight.setValue(90)
                p.liquidGlassInnerShadow.setValue(8); p.liquidGlassKeyRadius.setValue(18); p.liquidGlassKeyGap.setValue(6)
                p.liquidGlassKeyHeight.setValue(48); p.liquidGlassCandidateHeight.setValue(42); p.liquidGlassPressFeedback.setValue(55)
                p.liquidGlassFontScale.setValue(100); p.liquidGlassFlow.setValue(true); p.liquidGlassOrb.setValue(48)
                p.liquidGlassOrbSpeed.setValue(38); p.liquidGlassDarkness.setValue(15); p.liquidGlassTextContrast.setValue(72)
                p.liquidGlassAutoShadow.setValue(true); p.liquidGlassOpacityGuard.setValue(true); p.liquidGlassLightMode.setValue(false)
            }
            LiquidGlassPreset.Frosted -> {
                p.liquidGlassOpacity.setValue(20); p.liquidGlassBlur.setValue(34); p.liquidGlassSaturation.setValue(145)
                p.liquidGlassBorderOpacity.setValue(32); p.liquidGlassBorderWidth.setValue(12); p.liquidGlassHighlight.setValue(65)
                p.liquidGlassInnerShadow.setValue(20); p.liquidGlassKeyRadius.setValue(22); p.liquidGlassKeyGap.setValue(7)
                p.liquidGlassKeyHeight.setValue(50); p.liquidGlassCandidateHeight.setValue(44); p.liquidGlassPressFeedback.setValue(62)
                p.liquidGlassFontScale.setValue(100); p.liquidGlassFlow.setValue(true); p.liquidGlassOrb.setValue(30)
                p.liquidGlassOrbSpeed.setValue(48); p.liquidGlassDarkness.setValue(30); p.liquidGlassTextContrast.setValue(82)
                p.liquidGlassAutoShadow.setValue(true); p.liquidGlassOpacityGuard.setValue(true); p.liquidGlassLightMode.setValue(false)
            }
            LiquidGlassPreset.HighContrast -> {
                p.liquidGlassOpacity.setValue(22); p.liquidGlassBlur.setValue(28); p.liquidGlassSaturation.setValue(160)
                p.liquidGlassBorderOpacity.setValue(45); p.liquidGlassBorderWidth.setValue(15); p.liquidGlassHighlight.setValue(100)
                p.liquidGlassInnerShadow.setValue(16); p.liquidGlassKeyRadius.setValue(16); p.liquidGlassKeyGap.setValue(5)
                p.liquidGlassKeyHeight.setValue(50); p.liquidGlassCandidateHeight.setValue(46); p.liquidGlassPressFeedback.setValue(72)
                p.liquidGlassFontScale.setValue(105); p.liquidGlassFlow.setValue(false); p.liquidGlassOrb.setValue(18)
                p.liquidGlassOrbSpeed.setValue(60); p.liquidGlassDarkness.setValue(40); p.liquidGlassTextContrast.setValue(100)
                p.liquidGlassAutoShadow.setValue(true); p.liquidGlassOpacityGuard.setValue(true); p.liquidGlassLightMode.setValue(false)
            }
            LiquidGlassPreset.Midnight -> {
                p.liquidGlassOpacity.setValue(19); p.liquidGlassBlur.setValue(26); p.liquidGlassSaturation.setValue(130)
                p.liquidGlassBorderOpacity.setValue(30); p.liquidGlassBorderWidth.setValue(12); p.liquidGlassHighlight.setValue(55)
                p.liquidGlassInnerShadow.setValue(18); p.liquidGlassKeyRadius.setValue(20); p.liquidGlassKeyGap.setValue(6)
                p.liquidGlassKeyHeight.setValue(49); p.liquidGlassCandidateHeight.setValue(43); p.liquidGlassPressFeedback.setValue(60)
                p.liquidGlassFontScale.setValue(100); p.liquidGlassFlow.setValue(true); p.liquidGlassOrb.setValue(24)
                p.liquidGlassOrbSpeed.setValue(52); p.liquidGlassDarkness.setValue(56); p.liquidGlassTextContrast.setValue(94)
                p.liquidGlassAutoShadow.setValue(true); p.liquidGlassOpacityGuard.setValue(true); p.liquidGlassLightMode.setValue(false)
            }
        }
    }


    override fun onPreferenceUiCreated(screen: PreferenceScreen) {
        super.onPreferenceUiCreated(screen)
        screen.addPreference(Preference(requireContext()).apply {
            title = getString(com.yuyan.imemodule.R.string.liquid_glass_reset)
            summary = getString(com.yuyan.imemodule.R.string.liquid_glass_reset_summary)
            setOnPreferenceClickListener {
                val keys = listOf(
                    "liquid_glass_enabled", "liquid_glass_opacity", "liquid_glass_blur",
                    "liquid_glass_saturation", "liquid_glass_border_opacity", "liquid_glass_border_width",
                    "liquid_glass_highlight", "liquid_glass_inner_shadow", "liquid_glass_key_radius",
                    "liquid_glass_key_gap", "liquid_glass_key_height", "liquid_glass_candidate_height",
                    "liquid_glass_press_feedback", "liquid_glass_font_scale", "liquid_glass_flow",
                    "liquid_glass_orb", "liquid_glass_orb_speed", "liquid_glass_darkness",
                    "liquid_glass_text_contrast", "liquid_glass_auto_shadow", "liquid_glass_opacity_guard",
                    "liquid_glass_light_mode", "liquid_glass_preset", "liquid_glass_live_preview"
                )
                PreferenceManager.getDefaultSharedPreferences(requireContext()).edit().apply {
                    keys.forEach { remove(it) }
                }.apply()
                true
            }
        })
    }

    override fun onStart() {
        super.onStart()
        skbStyleMode.registerOnChangeListener(skbStyleModeListener)
        ThemeManager.prefs.liquidGlassPreset.registerOnChangeListener(liquidGlassPresetListener)
        PreferenceManager.getDefaultSharedPreferences(requireContext()).registerOnSharedPreferenceChangeListener(liquidGlassSharedPrefsListener)
    }

    override fun onStop() {
        super.onStop()
        skbStyleMode.unregisterOnChangeListener(skbStyleModeListener)
        ThemeManager.prefs.liquidGlassPreset.unregisterOnChangeListener(liquidGlassPresetListener)
        PreferenceManager.getDefaultSharedPreferences(requireContext()).unregisterOnSharedPreferenceChangeListener(liquidGlassSharedPrefsListener)
    }
}