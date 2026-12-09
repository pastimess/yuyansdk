package com.yuyan.imemodule.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.text.TextWatcher
import android.text.Editable
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.navigation.fragment.findNavController
import androidx.preference.PreferenceCategory
import com.yuyan.imemodule.R
import com.yuyan.imemodule.application.CustomConstant
import com.yuyan.imemodule.data.flower.FlowerTypefaceMode
import com.yuyan.imemodule.data.flower.FlowerTypefaceStyleManager
import com.yuyan.imemodule.ui.fragment.base.CsPreferenceFragment
import com.yuyan.imemodule.utils.addCategory
import com.yuyan.imemodule.utils.addPreference
import androidx.core.net.toUri
import com.yuyan.imemodule.ui.setup.SetupActivity
import splitties.dimensions.dp

class ImeSettingsFragment : CsPreferenceFragment() {

    private fun PreferenceCategory.addDestinationPreference(
        @StringRes title: Int,
        @DrawableRes icon: Int,
        @IdRes destination: Int
    ) {
        addPreference(title, icon = icon) {
            findNavController().navigate(destination)
        }
    }

    private fun showFlowerTypefaceManager() {
        fun refreshManager() = showFlowerTypefaceManager()
        fun editStyle(styleId: String? = null) {
            val old = styleId?.let(FlowerTypefaceStyleManager::find)
            val layout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(8), dp(20), dp(4))
            }
            fun addField(hintText: String, value: String = "") = EditText(requireContext()).apply {
                hint = hintText
                setText(value)
                isSingleLine = true
                layout.addView(this, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ))
            }
            val name = addField("样式名称", old?.name.orEmpty())
            val prefix = addField("前缀装饰（可留空）", old?.prefix.orEmpty())
            val separator = addField("字符间装饰符（可留空）", old?.separator.orEmpty())
            val suffix = addField("后缀装饰（可留空）", old?.suffix.orEmpty())
            val mapping = addField("转换规则，例如 a=α,b=β", old?.mapping.orEmpty())
            val preview = TextView(requireContext()).apply { setPadding(0, dp(10), 0, dp(10)) }
            layout.addView(preview)
            fun updatePreview() {
                preview.text = "预览：" + FlowerTypefaceStyleManager.previewValues(
                    prefix.text.toString(), separator.text.toString(),
                    suffix.text.toString(), mapping.text.toString()
                )
            }
            val watcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = updatePreview()
                override fun afterTextChanged(s: Editable?) = Unit
            }
            listOf(prefix, separator, suffix, mapping).forEach { it.addTextChangedListener(watcher) }
            updatePreview()
            AlertDialog.Builder(requireContext())
                .setTitle(if (old == null) "新建自定义花漾字" else "编辑自定义花漾字")
                .setView(ScrollView(requireContext()).apply { addView(layout) })
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.save) { _, _ ->
                    val styleName = name.text.toString().trim()
                    if (styleName.isEmpty()) {
                        Toast.makeText(requireContext(), "请填写样式名称", Toast.LENGTH_SHORT).show()
                    } else {
                        val id = FlowerTypefaceStyleManager.save(
                            styleId, styleName, prefix.text.toString(), separator.text.toString(),
                            suffix.text.toString(), mapping.text.toString()
                        )
                        FlowerTypefaceStyleManager.setDefault(id)
                        FlowerTypefaceStyleManager.apply(id)
                        CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Custom)
                        refreshManager()
                    }
                }
                .show()
        }

        val styles = FlowerTypefaceStyleManager.all()
        val labels = styles.map {
            it.name + if (it.id == FlowerTypefaceStyleManager.defaultId()) "（默认）" else ""
        }.toTypedArray()
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("自定义花漾字样式管理")
            .setItems(labels) { _, index ->
                val style = styles[index]
                AlertDialog.Builder(requireContext())
                    .setTitle(style.name)
                    .setItems(arrayOf("编辑", "应用", "设为默认", "删除")) { _, action ->
                        when (action) {
                            0 -> editStyle(style.id)
                            1 -> {
                                FlowerTypefaceStyleManager.apply(style.id)
                                CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Custom)
                                Toast.makeText(requireContext(), "已应用：${style.name}", Toast.LENGTH_SHORT).show()
                            }
                            2 -> {
                                FlowerTypefaceStyleManager.setDefault(style.id)
                                FlowerTypefaceStyleManager.apply(style.id)
                                CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Custom)
                                refreshManager()
                            }
                            3 -> AlertDialog.Builder(requireContext())
                                .setTitle("删除自定义样式")
                                .setMessage("确定删除“${style.name}”吗？")
                                .setNegativeButton(android.R.string.cancel, null)
                                .setPositiveButton(R.string.delete) { _, _ ->
                                    FlowerTypefaceStyleManager.delete(style.id)
                                    if (FlowerTypefaceStyleManager.all().isEmpty()) {
                                        CustomConstant.setFlowerTypeface(FlowerTypefaceMode.Disabled)
                                    } else {
                                        FlowerTypefaceStyleManager.applyDefault()
                                    }
                                    refreshManager()
                                }
                                .show()
                        }
                    }
                    .show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton("新增样式") { _, _ -> editStyle() }
            .create()
        dialog.show()
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceScreen = preferenceManager.createPreferenceScreen(requireContext()).apply {
            addCategory(R.string.input_methods) {
                isIconSpaceReserved = false

                if (SetupActivity.shouldShowUp()) {
                    addDestinationPreference(
                        R.string.enable_ime,
                        R.drawable.ic_menu_language,
                        R.id.action_settingsFragment_to_setupActivity
                    )
                }
                addDestinationPreference(
                    R.string.setting_ime_input,
                    R.drawable.ic_menu_language,
                    R.id.action_settingsFragment_to_inputSettingsFragment
                )
                addDestinationPreference(
                    R.string.ime_settings_handwriting,
                    R.drawable.ic_menu_handwriting,
                    R.id.action_settingsFragment_to_handwritingSettingsFragment
                )
            }
            addCategory(R.string.keyboard) {
                isIconSpaceReserved = false
                addPreference("自定义花漾字样式管理", "创建、编辑、应用和管理自己的花漾字样式", R.drawable.ic_menu_flower) {
                    showFlowerTypefaceManager()
                }
                addDestinationPreference(
                    R.string.theme,
                    R.drawable.ic_menu_theme,
                    R.id.action_settingsFragment_to_themeSettingsFragment
                )
                addDestinationPreference(
                    R.string.keyboard_feedback,
                    R.drawable.ic_menu_touch,
                    R.id.action_settingsFragment_to_keyboardFeedbackFragment
                )
                addDestinationPreference(
                    R.string.setting_ime_keyboard,
                    R.drawable.ic_menu_keyboard,
                    R.id.action_settingsFragment_to_keyboardSettingFragment
                )
                addDestinationPreference(
                    R.string.clipboard,
                    R.drawable.ic_menu_clipboard,
                    R.id.action_settingsFragment_to_clipboardSettingsFragment
                )

                addDestinationPreference(
                    R.string.full_display_keyboard,
                    R.drawable.ic_menu_keyboard_full,
                    R.id.action_settingsFragment_to_fullDisplayKeyboardFragment
                )
            }
            addCategory(R.string.advanced) {
                isIconSpaceReserved = false
                addDestinationPreference(
                    R.string.setting_ime_other,
                    R.drawable.ic_menu_more_horiz,
                    R.id.action_settingsFragment_to_otherSettingsFragment
                )
                addPreference(R.string.feedback,"",
                    R.drawable.ic_menu_edit,) {
                    startActivity(Intent(Intent.ACTION_VIEW, CustomConstant.FEEDBACK_TXC_REPO.toUri()))
                }
                addDestinationPreference(
                    R.string.about,
                    R.drawable.ic_menu_feedback,
                    R.id.action_settingsFragment_to_aboutFragment
                )
            }
        }
    }
}