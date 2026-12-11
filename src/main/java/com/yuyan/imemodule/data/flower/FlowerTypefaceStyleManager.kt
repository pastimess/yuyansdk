package com.yuyan.imemodule.data.flower

import com.yuyan.imemodule.prefs.AppPrefs
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Persisted user-defined flower typeface profiles. Mapping syntax: a=α,b=β. */
object FlowerTypefaceStyleManager {
    data class Style(val id: String, val name: String, val prefix: String, val separator: String, val suffix: String, val mapping: String)

    private fun readArray(): JSONArray = try { JSONArray(AppPrefs.getInstance().internal.flowerTypefaceStyles.getValue()) } catch (_: Exception) { JSONArray() }
    private fun writeArray(array: JSONArray) { AppPrefs.getInstance().internal.flowerTypefaceStyles.setValue(array.toString()) }

    fun all(): List<Style> {
        val array = readArray()
        return (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            Style(item.optString("id"), item.optString("name"), item.optString("prefix"), item.optString("separator"), item.optString("suffix"), item.optString("mapping"))
        }
    }
    fun find(id: String): Style? = all().firstOrNull { it.id == id }
    fun defaultId(): String = AppPrefs.getInstance().internal.flowerTypefaceDefaultStyle.getValue()
    fun defaultStyleName(): String = find(defaultId())?.name ?: "自定义"

    fun save(id: String?, name: String, prefix: String, separator: String, suffix: String, mapping: String): String {
        val array = readArray()
        val key = id ?: UUID.randomUUID().toString()
        val item = JSONObject().put("id", key).put("name", name).put("prefix", prefix).put("separator", separator).put("suffix", suffix).put("mapping", mapping)
        var replaced = false
        for (i in 0 until array.length()) if (array.optJSONObject(i)?.optString("id") == key) { array.put(i, item); replaced = true; break }
        if (!replaced) array.put(item)
        writeArray(array)
        if (defaultId().isBlank()) setDefault(key)
        return key
    }
    fun delete(id: String) {
        val remaining = all().filterNot { it.id == id }
        val array = JSONArray()
        remaining.forEach { array.put(JSONObject().put("id", it.id).put("name", it.name).put("prefix", it.prefix).put("separator", it.separator).put("suffix", it.suffix).put("mapping", it.mapping)) }
        writeArray(array)
        if (defaultId() == id) AppPrefs.getInstance().internal.flowerTypefaceDefaultStyle.setValue(remaining.firstOrNull()?.id ?: "")
    }
    fun setDefault(id: String) { AppPrefs.getInstance().internal.flowerTypefaceDefaultStyle.setValue(id) }
    fun apply(id: String) { setDefault(id) }
    fun applyDefault() { if (find(defaultId()) == null) all().firstOrNull()?.let { setDefault(it.id) } }

    fun convert(source: String): String {
        val style = find(defaultId()) ?: return source
        val rules = style.mapping.split(',').mapNotNull { token ->
            val pair = token.split('=', limit = 2)
            if (pair.size == 2 && pair[0].isNotEmpty()) pair[0] to pair[1] else null
        }.toMap()
        return style.prefix + source.map { rules[it.toString()] ?: it.toString() }.joinToString(style.separator) + style.suffix
    }
    fun previewValues(prefix: String, separator: String, suffix: String, mapping: String): String {
        val rules = mapping.split(',').mapNotNull { token ->
            val pair = token.split('=', limit = 2)
            if (pair.size == 2 && pair[0].isNotEmpty()) pair[0] to pair[1] else null
        }.toMap()
        return prefix + "Hello花漾字".map { rules[it.toString()] ?: it.toString() }.joinToString(separator) + suffix
    }
}