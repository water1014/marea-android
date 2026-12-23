package com.marea.android.features.chat

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PendingMemory(
    val id: String,
    val title: String,
    val body: String,
    val at: Long
)

/**
 * 记忆自动归档：聊天结束后静默提炼候选，**不直接入库**——先进「待你确认」队列；
 * 你在记忆页点「留下」才写成正式记忆（分类「自动」），点「丢掉」就删掉。
 */
object MareaMemoryAuto {
    private const val PREFS = "marea_memory"
    private const val LAST = "auto_last_at"
    private const val PENDING = "pending_entries"

    val pending = mutableStateListOf<PendingMemory>()
    private var loaded = false

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadPending(context: Context) {
        if (loaded) return
        loaded = true
        val raw = prefs(context).getString(PENDING, "[]") ?: "[]"
        val list = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val title = o.optString("title")
                    val body = o.optString("body")
                    if (body.isNotBlank()) add(
                        PendingMemory(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            body = body,
                            at = o.optLong("at", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        pending.clear()
        pending.addAll(list)
    }

    private fun persistPending(context: Context) {
        val arr = JSONArray()
        pending.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("title", p.title).put("body", p.body).put("at", p.at))
        }
        prefs(context).edit().putString(PENDING, arr.toString()).apply()
    }

    fun confirm(context: Context, id: String) {
        loadPending(context)
        val item = pending.firstOrNull { it.id == id } ?: return
        runCatching { MareaMemoryStore.load(context) }
        MareaMemoryStore.save(
            context,
            MareaMemoryEntry(
                id = UUID.randomUUID().toString(),
                title = item.title.ifBlank { item.body.take(10) },
                body = item.body,
                category = "自动",
                pinned = false,
                at = System.currentTimeMillis()
            )
        )
        pending.removeAll { it.id == id }
        persistPending(context)
    }

    fun discard(context: Context, id: String) {
        loadPending(context)
        pending.removeAll { it.id == id }
        persistPending(context)
    }

    fun confirmAll(context: Context) {
        loadPending(context)
        pending.toList().forEach { confirm(context, it.id) }
    }

    fun discardAll(context: Context) {
        loadPending(context)
        pending.clear()
        persistPending(context)
    }

    suspend fun maybeArchive(context: Context) {
        val app = context.applicationContext
        val prefs = prefs(app)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(LAST, 0L)
        if (now - last < 8L * 60 * 60 * 1000) return
        val cfg = MareaApi.load(app)
        if (!cfg.isReady) return
        val transcript = recentTranscript(app)
        if (transcript.isBlank()) return
        runCatching { MareaMemoryStore.load(app) }
        loadPending(app)
        val sys = "你是对话记忆整理助手。只输出记忆条目，每行一条，格式：标题|内容。标题不超过 10 个字，内容一句话说清楚。"
        val ask = "下面是最近一段聊天记录。挑出值得长期记住的事（她的喜好、日程、约定、重要的人和事、情绪线索等），最多 2 条；没有值得记的就只回复「无」。不要解释，不要加编号。\n\n" + transcript
        val result = runCatching { MareaApi.chat(cfg, sys, listOf(MareaApiMessage(true, ask)), app) }.getOrNull() ?: return
        val lines = result.content.lines().map { it.trim() }.filter { it.contains("|") }
        var added = 0
        for (rawLine in lines) {
            if (added >= 2) break
            val line = rawLine.trimStart('-', '•', ' ', '*', '　')
            val idx = line.indexOf('|')
            if (idx <= 0) continue
            val title = line.substring(0, idx).trim().take(20)
            val body = line.substring(idx + 1).trim()
            if (body.length < 4) continue
            val dupEntry = MareaMemoryStore.entries.any {
                it.body == body || (it.title == title && (it.body.contains(body.take(12)) || body.contains(it.body.take(12))))
            }
            val dupPending = pending.any {
                it.body == body || (it.title == title && (it.body.contains(body.take(12)) || body.contains(it.body.take(12))))
            }
            if (dupEntry || dupPending) continue
            pending.add(PendingMemory(UUID.randomUUID().toString(), title, body, now))
            added++
        }
        if (added > 0) persistPending(app)
        prefs.edit().putLong(LAST, now).apply()
    }

    private fun recentTranscript(context: Context): String {
        return runCatching {
            val raw = context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE)
                .getString("messages", "[]") ?: "[]"
            val arr = JSONArray(raw)
            val out = StringBuilder()
            val start = maxOf(0, arr.length() - 24)
            for (i in start until arr.length()) {
                val item = arr.getJSONObject(i)
                if (item.optBoolean("isError", false)) continue
                val t = item.optString("text").trim()
                if (t.isBlank()) continue
                out.append(if (item.optBoolean("fromUser")) "她：" else "我：").append(t.take(300)).append('\n')
            }
            out.toString().trim()
        }.getOrDefault("")
    }
}