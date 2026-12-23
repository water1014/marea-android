package com.marea.android.features.chat

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

enum class MareaProvider(val id: String, val label: String, val defaultUrl: String) {
    DEEPSEEK("deepseek", "DeepSeek", "https://api.deepseek.com/v1"),
    OPENCODE("opencode", "OpenCode Go", "https://opencode.ai/zen/go/v1"),
    CUSTOM("custom", "OpenAI 兼容", "")
}

data class MareaApiConfig(
    val provider: MareaProvider,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val sessionId: String,
    val headersJson: String = "",
    val temperature: Float = 0.7f,
    val maxTokens: Int = 0,
    val contextLimit: Int = 40,
    val timeoutSec: Int = 120
) {
    val isReady: Boolean get() = baseUrl.isNotBlank() && model.isNotBlank()

    fun extraHeaders(): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        if (provider == MareaProvider.OPENCODE) {
            map["HTTP-Referer"] = "https://water1014.github.io/phone/"
            map["X-Title"] = "XIAOWO"
            map["x-opencode-session"] = sessionId
        }
        val raw = headersJson.trim()
        if (raw.isNotEmpty()) {
            runCatching {
                val obj = JSONObject(if (raw.startsWith("{")) raw else "{" + raw + "}")
                obj.keys().forEach { key -> map[key] = obj.optString(key) }
            }
        }
        return map
    }

    fun endpoint(path: String): String {
        val base = baseUrl.trim().trimEnd('/')
        if (base.endsWith(path)) return base
        return when {
            base.endsWith("/go") -> base + path
            base.endsWith("/v1") -> base + path
            else -> base + "/v1" + path
        }
    }
}

data class MareaTestResult(val message: String, val workingBaseUrl: String?)

data class MareaChatResult(val content: String, val reasoning: String?, val usageNote: String?)

data class MareaApiMessage(val fromUser: Boolean, val text: String, val imageUris: List<String> = emptyList())

object MareaApi {
    private const val PREFS = "marea_gpt_chat"
    private const val IMAGE_SEEN_NOTE = "\n\n【看图】对话里用户发来的图片都已经附在对应消息里，你能直接看到图里的内容。请直接根据看到的画面回应；绝对不要回答「图片是空的 / 图没过来 / 我看不到图片」。历史中若出现过这类说法，那是旧版本没把图传上去时留下的，现在已经修好，不再成立。"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun inferProvider(legacyUrl: String): MareaProvider {
        val u = legacyUrl.lowercase()
        return when {
            u.contains("opencode.ai") -> MareaProvider.OPENCODE
            u.contains("deepseek") -> MareaProvider.DEEPSEEK
            u.isBlank() -> MareaProvider.DEEPSEEK
            else -> MareaProvider.CUSTOM
        }
    }

    fun load(context: Context): MareaApiConfig {
        val p = prefs(context)
        val legacyUrl = p.getString("api_endpoint", "").orEmpty()
        val provider = MareaProvider.values()
            .firstOrNull { it.id == p.getString("provider", "") }
            ?: inferProvider(legacyUrl)
        val url = p.getString("cfg_" + provider.id + "_url", null)
            ?.takeIf { it.isNotBlank() }
            ?: (if (provider == MareaProvider.CUSTOM) legacyUrl else provider.defaultUrl)
        val model = p.getString("cfg_" + provider.id + "_model", null)
            ?: p.getString("model_name", "").orEmpty()
        val key = p.getString("cfg_" + provider.id + "_key", null)
            ?: p.getString("api_key", "").orEmpty()
        val session = p.getString("oc_session", null)
            ?: UUID.randomUUID().toString().also { p.edit().putString("oc_session", it).apply() }
        val headers = p.getString("cfg_" + provider.id + "_headers", "").orEmpty()
        return MareaApiConfig(
            provider, url, model, key, session, headers,
            temperature = p.getFloat("cfg_" + provider.id + "_temp", 0.7f),
            maxTokens = p.getInt("cfg_" + provider.id + "_maxtok", 0),
            contextLimit = p.getInt("cfg_" + provider.id + "_ctx", 40),
            timeoutSec = p.getInt("cfg_" + provider.id + "_timeout", 120)
        )
    }

