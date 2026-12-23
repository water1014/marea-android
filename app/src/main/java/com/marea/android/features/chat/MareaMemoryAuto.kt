package com.marea.android.features.chat

import android.content.Context
import org.json.JSONArray
import java.util.UUID

/** 聊天结束后静默归档：隔一阵把最近聊天里值得记住的事写进记忆库（最多 2 条，分类「自动」）。 */
object MareaMemoryAuto {
    private const val PREFS = "marea_memory"
    private const val LAST = "auto_last_at"

    suspend fun maybeArchive(context: Context) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(LAST, 0L)
        if (now - last < 8L * 60 * 60 * 1000) return
        val cfg = MareaApi.load(app)
        if (!cfg.isReady) return
        val transcript = recentTranscript(app)
        if (transcript.isBlank()) return
        runCatching { MareaMemoryStore.load(app) }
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
            if (MareaMemoryStore.entries.any { it.body == body || (it.title == title && (it.body.contains(body.take(12)) || body.contains(it.body.take(12)))) }) continue
            MareaMemoryStore.save(
                app,
                MareaMemoryEntry(
                    id = UUID.randomUUID().toString(),
                    title = title.ifBlank { body.take(10) },
                    body = body,
                    category = "自动",
                    pinned = false,
                    at = System.currentTimeMillis()
                )
            )
            added++
        }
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