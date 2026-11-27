package com.ledocs.app.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.min

data class SearchHitResult(val uri: String, val name: String, val snippet: String, val score: Int, val kind: String)

class TextSearchIndex(context: Context) {
    private val file = File(context.filesDir, "search_index.json")
    private val lock = Any()

    data class Entry(val uri: String, val name: String, val text: String, val kind: String, val updated: Long)

    private fun load(): MutableMap<String, Entry> = synchronized(lock) {
        if (!file.exists()) return mutableMapOf()
        runCatching {
            val arr = JSONArray(file.readText())
            val map = mutableMapOf<String, Entry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uri = o.optString("uri"); if (uri.isBlank()) continue
                map[uri] = Entry(uri, o.optString("name"), o.optString("text"), o.optString("kind","doc"), o.optLong("updated"))
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    private fun save(map: Map<String, Entry>) = synchronized(lock) {
        val arr = JSONArray()
        for (e in map.values.sortedByDescending { it.updated }.take(500)) {
            arr.put(JSONObject().put("uri", e.uri).put("name", e.name).put("text", e.text.take(20000)).put("kind", e.kind).put("updated", e.updated))
        }
        file.writeText(arr.toString())
    }

    fun index(uri: String, name: String, text: String, kind: String = "doc") {
        val m = load()
        m[uri] = Entry(uri, name, text.take(20000), kind, System.currentTimeMillis())
        save(m)
    }

    fun remove(uri: String) { val m = load(); m.remove(uri); save(m) }

    fun search(query: String, limit: Int = 30): List<SearchHitResult> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        val terms = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        val m = load()
        val out = mutableListOf<SearchHitResult>()
        for (e in m.values) {
            val hay = (e.name + "\n" + e.text).lowercase()
            var score = 0
            for (t in terms) {
                var idx = 0
                while (true) { val p = hay.indexOf(t, idx); if (p < 0) break; score++; idx = p + t.length; if (score > 200) break }
                if (e.name.lowercase().contains(t)) score += 5
            }
            if (score <= 0) continue
            val pos = terms.firstNotNullOfOrNull { t -> hay.indexOf(t).takeIf { it >= 0 } } ?: 0
            val start = (pos - 40).coerceAtLeast(0)
            val end = min(hay.length, pos + 120)
            val snippet = (e.name + "\n" + e.text).substring(start, end).replace('\n', ' ').trim()
            out += SearchHitResult(e.uri, e.name, snippet, score, e.kind)
        }
        return out.sortedByDescending { it.score }.take(limit)
    }
}