    fun save(context: Context, cfg: MareaApiConfig) {
        prefs(context).edit()
            .putString("provider", cfg.provider.id)
            .putString("cfg_" + cfg.provider.id + "_url", cfg.baseUrl.trim())
            .putString("cfg_" + cfg.provider.id + "_model", cfg.model.trim())
            .putString("cfg_" + cfg.provider.id + "_key", cfg.apiKey.trim())
            .putString("cfg_" + cfg.provider.id + "_headers", cfg.headersJson.trim())
            .putFloat("cfg_" + cfg.provider.id + "_temp", cfg.temperature)
            .putInt("cfg_" + cfg.provider.id + "_maxtok", cfg.maxTokens)
            .putInt("cfg_" + cfg.provider.id + "_ctx", cfg.contextLimit)
            .putInt("cfg_" + cfg.provider.id + "_timeout", cfg.timeoutSec)
            .putString("api_endpoint", cfg.baseUrl.trim())
            .putString("model_name", cfg.model.trim())
            .putString("api_key", cfg.apiKey.trim())
            .apply()
    }

    fun systemPrompt(context: Context): String =
        prefs(context).getString("system_prompt", "").orEmpty()

    /** 人设 + 长期记忆摘要，聊天、动态共用同一份，避免哪边看不到她记的东西。 */
    fun systemPromptWithMemory(context: Context, query: String? = null): String {
        val base = systemPrompt(context)
        val digest = if (query == null) MareaMemoryStore.digest() else MareaMemoryStore.digestFor(query)
        return if (digest.isBlank()) base else base + "\n\n" + digest
    }

    fun saveSystemPrompt(context: Context, text: String) {
        prefs(context).edit().putString("system_prompt", text).apply()
    }

    private fun connect(cfg: MareaApiConfig, url: String, method: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15000
        c.readTimeout = cfg.timeoutSec.coerceIn(10, 600) * 1000
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("Accept", "application/json")
        if (cfg.apiKey.isNotBlank()) c.setRequestProperty("Authorization", "Bearer " + cfg.apiKey)
        cfg.extraHeaders().forEach { (k, v) -> c.setRequestProperty(k, v) }
        return c
    }

    private fun readBody(code: Int, stream: java.io.InputStream?): String =
        stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

