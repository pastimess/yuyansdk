package com.yuyan.imemodule.data.theme

import com.yuyan.imemodule.view.preference.ManagedPreference

enum class LiquidGlassPreset {
    Clear,
    Frosted,
    HighContrast,
    Midnight;

    companion object : ManagedPreference.StringLikeCodec<LiquidGlassPreset> {
        override fun decode(raw: String): LiquidGlassPreset? = values().firstOrNull { it.name == raw }
    }
}
