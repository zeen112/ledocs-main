package com.ledocs.app.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DocTag(val id: String, val name: String, val color: Int = 0)

class DocTagsStore(context: Context) {
    private val file = File(context.filesDir, "doc_tags.json")
    private val lock = Any()

    fun load(): MutableMap<String, MutableSet<String>> = synchronized(lock) {
        if (!file.exists()) return mutableMapOf()
        runCatching {
            val root = JSONObject(file.readText())
            val obj = root.optJSONObject("docTags") ?: JSONObject()
            val map = mutableMapOf<String, MutableSet<String>>()
            for (k in obj.keys()) {
                val arr = obj.optJSONArray(k) ?: continue
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) set += arr.optString(i)
                if (set.isNotEmpty()) map[k] = set
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    fun save(map: Map<String, Set<String>>) = synchronized(lock) {
        val root = JSONObject()
        val obj = JSONObject()
        for ((k, v) in map) { if (v.isNotEmpty()) obj.put(k, JSONArray(v.toList())) }
        root.put("docTags", obj)
        file.writeText(root.toString())
    }

    fun tagsFor(uri: String): Set<String> = load()[uri] ?: emptySet()
    fun setTags(uri: String, tags: Set<String>) { val m = load(); if (tags.isEmpty()) m.remove(uri) else m[uri] = tags.toMutableSet(); save(m) }
    fun addTag(uri: String, tag: String) { val m = load(); val s = m.getOrPut(uri) { mutableSetOf() }; s += tag.trim().lowercase(); save(m) }
    fun removeTag(uri: String, tag: String) { val m = load(); m[uri]?.remove(tag); if (m[uri].isNullOrEmpty()) m.remove(uri); save(m) }
    fun allTags(): List<String> = load().values.flatten().map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct().sorted()

    fun autoTags(name: String, text: String = ""): Set<String> {
        val src = "$name $text".lowercase()
        val out = mutableSetOf<String>()
        fun has(vararg kws: String) = kws.any { src.contains(it) }
        if (has("invoice", "faktur", "tagihan")) out += "invoice"
        if (has("receipt", "kwitansi", "struk")) out += "receipt"
        if (has("contract", "kontrak", "perjanjian")) out += "contract"
        if (has("report", "laporan")) out += "report"
        if (has("letter", "surat")) out += "letter"
        if (has("form", "formulir")) out += "form"
        if (has("id", "ktp", "passport", "paspor", "identitas")) out += "identity"
        if (has("scan", "pindai")) out += "scan"
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext in setOf("jpg","jpeg","png","webp")) out += "image"
        if (ext == "pdf") out += "pdf"
        return out
    }
}