    private fun errorOf(code: Int, body: String): String {
        val detail = runCatching {
            val o = JSONObject(body)
            o.optJSONObject("error")?.optString("message")
                ?: o.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
        val base = when (code) {
            401, 403 -> "Key 不对或请求头被覆盖"
            404 -> "地址不匹配"
            400 -> "参数或模型名有问题"
            429 -> "额度或频率被限"
            else -> "HTTP " + code
        }
        return if (detail.isNullOrBlank()) base else base + "｜" + detail
    }

    suspend fun listModels(cfg: MareaApiConfig): List<String> = withContext(Dispatchers.IO) {
        val c = connect(cfg, cfg.endpoint("/models"), "GET")
        try {
            val code = c.responseCode
            val body = readBody(code, if (code in 200..299) c.inputStream else c.errorStream)
            if (code !in 200..299) throw IllegalStateException(errorOf(code, body))
            val root = JSONObject(body)
            val array = root.optJSONArray("data") ?: root.optJSONArray("models") ?: JSONArray()
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i)
                    val id = item?.optString("id").orEmpty()
                    if (id.isNotBlank()) add(id)
                }
            }
        } finally {
            c.disconnect()
        }
    }

    suspend fun test(cfg: MareaApiConfig): MareaTestResult = withContext(Dispatchers.IO) {
        val base = cfg.baseUrl.trim().trimEnd('/')
        val candidates = buildList {
            add(base)
            if (!base.endsWith("/v1")) add(base + "/v1")
            if (base.endsWith("/go")) {
                add(base.removeSuffix("/go"))
                add(base.removeSuffix("/go") + "/v1")
            }
            if (cfg.provider == MareaProvider.OPENCODE) {
                add("https://opencode.ai/zen/v1")
                add("https://opencode.ai/zen/go")
                add("https://opencode.ai/inference/go")
                add("https://opencode.ai/inference/v1")
            }
        }.map { it.trim().trimEnd('/') }.filter { it.isNotBlank() }.distinct()

        var lastError = "连不上"
        for (candidate in candidates) {
            val probe = cfg.copy(baseUrl = candidate)
            val started = System.currentTimeMillis()
            try {
                val body = JSONObject()
                    .put("model", cfg.model)
                    .put("max_tokens", 1)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "hi")))
                val c = connect(probe, probe.endpoint("/chat/completions"), "POST")
                try {
                    c.doOutput = true
                    c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val code = c.responseCode
                    val text = readBody(code, if (code in 200..299) c.inputStream else c.errorStream)
                    if (code in 200..299) {
                        val ms = System.currentTimeMillis() - started
                        return@withContext if (candidate == base) {
                            MareaTestResult("可用 · " + ms + "ms", null)
                        } else {
                            MareaTestResult("可用 · " + ms + "ms，已换成 " + candidate, candidate)
                        }
                    }
                    lastError = errorOf(code, text)
                } finally {
                    c.disconnect()
                }
            } catch (error: Exception) {
                lastError = error.message ?: "连不上"
            }
        }
        MareaTestResult("都不通：" + lastError, null)
    }

    suspend fun stream(
        cfg: MareaApiConfig,
        systemPrompt: String,
        history: List<MareaApiMessage>,
        context: Context,
        shouldStop: () -> Boolean = { false },
        onDelta: (content: String, reasoning: String) -> Unit
    ): MareaChatResult = withContext(Dispatchers.IO) {
        val hasImage = history.any { it.fromUser && it.imageUris.any { u -> u.isNotBlank() } }
        fun bodyFor(allowImages: Boolean): JSONObject {
            val messages = JSONArray()
            if (systemPrompt.isNotBlank()) {
                val sysText = if (hasImage) systemPrompt + IMAGE_SEEN_NOTE else systemPrompt
                messages.put(JSONObject().put("role", "system").put("content", sysText))
            }
            history.forEach { message -> appendHistoryMessage(messages, context, cfg, message, allowImages) }
            val b = JSONObject()
                .put("model", cfg.model)
                .put("messages", messages)
                .put("stream", true)
                .put("temperature", cfg.temperature.toDouble())
            if (cfg.maxTokens > 0) b.put("max_tokens", cfg.maxTokens)
            return b
        }
        var allowImages = true
        var attempt = 0
        while (true) {
            if (shouldStop()) throw java.util.concurrent.CancellationException("用户已停止")
            attempt++
            val started = System.currentTimeMillis()
            val c = connect(cfg, cfg.endpoint("/chat/completions"), "POST")
            try {
                c.doOutput = true
                c.outputStream.use { it.write(bodyFor(allowImages).toString().toByteArray(Charsets.UTF_8)) }
                if (shouldStop()) throw java.util.concurrent.CancellationException("用户已停止")
                val code = c.responseCode
                if (code !in 200..299) {
                    val errText = readBody(code, c.errorStream)
                    if (allowImages && hasImage && attempt == 1) {
                        allowImages = false
                        continue
                    }
                    throw IllegalStateException(errorOf(code, errText))
                }
                val contentType = c.contentType.orEmpty()
                if (!contentType.contains("event-stream")) {
                    val text = readBody(code, c.inputStream)
                    val root = JSONObject(text)
                    val payload = root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                    val content = payload?.optString("content")?.trim().orEmpty()
                    val reasoning = payload?.optString("reasoning_content")
                        ?.ifBlank { payload.optString("reasoning") }
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                    if (content.isBlank()) throw IllegalStateException("模型返回内容为空")
                    onDelta(content, reasoning.orEmpty())
                    return@withContext MareaChatResult(content, reasoning, usageLine(root.optJSONObject("usage"), System.currentTimeMillis() - started))
                }
                val content = StringBuilder()
                val reasoning = StringBuilder()
                var usageNote: String? = null
                c.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    while (true) {
                        if (shouldStop()) throw java.util.concurrent.CancellationException("用户已停止")
                        val line = reader.readLine() ?: break
                        val trimmed = line.trim()
                        if (!trimmed.startsWith("data:")) continue
                        val data = trimmed.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        val chunk = runCatching { JSONObject(data) }.getOrNull() ?: continue
                        chunk.optJSONObject("usage")?.let { usageNote = usageLine(it, System.currentTimeMillis() - started) }
                        val choice = chunk.optJSONArray("choices")?.optJSONObject(0)
                        val delta = choice?.optJSONObject("delta") ?: choice?.optJSONObject("message")
                        val dc = delta?.optString("content").orEmpty()
                        val dr = delta?.optString("reasoning_content").orEmpty()
                            .ifBlank { delta?.optString("reasoning").orEmpty() }
                        if (dc.isNotEmpty()) content.append(dc)
                        if (dr.isNotEmpty()) reasoning.append(dr)
                        if (dc.isNotEmpty() || dr.isNotEmpty()) onDelta(content.toString(), reasoning.toString())
                    }
                }
                val finalContent = content.toString().trim()
                if (finalContent.isBlank()) throw IllegalStateException("模型返回内容为空")
                val finalReasoning = reasoning.toString().trim().takeIf { it.isNotBlank() }
                return@withContext MareaChatResult(finalContent, finalReasoning, usageNote ?: ((System.currentTimeMillis() - started).toString() + "ms"))
            } catch (err: Exception) {
                if (err is java.util.concurrent.CancellationException) throw err
                if (allowImages && hasImage && attempt == 1) {
                    allowImages = false
                    continue
                }
                throw err
            } finally {
                c.disconnect()
            }
        }
        throw IllegalStateException("请求失败")
    }
    private fun imageDataUrl(context: Context, uriString: String): String {
        val uri = Uri.parse(uriString)
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IllegalStateException("无法读取图片，请重新选择")
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalStateException("图片格式无法识别，请换一张图片")
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 1600) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalStateException("图片读取失败，请重新选择")
        try {
            val output = ByteArrayOutputStream()
            if (!bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, output)) throw IllegalStateException("图片压缩失败")
            val bytes = output.toByteArray()
            if (bytes.size > 5 * 1024 * 1024) throw IllegalStateException("图片压缩后仍超过 5 MB，请选择较小的图片")
            return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } finally { bitmap.recycle() }
    }

    private fun appendHistoryMessage(messages: JSONArray, context: Context, cfg: MareaApiConfig, message: MareaApiMessage, allowImages: Boolean = true) {
        val role = if (message.fromUser) "user" else "assistant"
        val uris = if (message.fromUser) message.imageUris.filter { it.isNotBlank() } else emptyList()
        if (uris.isEmpty()) {
            messages.put(JSONObject().put("role", role).put("content", message.text))
            return
        }
        if (!allowImages) {
            val note = "[图片（这一次接口没能带上图片，若看不到图请直接告诉我）]"
            messages.put(JSONObject().put("role", role).put("content", (message.text.ifBlank { "请看这张图片" }) + "\n" + note))
            return
        }
        val parts = JSONArray()
        val promptText = if (message.text.isBlank() || message.text == "[图片]") {
            "（这条消息附了 " + uris.size + " 张图片，图已经传给你了）请直接看图回应。"
        } else {
            message.text + "\n（这条消息附了 " + uris.size + " 张图片，图已经传给你了）"
        }
        parts.put(JSONObject().put("type", "text").put("text", promptText))
        var attached = 0
        uris.forEach { uri ->
            val dataUrl = runCatching { imageDataUrl(context, uri) }.getOrNull()
            if (dataUrl != null) {
                attached++
                parts.put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", dataUrl).put("detail", "auto")))
            }
        }
        if (attached == 0) {
            messages.put(JSONObject().put("role", role).put("content", promptText + "\n[图片读取失败]"))
            return
        }
        messages.put(JSONObject().put("role", role).put("content", parts))
    }
    private fun usageLine(usage: JSONObject?, ms: Long): String {
        val prompt = usage?.optInt("prompt_tokens", 0) ?: 0
        val done = usage?.optInt("completion_tokens", 0) ?: 0
        val cached = usage?.optInt("prompt_cache_hit_tokens", -1)?.takeIf { it >= 0 }
            ?: usage?.optJSONObject("prompt_tokens_details")?.optInt("cached_tokens", 0)
            ?: 0
        return if (prompt > 0) {
            "入 " + prompt + " · 出 " + done + " · 命中 " + (cached * 100 / prompt) + "%"
        } else {
            ms.toString() + "ms"
        }
    }

    suspend fun chat(
        cfg: MareaApiConfig,
        systemPrompt: String,
        history: List<MareaApiMessage>,
        context: Context
    ): MareaChatResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val messages = JSONArray()
        if (systemPrompt.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        history.forEach { message -> appendHistoryMessage(messages, context, cfg, message) }
        val body = JSONObject()
            .put("model", cfg.model)
            .put("messages", messages)
            .put("stream", false)
            .put("temperature", cfg.temperature.toDouble())
        if (cfg.maxTokens > 0) body.put("max_tokens", cfg.maxTokens)
        val c = connect(cfg, cfg.endpoint("/chat/completions"), "POST")
        try {
            c.doOutput = true
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val text = readBody(code, if (code in 200..299) c.inputStream else c.errorStream)
            if (code !in 200..299) throw IllegalStateException(errorOf(code, text))
            val root = JSONObject(text)
            val payload = root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
            val content = payload?.optString("content")?.trim().orEmpty()
            val reasoning = payload?.optString("reasoning_content")
                ?.ifBlank { payload.optString("reasoning") }
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            if (content.isBlank()) throw IllegalStateException("模型返回内容为空")
            val usage = root.optJSONObject("usage")
            val prompt = usage?.optInt("prompt_tokens", 0) ?: 0
            val done = usage?.optInt("completion_tokens", 0) ?: 0
            val cached = usage?.optInt("prompt_cache_hit_tokens", -1)?.takeIf { it >= 0 }
                ?: usage?.optJSONObject("prompt_tokens_details")?.optInt("cached_tokens", 0)
                ?: 0
            val ms = System.currentTimeMillis() - started
            val note = if (prompt > 0) {
                "入 " + prompt + " · 出 " + done + " · 命中 " + (cached * 100 / prompt) + "%"
            } else {
                ms.toString() + "ms"
            }
            MareaChatResult(content, reasoning, note)
        } finally {
            c.disconnect()
        }
    }
}
