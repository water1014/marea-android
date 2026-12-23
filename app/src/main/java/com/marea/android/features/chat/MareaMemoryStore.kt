package com.marea.android.features.chat

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class MareaMemoryEntry(
    val id: String,
    val title: String,
    val body: String,
    val category: String,
    val pinned: Boolean,
    val at: Long
)

/** 本地长期记忆：存在本机，可在记忆页增删改/置顶，并注入聊天 system prompt。 */
object MareaMemoryStore {
    private const val PREFS = "marea_memory"
    private const val KEY = "entries"
    val entries = mutableStateListOf<MareaMemoryEntry>()
    val categories = listOf("关系", "关键", "生活", "纪念日", "自动")
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val parsed = runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    add(
                        MareaMemoryEntry(
                            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = item.optString("title"),
                            body = item.optString("body"),
                            category = item.optString("category").ifBlank { "生活" },
                            pinned = item.optBoolean("pinned", false),
                            at = item.optLong("at", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        entries.clear()
        entries.addAll(parsed.sortedWith(compareByDescending<MareaMemoryEntry> { it.pinned }.thenByDescending { it.at }))
    }

    private fun persist(context: Context) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("title", entry.title)
                    .put("body", entry.body)
                    .put("category", entry.category)
                    .put("pinned", entry.pinned)
                    .put("at", entry.at)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    private fun resort() {
        val sorted = entries.sortedWith(compareByDescending<MareaMemoryEntry> { it.pinned }.thenByDescending { it.at })
        entries.clear()
        entries.addAll(sorted)
    }

    fun save(context: Context, entry: MareaMemoryEntry) {
        load(context)
        val index = entries.indexOfFirst { it.id == entry.id }
        if (index >= 0) entries[index] = entry else entries.add(entry)
        resort()
        persist(context)
    }

    fun togglePin(context: Context, id: String) {
        val index = entries.indexOfFirst { it.id == id }
        if (index >= 0) {
            entries[index] = entries[index].copy(pinned = !entries[index].pinned)
            resort()
            persist(context)
        }
    }

    fun remove(context: Context, id: String) {
        entries.removeAll { it.id == id }
        persist(context)
    }

    /** 按关键词（两字滑窗）在本地检索相关记忆；置顶略加分，最多 limit 条。 */
    fun recall(query: String, limit: Int = 4): List<MareaMemoryEntry> {
        val q = query.trim().replace(Regex("\\s+"), " ")
        if (q.isEmpty() || entries.isEmpty()) return emptyList()
        val grams = LinkedHashSet<String>()
        for (i in 0 until q.length - 1) {
            val g = q.substring(i, i + 2).trim()
            if (g.length == 2) grams.add(g)
        }
        if (grams.isEmpty()) return emptyList()
        return entries.map { e ->
            val text = e.title + " " + e.body + " " + e.category
            var score = 0
            for (g in grams) if (text.contains(g)) score += 1
            if (e.pinned) score += 1
            e to score
        }.filter { it.second >= 2 }
            .sortedWith(compareByDescending<Pair<MareaMemoryEntry, Int>> { it.second }.thenByDescending { it.first.at })
            .take(limit)
            .map { it.first }
    }
    /** 聊天注入：有 query 且命中时只带相关的最多 4 条；没命中就退回置顶/最新摘要。 */
    fun digestFor(query: String?): String {
        if (entries.isEmpty()) return ""
        if (!query.isNullOrBlank()) {
            val rel = recall(query)
            if (rel.isNotEmpty()) {
                val lines = rel.joinToString("\n") { "- " + it.title + "：" + it.body }
                return "【长期记忆 · 与当前对话相关】\n" + lines.take(1000)
            }
        }
        return digest()
    }
    /** 注入聊天的记忆摘要：置顶最多 6 条 + 最新 4 条，去重，限制长度。 */
    fun digest(): String {
        if (entries.isEmpty()) return ""
        val pinned = entries.filter { it.pinned }.take(6)
        val latest = entries.sortedByDescending { it.at }.filter { item -> pinned.none { it.id == item.id } }.take(4)
        val lines = (pinned + latest).joinToString("\n") { "- " + it.title + "：" + it.body }
        return "【长期记忆】\n" + lines.take(1200)
    }
}
