package com.yuyan.imemodule.adapter

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.emoji2.widget.EmojiTextView
import androidx.recyclerview.widget.RecyclerView
import com.yuyan.imemodule.R
import com.yuyan.imemodule.callback.OnRecyclerItemClickListener
import com.yuyan.imemodule.data.theme.ThemeManager.activeTheme
import com.yuyan.imemodule.service.DictDecoder
import com.yuyan.imemodule.singleton.EnvironmentSingleton.Companion.instance

/**
 * 候选词界面适配器
 */
class CandidatesBarAdapter(context: Context?) :
    RecyclerView.Adapter<CandidatesBarAdapter.SymbolHolder>() {
    private val inflater: LayoutInflater
    private var mOnItemClickListener: OnRecyclerItemClickListener? = null
    private var mOnItemLongClickListener: OnRecyclerItemClickListener? = null
    private var mActiveCandNo:Int = 0
    fun setOnItemClickLitener(mOnItemClickLitener: OnRecyclerItemClickListener?) {
        mOnItemClickListener = mOnItemClickLitener
    }

    fun setOnItemLongClickLitener(mOnItemLongClickLitener: OnRecyclerItemClickListener?) {
        mOnItemLongClickListener = mOnItemLongClickLitener
    }

    init {
        mActiveCandNo = 0
        inflater = LayoutInflater.from(context)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SymbolHolder {
        val view = inflater.inflate(R.layout.sdk_item_recyclerview_candidates_bar, parent, false)
        return SymbolHolder(view)
    }

    override fun onBindViewHolder(holder: SymbolHolder, position: Int) {
        if(DictDecoder.isCandidatesEmpty) return
        holder.textView.text = DictDecoder.candidates[position].text
        holder.textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, instance.candidateTextSize)
        val selected = mActiveCandNo - 1 == position
        val glass = com.yuyan.imemodule.data.theme.ThemeManager.prefs
        if (glass.liquidGlassEnabled.getValue()) {
            val density = holder.textView.resources.displayMetrics.density
            val opacity = glass.liquidGlassOpacity.getValue().coerceIn(4, 24)
            val protectedOpacity = if (glass.liquidGlassOpacityGuard.getValue() && opacity < 12) 17 else opacity
            val alpha = ((protectedOpacity + 5) * 255 / 100).coerceIn(0, 100)
            val base = if (selected) activeTheme.accentKeyBackgroundColor else Color.WHITE
            holder.textView.background = GradientDrawable().apply {
                cornerRadius = 12f * density
                setColor(Color.argb(alpha, Color.red(base), Color.green(base), Color.blue(base)))
                val borderAlpha = glass.liquidGlassBorderOpacity.getValue().coerceIn(0, 50)
                if (borderAlpha > 0) setStroke(
                    (glass.liquidGlassBorderWidth.getValue() / 10f * density).coerceAtLeast(0.5f).toInt(),
                    Color.argb(borderAlpha * 255 / 100, 255, 255, 255)
                )
            }
            val textColor = if (glass.liquidGlassLightMode.getValue()) Color.rgb(22, 42, 62)
                else if (selected) activeTheme.accentKeyTextColor else activeTheme.keyTextColor
            holder.textView.setTextColor(textColor)
            val contrast = glass.liquidGlassTextContrast.getValue().coerceIn(0, 100) / 100f
            if (glass.liquidGlassAutoShadow.getValue() || glass.liquidGlassOpacityGuard.getValue()) {
                holder.textView.setShadowLayer(1f + contrast * 2f, 0f, 0.6f, Color.argb((70 + contrast * 130f).toInt(), 0, 0, 0))
            } else {
                holder.textView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            }
        } else {
            holder.textView.background = null
            holder.textView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            holder.textView.setTextColor(if (selected) activeTheme.accentKeyBackgroundColor else activeTheme.keyTextColor)
        }
        if (mOnItemClickListener != null) {
            holder.textView.setOnClickListener { view: View? ->
                mOnItemClickListener!!.onItemClick(this@CandidatesBarAdapter, view, position)
            }
        }
        holder.textView.setOnLongClickListener { view: View? ->
            val listener = mOnItemLongClickListener ?: return@setOnLongClickListener false
            listener.onItemClick(this@CandidatesBarAdapter, view, position)
            true
        }
    }

    override fun getItemCount(): Int {
        return DictDecoder.candidateSize
    }

    fun activeCandidates(activeCandNo:Int) {
        mActiveCandNo = activeCandNo
    }

    fun notifyChanged() {
        notifyDataSetChanged()
    }

    inner class SymbolHolder(view: View) : RecyclerView.ViewHolder(view) {
        var textView: EmojiTextView = view.findViewById(R.id.gv_candidates_bar_item)
        init {
            textView.setTextColor(activeTheme.keyTextColor)
        }
    }
}
