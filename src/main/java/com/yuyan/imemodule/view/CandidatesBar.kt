package com.yuyan.imemodule.view

import android.app.AlertDialog
import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.OnScrollListener
import com.yuyan.imemodule.R
import com.yuyan.imemodule.adapter.CandidatesBarAdapter
import com.yuyan.imemodule.adapter.CandidatesMenuAdapter
import com.yuyan.imemodule.callback.CandidateViewListener
import com.yuyan.imemodule.application.CustomConstant
import com.yuyan.imemodule.data.flower.FlowerTypefaceMode
import com.yuyan.imemodule.data.flower.FlowerTypefaceStyleManager
import com.yuyan.imemodule.data.menuSkbFunsPreset
import com.yuyan.imemodule.data.theme.ThemeManager
import com.yuyan.imemodule.entity.SkbFunItem
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.prefs.InputFeedbacks
import com.yuyan.imemodule.prefs.LiquidGlassPrefs
import com.yuyan.imemodule.prefs.LiquidGlassTextStyle
import com.yuyan.imemodule.prefs.behavior.KeyboardOneHandedMod
import com.yuyan.imemodule.prefs.behavior.SkbMenuMode
import com.yuyan.imemodule.service.DictDecoder
import com.yuyan.imemodule.singleton.EnvironmentSingleton.Companion.instance
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.keyboard.container.BaseContainer
import com.yuyan.imemodule.keyboard.container.CandidatesContainer
import com.yuyan.imemodule.keyboard.container.ClipBoardContainer
import com.yuyan.imemodule.keyboard.container.InputBaseContainer
import com.yuyan.imemodule.keyboard.container.SettingsContainer
import com.yuyan.imemodule.manager.SkbMenuOrderManager
import com.yuyan.imemodule.manager.layout.CustomLinearLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import splitties.dimensions.dp

/**
 * 候选词集装箱
 */
class CandidatesBar(context: Context?, attrs: AttributeSet?) : RelativeLayout(context, attrs) {

