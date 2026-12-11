package com.yuyan.imemodule.view.preference

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.yuyan.imemodule.prefs.LiquidGlassPrefs
import com.yuyan.imemodule.view.LiquidGlassPreviewView

/** Preference row hosting a real Canvas preview instead of a static screenshot. */
class LiquidGlassPreviewPreference(context: Context, prefs: LiquidGlassPrefs) : Preference(context) {
    private val preview = LiquidGlassPreviewView(context, prefs)
    init {
        isPersistent = false
        isSelectable = false
        title = "实时键盘预览"
        summary = "拖动下方参数，预览即时更新"
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val root = holder.itemView as? ViewGroup ?: return
        val old = root.findViewWithTag<FrameLayout>("liquid_glass_preview_host")
        if (old != null) root.removeView(old)
        val host = FrameLayout(context).apply {
            tag = "liquid_glass_preview_host"
            addView(preview, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (190 * context.resources.displayMetrics.density).toInt()
            ))
        }
        root.addView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            (190 * context.resources.displayMetrics.density).toInt()))
    }
}
