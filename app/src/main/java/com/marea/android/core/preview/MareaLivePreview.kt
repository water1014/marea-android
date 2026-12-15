package com.marea.android.core.preview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class MareaDesignTokens(
    val enabled: Boolean = true,
    val background: Color = Color(0xFFFFFFFF),
    val ink: Color = Color(0xFF1A1A1A),
    val muted: Color = Color(0xFF8C8C8C),
    val line: Color = Color(0xFFE8E8E8),
    val horizontalPadding: Int = 24,
    val profileAvatarSize: Int = 86,
    val profileNameSize: Int = 22,
    val profileSectionGap: Int = 26,
    val groupGap: Int = 19,
    val rowHeight: Int = 52,
    val profilePageAvatarSize: Int = 112,
    val profilePageTopGap: Int = 34
)

object MareaLivePreview {
    var tokens by mutableStateOf(MareaDesignTokens())
        private set

    private const val CONFIG_URL =
        "https://raw.githubusercontent.com/water1014/marea-android/main/live-preview.json"

    suspend fun refresh(): Boolean = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(CONFIG_URL + "?v=" + System.currentTimeMillis()).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Pragma", "no-cache")
            }
            if (connection.responseCode !in 200..299) return@withContext false
            val json = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val obj = JSONObject(json)
            if (!obj.optBoolean("enabled", true)) return@withContext false
            val next = MareaDesignTokens(
                enabled = true,
                background = color(obj.optString("background"), Color(0xFFFFFFFF)),
                ink = color(obj.optString("ink"), Color(0xFF1A1A1A)),
                muted = color(obj.optString("muted"), Color(0xFF8C8C8C)),
                line = color(obj.optString("line"), Color(0xFFE8E8E8)),
                horizontalPadding = obj.optInt("horizontalPadding", 24).coerceIn(12, 36),
                profileAvatarSize = obj.optInt("profileAvatarSize", 86).coerceIn(56, 140),
                profileNameSize = obj.optInt("profileNameSize", 22).coerceIn(16, 32),
                profileSectionGap = obj.optInt("profileSectionGap", 26).coerceIn(8, 48),
                groupGap = obj.optInt("groupGap", 19).coerceIn(8, 36),
                rowHeight = obj.optInt("rowHeight", 52).coerceIn(42, 76),
                profilePageAvatarSize = obj.optInt("profilePageAvatarSize", 112).coerceIn(72, 160),
                profilePageTopGap = obj.optInt("profilePageTopGap", 34).coerceIn(12, 64)
            )
            withContext(Dispatchers.Main) { tokens = next }
            true
        } catch (_: Exception) {
            false
        } finally {
            connection?.disconnect()
        }
    }

    private fun color(value: String, fallback: Color): Color {
        return runCatching {
            val hex = value.removePrefix("#")
            Color(android.graphics.Color.parseColor("#" + hex))
        }.getOrDefault(fallback)
    }
}
