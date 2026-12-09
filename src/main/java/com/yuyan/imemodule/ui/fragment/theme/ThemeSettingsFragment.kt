package com.yuyan.imemodule.ui.fragment.theme

import android.content.SharedPreferences
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import com.yuyan.imemodule.data.theme.ThemeManager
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


private val liquidGlassSharedPrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
    if (key?.startsWith("liquid_glass_") == true && ThemeManager.prefs.liquidGlassLivePreview.getValue()) {
        KeyboardManager.instance.clearKeyboard()
        (parentFragment as? ThemeFragment)?.refreshLiquidGlassPreview()
    }
}

class ThemeSettingsFragment : ManagedPreferenceFragment(ThemeManager.prefs){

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
        PreferenceManager.getDefaultSharedPreferences(requireContext()).registerOnSharedPreferenceChangeListener(liquidGlassSharedPrefsListener)
    }

    override fun onStop() {
        super.onStop()
        skbStyleMode.unregisterOnChangeListener(skbStyleModeListener)
        PreferenceManager.getDefaultSharedPreferences(requireContext()).unregisterOnSharedPreferenceChangeListener(liquidGlassSharedPrefsListener)
    }
}