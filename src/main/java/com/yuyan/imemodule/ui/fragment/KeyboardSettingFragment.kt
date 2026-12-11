package com.yuyan.imemodule.ui.fragment

import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.appcompat.app.AlertDialog
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import com.yuyan.imemodule.application.CustomConstant
import com.yuyan.imemodule.data.flower.FlowerTypefaceMode
import com.yuyan.imemodule.data.flower.FlowerTypefaceStyleManager
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.singleton.EnvironmentSingleton
import com.yuyan.imemodule.ui.fragment.base.ManagedPreferenceFragment
import com.yuyan.imemodule.utils.KeyboardLoaderUtil
import com.yuyan.imemodule.utils.addCategory

class KeyboardSettingFragment : ManagedPreferenceFragment(AppPrefs.getInstance().keyboardSetting) {

    override fun onPreferenceUiCreated(screen: PreferenceScreen) {
        super.onPreferenceUiCreated(screen)

        // 花漾字设置恢复到当前设置列表，不再依赖候选栏里隐藏的入口才能读取配置。
        screen.addCategory("花漾字设置") {
            addPreference(SwitchPreferenceCompat(context).apply {
                key = FLOWER_ENABLED_KEY
                title = "启用花漾字"
                summary = "开启后，输入文字将使用所选花漾字样式"
                isPersistent = false
                isChecked = CustomConstant.flowerTypeface != FlowerTypefaceMode.Disabled
                setOnPreferenceChangeListener { _, newValue ->
                    val enabled = newValue as Boolean
                    if (enabled) {
                        val mode = CustomConstant.lastFlowerTypeface
                            .takeIf { it != FlowerTypefaceMode.Disabled } ?: FlowerTypefaceMode.Mars
                        CustomConstant.setFlowerTypeface(mode)
                    } else {
                        CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Disabled)
                    }
                    true
                }
            })

            addPreference(ListPreference(context).apply {
                key = FLOWER_DEFAULT_KEY
                title = "花漾字默认样式"
                summary = "选择启用花漾字时默认使用的样式"
                isPersistent = false
                entries = FLOWER_MODE_LABELS
                entryValues = FLOWER_MODE_VALUES
                value = CustomConstant.lastFlowerTypeface.name
                setOnPreferenceChangeListener { _, newValue ->
                    val mode = runCatching { FlowerTypefaceMode.valueOf(newValue as String) }
                        .getOrDefault(FlowerTypefaceMode.Mars)
                    val enabled = CustomConstant.flowerTypeface != FlowerTypefaceMode.Disabled
                    CustomConstant.setFlowerTypeface(mode)
                    if (!enabled) CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Disabled)
                    if (mode == FlowerTypefaceMode.Custom && FlowerTypefaceStyleManager.find(FlowerTypefaceStyleManager.defaultId()) == null) {
                        showCustomFlowerStyleDialog()
                    }
                    true
                }
            })

            addPreference(Preference(context).apply {
                key = FLOWER_CUSTOM_KEY
                title = "花漾字自定义"
                summary = "编辑自定义样式、字符映射，并设为默认"
                setOnPreferenceClickListener {
                    showCustomFlowerStyleDialog()
                    true
                }
            })
        }
    }

    private fun showCustomFlowerStyleDialog() {
        val existing = FlowerTypefaceStyleManager.find(FlowerTypefaceStyleManager.defaultId())
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }

        fun addField(hintText: String, value: String = "", multiline: Boolean = false): EditText {
            val field = EditText(requireContext()).apply {
                hint = hintText
                setText(value)
                inputType = InputType.TYPE_CLASS_TEXT or if (multiline) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0
                setSingleLine(!multiline)
                if (multiline) minLines = 2
            }
            container.addView(field, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            return field
        }

        val name = addField("样式名称", existing?.name ?: "我的花漾字")
        val prefix = addField("前缀（可留空）", existing?.prefix.orEmpty())
        val separator = addField("字符分隔符（可留空）", existing?.separator.orEmpty())
        val suffix = addField("后缀（可留空）", existing?.suffix.orEmpty())
        val mapping = addField("字符映射，例如：a=α,b=β", existing?.mapping.orEmpty(), true)

        val scroll = ScrollView(requireContext()).apply {
            addView(container)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(360)
            )
        }

        AlertDialog.Builder(requireContext())
            .setTitle("花漾字自定义")
            .setView(scroll)
            .setPositiveButton("保存并设为默认") { _, _ ->
                val styleName = name.text.toString().trim().ifBlank { "我的花漾字" }
                val id = FlowerTypefaceStyleManager.save(
                    existing?.id,
                    styleName,
                    prefix.text.toString(),
                    separator.text.toString(),
                    suffix.text.toString(),
                    mapping.text.toString()
                )
                FlowerTypefaceStyleManager.setDefault(id)
                CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Custom)
                findPreference<ListPreference>(FLOWER_DEFAULT_KEY)?.value = FlowerTypefaceMode.Custom.name
                findPreference<SwitchPreferenceCompat>(FLOWER_ENABLED_KEY)?.isChecked = true
                findPreference<Preference>(FLOWER_CUSTOM_KEY)?.summary = "默认样式：$styleName"
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onStop() {
        super.onStop()
        EnvironmentSingleton.instance.initData()
        KeyboardLoaderUtil.instance.clearKeyboardMap()
        KeyboardManager.instance.clearKeyboard()
    }

    private companion object {
        const val FLOWER_ENABLED_KEY = "flower_typeface_enabled_settings"
        const val FLOWER_DEFAULT_KEY = "flower_typeface_default_settings"
        const val FLOWER_CUSTOM_KEY = "flower_typeface_custom_settings"

        val FLOWER_MODE_LABELS = arrayOf(
            "火星文", "花藤字", "凌乱字", "发芽字", "雾霾字",
            "禁止查阅", "长草字", "起风了", "自定义花漾字"
        )
        val FLOWER_MODE_VALUES = arrayOf(
            FlowerTypefaceMode.Mars.name,
            FlowerTypefaceMode.FlowerVine.name,
            FlowerTypefaceMode.Messy.name,
            FlowerTypefaceMode.Germinate.name,
            FlowerTypefaceMode.Fog.name,
            FlowerTypefaceMode.ProhibitAccess.name,
            FlowerTypefaceMode.Grass.name,
            FlowerTypefaceMode.Wind.name,
            FlowerTypefaceMode.Custom.name
        )
    }
}
