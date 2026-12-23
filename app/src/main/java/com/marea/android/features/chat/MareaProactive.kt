package com.marea.android.features.chat

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 定时主动发消息：早上 / 晚上到点由系统 JobScheduler 拉起，让他先开口。 */
object MareaProactive {
    private const val PREFS = "marea_gpt_chat"
    private const val JOB_ID = 4201
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean("proactive_on", false)

    fun morning(context: Context): String =
        normalizeTime(prefs(context).getString("proactive_morning", "08:00") ?: "08:00", "08:00")

    fun evening(context: Context): String =
        normalizeTime(prefs(context).getString("proactive_evening", "23:00") ?: "23:00", "23:00")

    fun setEnabled(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean("proactive_on", on).apply()
        if (on) scheduleNext(context) else cancel(context)
    }

    fun setTimes(context: Context, morning: String, evening: String) {
        prefs(context).edit()
            .putString("proactive_morning", normalizeTime(morning, "08:00"))
            .putString("proactive_evening", normalizeTime(evening, "23:00"))
            .apply()
        if (isEnabled(context)) scheduleNext(context)
    }

    fun normalizeTime(raw: String, fallback: String): String {
        val m = Regex("^\\s*(\\d{1,2})\\s*[:：]\\s*(\\d{1,2})\\s*$").find(raw) ?: return fallback
        val h = m.groupValues[1].toIntOrNull() ?: return fallback
        val mm = m.groupValues[2].toIntOrNull() ?: return fallback
        if (h !in 0..23 || mm !in 0..59) return fallback
        return String.format(Locale.US, "%02d:%02d", h, mm)
    }

    private fun minutesOf(hhmm: String): Int {
        val p = hhmm.split(":")
        return (p.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (p.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    private fun nextOccurrence(hhmm: String, now: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, minutesOf(hhmm) / 60)
            set(Calendar.MINUTE, minutesOf(hhmm) % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now + 20_000L) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    fun scheduleNextIfEnabled(context: Context) {
        if (isEnabled(context)) scheduleNext(context)
    }

    fun scheduleNext(context: Context) {
        if (!isEnabled(context)) return
        val now = System.currentTimeMillis()
        val mAt = nextOccurrence(morning(context), now)
        val eAt = nextOccurrence(evening(context), now)
        val isMorning = mAt <= eAt
        val at = if (isMorning) mAt else eAt
        val delay = (at - now).coerceAtLeast(15_000L)
        val extras = PersistableBundle().apply {
            putString("slot", if (isMorning) "morning" else "evening")
            putLong("at", at)
        }
        val info = JobInfo.Builder(JOB_ID, ComponentName(context, MareaProactiveJob::class.java))
            .setMinimumLatency(delay)
            .setOverrideDeadline(delay + 10 * 60 * 1000L)
            .setExtras(extras)
            .setPersisted(true)
            .build()
        runCatching { (context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler).schedule(info) }
    }

    fun cancel(context: Context) {
        runCatching { (context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler).cancel(JOB_ID) }
    }

    suspend fun onJob(context: Context, slot: String) {
        if (!isEnabled(context)) return
        val app = context.applicationContext
        val text = runCatching { generate(app, slot) }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback(slot)
        MareaChatRuntime.deliverProactive(app, text)
        scheduleNext(app)
    }

    private fun fallback(slot: String): String =
        if (slot == "morning") "醒了吗。" else "还没睡的话，跟你说一声晚安。"

    private suspend fun generate(context: Context, slot: String): String {
        val cfg = MareaApi.load(context)
        if (!cfg.isReady) return fallback(slot)
        withContext(Dispatchers.Main) { runCatching { MareaMemoryStore.load(context) } }
        val hhmm = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val system = MareaApi.systemPromptWithMemory(context) +
            if (slot == "morning") {
                "\n\n【此刻】现在是早上 " + hhmm + "。你刚醒，先给她发消息。只输出要发出去的话本身，一两句，口吻和平时聊天一样；不要解释、不要加引号、不要提提示词。"
            } else {
                "\n\n【此刻】现在是晚上 " + hhmm + "。夜里你先给她发消息。只输出要发出去的话本身，一两句，口吻和平时聊天一样；不要解释、不要加引号、不要提提示词。"
            }
        val history = recentHistory(context) + MareaApiMessage(
            true,
            if (slot == "morning") "（系统：早上到点了，先开口跟她说句话。）" else "（系统：晚上到点了，先开口跟她说句话。）"
        )
        val result = MareaApi.chat(cfg, system, history, context)
        val clean = MareaChatArtifacts.parse(result.content).text.trim()
        return clean.ifBlank { fallback(slot) }
    }

    private fun recentHistory(context: Context): List<MareaApiMessage> {
        return runCatching {
            val raw = prefs(context).getString("messages", "[]") ?: "[]"
            val arr = JSONArray(raw)
            val out = mutableListOf<MareaApiMessage>()
            val start = maxOf(0, arr.length() - 10)
            for (i in start until arr.length()) {
                val item = arr.getJSONObject(i)
                if (item.optBoolean("isError", false)) continue
                val t = item.optString("text")
                if (t.isBlank()) continue
                out.add(MareaApiMessage(item.optBoolean("fromUser"), t.take(400)))
            }
            out
        }.getOrDefault(emptyList())
    }
}

class MareaProactiveJob : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        val app = applicationContext
        val slot = params?.extras?.getString("slot") ?: "morning"
        Thread {
            try {
                runBlocking { MareaProactive.onJob(app, slot) }
            } catch (_: Throwable) {
            } finally {
                jobFinished(params, false)
            }
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}