    private lateinit var mCvListener: CandidateViewListener // 候选词视图监听器
    private lateinit var mRightArrowBtn: ImageView // 右边箭头按钮
    private lateinit var mMenuRightArrowBtn: ImageView
    private lateinit var mCandidatesDataContainer: LinearLayout //候选词视图
    private lateinit var mCandidatesMenuContainer: LinearLayout //控制菜单视图
    private lateinit var mComposingView: TextView // 组成字符串的View，用于显示输入的拼音。
    private lateinit var mRVCandidates: RecyclerView    //候选词列表
    private lateinit var mIvMenuSetting: ImageView
    private lateinit var mHeaderContainer: LinearLayout
    private lateinit var mHeaderBackBtn: ImageView
    private lateinit var mHeaderTitle: TextView
    private lateinit var mLlContainer: LinearLayout
    private lateinit var mFlowerType: TextView
    private lateinit var mCandidatesAdapter: CandidatesBarAdapter
    private lateinit var mRVContainerMenu:RecyclerView   // 候选词栏菜单
    private lateinit var mCandidatesMenuAdapter: CandidatesMenuAdapter
    private lateinit var candidatesData: LinearLayout //候选词视图
    private var activeCandNo:Int = 0
    private var mBarMenuTouchHelper: ItemTouchHelper? = null
    private var isBarMenuEditMode: Boolean = false
    private var isBarMenuDragging: Boolean = false
    private var isMenuSettingActive: Boolean = false
    private val liquidGlassPrefs = LiquidGlassPrefs.get(context ?: throw IllegalArgumentException("CandidatesBar requires a context"))
    private val liquidGlassChangedListener: () -> Unit = {
        post {
            if (::mCandidatesAdapter.isInitialized) mCandidatesAdapter.notifyChanged()
            applyLiquidGlassTextStyle()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        liquidGlassPrefs.addOnChangedListener(liquidGlassChangedListener)
        applyLiquidGlassTextStyle()
    }

    override fun onDetachedFromWindow() {
        liquidGlassPrefs.removeOnChangedListener(liquidGlassChangedListener)
        super.onDetachedFromWindow()
    }

    private fun applyLiquidGlassTextStyle() {
        val prefs = liquidGlassPrefs
        setBackgroundColor(LiquidGlassTextStyle.candidateBackground(prefs))
        if (::mComposingView.isInitialized) LiquidGlassTextStyle.apply(mComposingView, prefs, ThemeManager.activeTheme.keyTextColor)
        if (::mHeaderTitle.isInitialized) LiquidGlassTextStyle.apply(mHeaderTitle, prefs, ThemeManager.activeTheme.keyTextColor)
        if (::mFlowerType.isInitialized) LiquidGlassTextStyle.apply(mFlowerType, prefs, ThemeManager.activeTheme.keyTextColor)
        if (::mCandidatesAdapter.isInitialized) mCandidatesAdapter.notifyChanged()
    }

    fun initialize(cvListener: CandidateViewListener) {
        mCvListener = cvListener
        initMenuView()
        initCandidateView()
    }

    // 初始化候选词界面
    private fun initCandidateView() {
        if(!::mCandidatesDataContainer.isInitialized) {
            mCandidatesDataContainer = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                visibility = GONE
            }
            mComposingView = TextView(context).apply {
                includeFontPadding = false
                setPadding(dp(10), 0, dp(10), 0)
            }
            candidatesData = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
            mRightArrowBtn = ImageView(context).apply {
                isClickable = true
                isEnabled = true
                setImageResource(R.drawable.sdk_level_list_candidates_display)
            }
            mRVCandidates = RecyclerView(context).apply {
                setItemAnimator(null)
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                layoutManager =
                    CustomLinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            }
            mCandidatesAdapter = CandidatesBarAdapter(context)
            mCandidatesAdapter.setOnItemClickLitener { _: RecyclerView.Adapter<*>?, _: View?, position: Int ->
                mCvListener.onClickChoice(position)
            }
            mCandidatesAdapter.setOnItemLongClickLitener { _: RecyclerView.Adapter<*>?, _: View?, position: Int ->
                mCvListener.onLongClickChoice(position)
            }
            mRVCandidates.setAdapter(mCandidatesAdapter)
            mRVCandidates.addOnScrollListener(object : OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                        DictDecoder.activeCandidateBar =
                            layoutManager.findLastVisibleItemPosition()
                        val itemCount = recyclerView.adapter?.itemCount
                        if (KeyboardManager.instance.currentContainer !is CandidatesContainer && itemCount != null && DictDecoder.activeCandidateBar >= itemCount - 1) {
                            DictDecoder.nextPageCandidates
                        }
                    }
                }
            })
            mCandidatesDataContainer.addView(mComposingView)
            mCandidatesDataContainer.addView(candidatesData)
            this.addView(mCandidatesDataContainer, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        } else {
            (mRightArrowBtn.parent as ViewGroup).removeView(mRightArrowBtn)
            (mRVCandidates.parent as ViewGroup).removeView(mRVCandidates)
        }
        var candidatesHeight = instance.heightForCandidates
        mComposingView.layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, instance.heightForcomposing)
        mRightArrowBtn.layoutParams = LinearLayout.LayoutParams(candidatesHeight, candidatesHeight, 0f).apply { marginEnd = dp(10) }
        candidatesData.layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, candidatesHeight)
        mRightArrowBtn.setOnClickListener { view: View ->
            when (val level = (view as ImageView).drawable.level) {
                2 -> mCvListener.onClickClearCandidate()
                else -> {
                    mCvListener.onClickMore(level)
                    view.drawable.setLevel(1 - level)
                }
            }
        }
        val oneHandedModSwitch = AppPrefs.getInstance().keyboardSetting.oneHandedModSwitch.getValue()
        val oneHandedMod = AppPrefs.getInstance().keyboardSetting.oneHandedMod.getValue()
        if (oneHandedModSwitch && oneHandedMod == KeyboardOneHandedMod.LEFT) {
            candidatesData.addView(mRightArrowBtn)
            candidatesData.addView(mRVCandidates, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, candidatesHeight, 1f))
        } else {
            candidatesData.addView(mRVCandidates, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, candidatesHeight, 1f))
            candidatesData.addView(mRightArrowBtn)
        }
        mComposingView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, instance.composingTextSize)
        mCandidatesAdapter.notifyChanged()
    }

    //初始化标题栏
    fun initMenuView() {
        if(!::mCandidatesMenuContainer.isInitialized) {
            this.removeAllViews()
            mCandidatesMenuContainer = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
            mIvMenuSetting = ImageView(context).apply {
                setImageResource(R.drawable.ic_menu_yuyan_normal)
                isClickable = true
                isEnabled = true
                setOnClickListener { mCvListener.onClickMenu(SkbMenuMode.SettingsMenu) }
            }
            mHeaderContainer = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                visibility = GONE
            }
            mHeaderBackBtn = ImageView(context).apply {
                setImageResource(R.drawable.ic_menu_back)
                isClickable = true
                isEnabled = true
                setOnClickListener { mCvListener.onHeaderBack() }
            }
            mHeaderTitle = TextView(context).apply {
                setTextColor(ThemeManager.activeTheme.keyTextColor)
                includeFontPadding = false
            }
            mHeaderContainer.addView(mHeaderBackBtn)
            mHeaderContainer.addView(mHeaderTitle)
            mLlContainer = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
            mFlowerType = TextView(context).apply {
                setTextColor(ThemeManager.activeTheme.keyTextColor)
                setPadding(dp(10), 0, 0, 0)
            }
            val flowerTypefaces = arrayOf(FlowerTypefaceMode.Mars, FlowerTypefaceMode.FlowerVine, FlowerTypefaceMode.Messy, FlowerTypefaceMode.Germinate,
                FlowerTypefaceMode.Fog,FlowerTypefaceMode.ProhibitAccess, FlowerTypefaceMode.Grass, FlowerTypefaceMode.Wind, FlowerTypefaceMode.Disabled)
            val flowerTypefacesName = resources.getStringArray(R.array.FlowerTypeface)
            if (CustomConstant.flowerTypeface == FlowerTypefaceMode.Disabled) {
                mLlContainer.visibility = GONE
            } else {
                mFlowerType.text = if (CustomConstant.flowerTypeface == FlowerTypefaceMode.Custom) {
                    FlowerTypefaceStyleManager.defaultStyleName()
                } else {
                    flowerTypefacesName.getOrNull(flowerTypefaces.indexOf(CustomConstant.flowerTypeface)) ?: "花漾字"
                }
            }
            mFlowerType.setOnClickListener { _: View ->
                val popupMenu = PopupMenu(context, mLlContainer).apply {
                    menuInflater.inflate(R.menu.flower_typeface_menu, menu)
                    setOnMenuItemClickListener { menuItem ->
                        val ids = listOf(R.id.flower_type_mars, R.id.flower_type_flowervine, R.id.flower_type_messy, R.id.flower_type_grminate,
                            R.id.flower_type_fog, R.id.flower_type_prohibitaccess, R.id.flower_type_grass, R.id.flower_type_wind, R.id.flower_type_disabled
                        )
                        if (menuItem.itemId == R.id.flower_type_custom) {
                            showFlowerTypefaceStyleManager()
                            return@setOnMenuItemClickListener true
                        }
                        val position = ids.indexOf(menuItem.itemId)
                        if (position < 0) return@setOnMenuItemClickListener false
                        val select = flowerTypefaces[position]
                        mFlowerType.text = flowerTypefacesName[position]
                        CustomConstant.setFlowerTypeface(select)
                        mLlContainer.visibility = if (select == FlowerTypefaceMode.Disabled) GONE else VISIBLE
                        mCandidatesMenuAdapter.notifyChanged()
                        false
                    }
                }
                popupMenu.show()
            }
            mLlContainer.addView(mFlowerType, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            mRVContainerMenu = RecyclerView(context).apply {
                itemAnimator = DefaultItemAnimator().apply {
                    supportsChangeAnimations = false
                    addDuration = 120L
                    removeDuration = 120L
                    moveDuration = 120L
                    changeDuration = 120L
                }
                layoutManager = CustomLinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, true)
            }
            mCandidatesMenuAdapter = CandidatesMenuAdapter(context)
            mCandidatesMenuAdapter.setOnItemClickLitener { _: RecyclerView.Adapter<*>?, view: View?, position: Int ->
                val skbMenuMode = mCandidatesMenuAdapter.getMenuMode(position)
                if (skbMenuMode != null) onClickMenu(skbMenuMode, view)
            }
            mCandidatesMenuAdapter.onRemoveListener = { item: SkbFunItem, position: Int ->
                removeBarMenuItem(item, position)
            }
            mRVContainerMenu.setAdapter(mCandidatesMenuAdapter)
            mMenuRightArrowBtn = ImageView(context).apply {
                isClickable = true
                isEnabled = true
                setImageResource(R.drawable.ic_menu_hide_keyboard)
            }
            mMenuRightArrowBtn.setOnClickListener { _: View ->
                mCvListener.onClickMenu(if (isBarMenuEditMode) SkbMenuMode.SettingsMenu else SkbMenuMode.CloseSKB)
            }
            mCandidatesMenuContainer.addView(mHeaderContainer)
            mCandidatesMenuContainer.addView(mIvMenuSetting)
            mCandidatesMenuContainer.addView(mLlContainer)
            mCandidatesMenuContainer.addView(mRVContainerMenu)
            mCandidatesMenuContainer.addView(mMenuRightArrowBtn)
            this.addView(
                mCandidatesMenuContainer,
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            )
        }
        val menuHeight = instance.toolbarIconSize
        mFlowerType.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
        mIvMenuSetting.layoutParams = LinearLayout.LayoutParams(menuHeight, menuHeight, 0f).apply { marginStart = dp(10) }
        mHeaderContainer.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, menuHeight, 0f).apply { marginStart = dp(10) }
        mHeaderBackBtn.layoutParams = LinearLayout.LayoutParams(menuHeight, menuHeight, 0f)
        mHeaderBackBtn.setPadding(dp(9), dp(9), dp(9), dp(9))
        mHeaderTitle.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, 0f).apply { marginStart = dp(2) }
        mHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
        mMenuRightArrowBtn.layoutParams = LinearLayout.LayoutParams(menuHeight, menuHeight, 0f).apply { marginEnd = dp(10) }
        mLlContainer.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, menuHeight,0f)
        mRVContainerMenu.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, menuHeight, 1f)
        updateBarMenuArrowIcon()
        mCandidatesMenuAdapter.notifyChanged()  // 点击下拉菜单后，需要刷新菜单栏
    }

    private fun showFlowerTypefaceStyleManager() {
        fun refreshLabel() {
            mFlowerType.text = if (CustomConstant.flowerTypeface == FlowerTypefaceMode.Custom)
                FlowerTypefaceStyleManager.defaultStyleName() else "花漾字"
            mLlContainer.visibility = if (CustomConstant.flowerTypeface == FlowerTypefaceMode.Disabled) GONE else VISIBLE
            mCandidatesMenuAdapter.notifyChanged()
        }

        lateinit var managerDialog: AlertDialog

        fun editor(existingId: String? = null) {
            val old = existingId?.let { FlowerTypefaceStyleManager.find(it) }
            val layout = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(8), dp(20), dp(4))
            }
            fun field(hintText: String, value: String = "") = EditText(context).apply {
                hint = hintText
                setText(value)
                isSingleLine = true
                setPadding(dp(8), dp(8), dp(8), dp(8))
                layout.addView(this, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            }
            val name = field("样式名称", old?.name.orEmpty())
            val prefix = field("前缀装饰（可留空）", old?.prefix.orEmpty())
            val separator = field("字符间装饰符（可留空）", old?.separator.orEmpty())
            val suffix = field("后缀装饰（可留空）", old?.suffix.orEmpty())
            val mapping = field("文字转换规则：a=α,b=β", old?.mapping.orEmpty())
            val preview = TextView(context).apply { setPadding(0, dp(8), 0, dp(8)) }
            layout.addView(preview)
            fun updatePreview() {
                preview.text = "预览：" + FlowerTypefaceStyleManager.previewValues(
                    prefix.text.toString(), separator.text.toString(),
                    suffix.text.toString(), mapping.text.toString()
                )
            }
            val watcher = object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { updatePreview() }
                override fun afterTextChanged(s: android.text.Editable?) {}
            }
            listOf(prefix, separator, suffix, mapping).forEach { it.addTextChangedListener(watcher) }
            updatePreview()

            AlertDialog.Builder(context)
                .setTitle(if (old == null) "新建花漾字样式" else "编辑花漾字样式")
                .setView(ScrollView(context).apply { addView(layout) })
                .setNegativeButton("取消", null)
                .setPositiveButton("保存") { _, _ ->
                    val styleName = name.text.toString().trim()
                    if (styleName.isEmpty()) {
                        android.widget.Toast.makeText(context, "请先填写样式名称", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        val savedId = FlowerTypefaceStyleManager.save(
                            existingId, styleName, prefix.text.toString(),
                            separator.text.toString(), suffix.text.toString(), mapping.text.toString()
                        )
                        FlowerTypefaceStyleManager.setDefault(savedId)
                        FlowerTypefaceStyleManager.apply(savedId)
                        CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Custom)
                        refreshLabel()
                        managerDialog.dismiss()
                        showFlowerTypefaceStyleManager()
                    }
                }
                .show()
        }

        val styles = FlowerTypefaceStyleManager.all()
        val listLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(4), dp(12), dp(4))
        }

        if (styles.isEmpty()) {
            listLayout.addView(TextView(context).apply {
                text = "还没有自定义样式，点击“新增样式”创建。"
                setPadding(dp(8), dp(16), dp(8), dp(16))
            })
        }

        styles.forEach { style ->
            val item = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            val isDefault = style.id == FlowerTypefaceStyleManager.defaultId()
            item.addView(TextView(context).apply {
                text = style.name + if (isDefault) "（默认）" else ""
                textSize = 16f
                setPadding(0, 0, 0, dp(6))
            })
            fun actionButton(label: String, action: () -> Unit) = android.widget.Button(context).apply {
                text = label
                textSize = 11f
                minHeight = dp(40)
                setPadding(dp(4), 0, dp(4), 0)
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(4)
                }
                setOnClickListener { action() }
            }
            val firstActions = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            firstActions.addView(actionButton("编辑") { editor(style.id) })
            firstActions.addView(actionButton("应用") {
                FlowerTypefaceStyleManager.apply(style.id)
                CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Custom)
                refreshLabel()
                managerDialog.dismiss()
            })
            val secondActions = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            secondActions.addView(actionButton("设为默认") {
                FlowerTypefaceStyleManager.setDefault(style.id)
                FlowerTypefaceStyleManager.apply(style.id)
                CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Custom)
                refreshLabel()
                managerDialog.dismiss()
                showFlowerTypefaceStyleManager()
            })
            secondActions.addView(actionButton("删除") {
                AlertDialog.Builder(context)
                    .setTitle("删除自定义样式")
                    .setMessage("确定删除“${style.name}”吗？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除") { _, _ ->
                        FlowerTypefaceStyleManager.delete(style.id)
                        if (FlowerTypefaceStyleManager.all().isEmpty()) {
                            CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Disabled)
                        } else if (CustomConstant.flowerTypeface == FlowerTypefaceMode.Custom) {
                            FlowerTypefaceStyleManager.applyDefault()
                        }
                        refreshLabel()
                        managerDialog.dismiss()
                        showFlowerTypefaceStyleManager()
                    }
                    .show()
            })
            item.addView(firstActions)
            item.addView(secondActions)
            listLayout.addView(item)
            listLayout.addView(View(context).apply {
                setBackgroundColor(0x22000000)
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(1))
            })
        }

        managerDialog = AlertDialog.Builder(context)
            .setTitle("自定义花漾字样式管理")
            .setView(ScrollView(context).apply { addView(listLayout) })
            .setPositiveButton("新增样式") { _, _ -> editor() }
            .setNegativeButton("关闭", null)
            .create()
        managerDialog.show()
    }

    /**
     * 定制工具栏编辑态
     */
    fun setBarMenuEditMode(enable: Boolean) {
        if (!::mCandidatesMenuAdapter.isInitialized || isBarMenuEditMode == enable) return
        isBarMenuEditMode = enable
        isBarMenuDragging = false
        mCandidatesMenuAdapter.editMode = enable
        if (enable) {
            ensureBarMenuTouchHelper().attachToRecyclerView(mRVContainerMenu)
        } else {
            mBarMenuTouchHelper?.attachToRecyclerView(null)
        }
        updateBarMenuArrowIcon()
        scheduleShowCandidates()
    }

    private fun updateBarMenuArrowIcon() {
        mMenuRightArrowBtn.setImageResource(if (isBarMenuEditMode) R.drawable.ic_menu_done else R.drawable.ic_menu_hide_keyboard)
        mMenuRightArrowBtn.drawable.setTint(ThemeManager.activeTheme.keyTextColor)
    }

    private fun updateMenuSettingIcon(textColor: Int = ThemeManager.activeTheme.keyTextColor) {
        if (!::mIvMenuSetting.isInitialized) return
        if (mIvMenuSetting.tag != isMenuSettingActive) {
            mIvMenuSetting.setImageResource(
                if (isMenuSettingActive) R.drawable.ic_menu_yuyan_active else R.drawable.ic_menu_yuyan_normal
            )
            mIvMenuSetting.tag = isMenuSettingActive
        }
        mIvMenuSetting.drawable?.let { drawable ->
            if (isMenuSettingActive) drawable.setTintList(null) else drawable.setTint(textColor)
        }
    }

    private fun resolveHeaderTitle(container: BaseContainer?): String? {
        return when (container) {
            is ClipBoardContainer -> context.getString(
                if (container.getMenuMode() == SkbMenuMode.Phrases) R.string.phrases else R.string.clipboard
            )
            is SettingsContainer -> when (container.currentMenuMode) {
                SkbMenuMode.SwitchKeyboard -> context.getString(R.string.change_keyboard)
                SkbMenuMode.Custom -> context.getString(R.string.skb_item_custom)
                else -> null
            }
            is BaseContainer -> if (container.isAdjustingKeyboardHeight) context.getString(R.string.setting_ime_keyboard_height) else null
            else -> null
        }
    }

    private fun updateHeader(title: String?) {
        if (!::mHeaderContainer.isInitialized) return
        val show = !title.isNullOrEmpty()
        mHeaderContainer.visibility = if (show) VISIBLE else GONE
        mIvMenuSetting.visibility = if (show) GONE else VISIBLE
        if (show && mHeaderTitle.text != title) mHeaderTitle.text = title
    }

    private fun ensureBarMenuTouchHelper(): ItemTouchHelper {
        mBarMenuTouchHelper?.let { return it }
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.Callback() {
            override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
                return makeMovementFlags(ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT, 0)
            }

            override fun isLongPressDragEnabled(): Boolean = true

            override fun onMove(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                val fromPosition = viewHolder.bindingAdapterPosition
                val toPosition = target.bindingAdapterPosition
                if (fromPosition == RecyclerView.NO_POSITION || toPosition == RecyclerView.NO_POSITION) return false
                return mCandidatesMenuAdapter.moveItem(fromPosition, toPosition)
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}

            override fun canDropOver(recyclerView: RecyclerView, current: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder) = true

            override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(viewHolder, actionState)
                isBarMenuDragging = actionState == ItemTouchHelper.ACTION_STATE_DRAG
                if (actionState != ItemTouchHelper.ACTION_STATE_DRAG) return
                viewHolder?.itemView?.let { view ->
                    view.animate().scaleX(1.15f).scaleY(1.15f).setDuration(120L).start()
                    view.alpha = 0.9f
                }
                InputFeedbacks.hapticFeedback(this@CandidatesBar)
            }

            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                isBarMenuDragging = false
                viewHolder.itemView.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                viewHolder.itemView.alpha = 1f
                SkbMenuOrderManager.persistBarMenus(mCandidatesMenuAdapter.snapshot())
            }
        })
        mBarMenuTouchHelper = itemTouchHelper
        return itemTouchHelper
    }

    private fun removeBarMenuItem(item: SkbFunItem, position: Int) {
        if (!SkbMenuOrderManager.removeBarMenu(item.skbMenuMode)) return
        InputFeedbacks.hapticFeedback(this)
        mCandidatesMenuAdapter.removeItem(position)
        mCvListener.onBarMenuChanged()
    }

    private fun onClickMenu(skbMenuMode: SkbMenuMode, view: View?) {
        InputFeedbacks.hapticFeedback(this)
        if(skbMenuMode == SkbMenuMode.ClearClipBoard){
            val contextWrapper = ContextThemeWrapper(context, R.style.Theme_AppTheme)
            val popupMenu = PopupMenu(contextWrapper, view).apply {
                menuInflater.inflate(R.menu.clear_clipboard, menu)
                setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        R.id.clear -> {
                            mCvListener.onClickClearClipBoard()
                        }
                    }
                    false
                }
            }
            popupMenu.show()
        } else {
            mCvListener.onClickMenu(skbMenuMode)
        }
    }

    // 增加窗口防抖机制
    private var pendingMenuJob: Job? = null
    private val serviceScope = MainScope()
    fun scheduleShowCandidates() {
        if (!DictDecoder.isCandidatesEmpty) {
            pendingMenuJob?.cancel()
            pendingMenuJob = null
            showCandidates()
            return
        }
        if (pendingMenuJob?.isActive == true) return
        pendingMenuJob = serviceScope.launch {
            delay(CANDIDATES_EMPTY_DELAY)
            if (!isCandidatesRefreshPending()) showCandidates()
            pendingMenuJob = null
        }
    }

    private fun isCandidatesRefreshPending(): Boolean = ::mCvListener.isInitialized && mCvListener.isCandidatesRefreshPending()

    /**
     * 显示候选词
     */
    fun showCandidates() {
        mComposingView.text = DictDecoder.composingStrForDisplay
        applyLiquidGlassTextStyle()
        val container = KeyboardManager.instance.currentContainer
        isMenuSettingActive = container !is InputBaseContainer
        updateMenuSettingIcon()
        updateHeader(resolveHeaderTitle(container))
        if (isBarMenuEditMode) {
            showViewVisibility(mCandidatesMenuContainer)
            if (!isBarMenuDragging) mCandidatesMenuAdapter.items = SkbMenuOrderManager.barMenus()
            return
        }
        if (container is ClipBoardContainer) {
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = if(container.getMenuMode() == SkbMenuMode.ClipBoard) {
                listOf(menuSkbFunsPreset[SkbMenuMode.ClearClipBoard]!!, menuSkbFunsPreset[SkbMenuMode.LockClipBoard]!!)
            } else {
                listOf(menuSkbFunsPreset[SkbMenuMode.AddPhrases]!!)
            }
        } else if (container is SettingsContainer && container.currentMenuMode == SkbMenuMode.SwitchKeyboard) {
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = emptyList()
        } else if (container?.isAdjustingKeyboardHeight == true) {
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = emptyList()
        } else if (DictDecoder.isCandidatesEmpty) {
            mRightArrowBtn.drawable.setLevel(0)
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = SkbMenuOrderManager.barMenus()
        } else {
            if (DictDecoder.candidateSize > DictDecoder.activeCandidateBar) mRVCandidates.layoutManager?.scrollToPosition(DictDecoder.activeCandidateBar)
            showViewVisibility(mCandidatesDataContainer)
            mRightArrowBtn.drawable.setLevel(if (DictDecoder.isAssociate) 2 else if (KeyboardManager.instance.currentContainer is CandidatesContainer) 1 else 0)
        }
        activeCandNo = 0
        mCandidatesAdapter.activeCandidates(activeCandNo)
        mCandidatesAdapter.notifyChanged()
        mCandidatesMenuAdapter.notifyChanged()
    }

    /**
     * 显示表情
     */
    fun showEmoji() {
        showViewVisibility(mCandidatesMenuContainer)
        updateHeader(null)
        mCandidatesMenuAdapter.items = listOf(menuSkbFunsPreset[SkbMenuMode.Emojicon]!!,menuSkbFunsPreset[SkbMenuMode.Emoticon]!!)
        activeCandNo = 0
        mCandidatesAdapter.activeCandidates(activeCandNo)
        mCandidatesAdapter.notifyChanged()
        mCandidatesMenuAdapter.notifyChanged()
    }

    /**
     * 获取激活的候选词
     */
    fun getActiveCandNo():Int {
        return if(activeCandNo > 0) activeCandNo -1 else 0
    }

    /**
     * 是否操作选词
     */
    fun isActiveCand():Boolean {
        return activeCandNo > 0
    }

    /**
     * 选择花漾字
     */
    fun showFlowerTypeface() {
        val selected = CustomConstant.flowerTypeface
        if (selected == FlowerTypefaceMode.Disabled) {
            mLlContainer.visibility = GONE
        } else {
            val flowerModes = arrayOf(FlowerTypefaceMode.Mars, FlowerTypefaceMode.FlowerVine, FlowerTypefaceMode.Messy,
                FlowerTypefaceMode.Germinate, FlowerTypefaceMode.Fog, FlowerTypefaceMode.ProhibitAccess,
                FlowerTypefaceMode.Grass, FlowerTypefaceMode.Wind, FlowerTypefaceMode.Disabled)
            val labels = resources.getStringArray(R.array.FlowerTypeface)
            mFlowerType.text = if (selected == FlowerTypefaceMode.Custom) FlowerTypefaceStyleManager.defaultStyleName()
                else labels.getOrNull(flowerModes.indexOf(selected)) ?: "花漾字"
            mLlContainer.visibility = VISIBLE
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val heightMeasure = MeasureSpec.makeMeasureSpec(instance.heightForCandidatesArea, MeasureSpec.EXACTLY)
        val widthMeasure = MeasureSpec.makeMeasureSpec(instance.skbWidth, MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasure, heightMeasure)
    }

    private fun showViewVisibility(candidatesContainer: View) {
        if(candidatesContainer === mCandidatesMenuContainer){
            mCandidatesMenuContainer.visibility = VISIBLE
            mCandidatesDataContainer.visibility = GONE
        } else {
            mCandidatesMenuContainer.visibility = GONE
            mCandidatesDataContainer.visibility = VISIBLE
        }
    }

    // 刷新主题
    fun updateTheme(textColor: Int) {
        initMenuView()
        initCandidateView()
        updateMenuSettingIcon(textColor)
        mHeaderTitle.setTextColor(textColor)
        mHeaderBackBtn.drawable?.setTint(textColor)
        mComposingView.setTextColor(textColor)
        mRightArrowBtn.drawable.setTint(textColor)
        mMenuRightArrowBtn.drawable.setTint(textColor)
        mCandidatesAdapter.notifyChanged()
        mCandidatesMenuAdapter.notifyChanged()
        mFlowerType.setTextColor(textColor)
        applyLiquidGlassTextStyle()
    }

    private companion object {
        private const val CANDIDATES_EMPTY_DELAY = 100L
    }
}
