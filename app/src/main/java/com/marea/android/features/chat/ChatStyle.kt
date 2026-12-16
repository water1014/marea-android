package com.marea.android.features.chat

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class ChatBubbleStyle(
    val background: Color,
    val text: Color,
    val radius: Float,
    val paddingH: Float,
    val paddingV: Float,
    val fontSize: Float,
    val lineHeight: Float,
    val maxWidth: Float,
    val shadow: Float
)

data class ChatMetaStyle(
    val nameSize: Float,
    val nameColor: Color,
    val timeSize: Float,
    val timeColor: Color,
    val lineColor: Color,
    val avatarSize: Float,
    val avatarRadius: Float,
    val showAvatar: Boolean
)

data class MareaChatStyle(
    val user: ChatBubbleStyle,
    val assistant: ChatBubbleStyle,
    val meta: ChatMetaStyle
)

object MareaChatStyleParser {
    val defaultSource: String = listOf(
        ".bubble-user {",
        "    background: #F0F0F0;",
        "    color: #1C1C1C;",
        "    radius: 22px;",
        "    padding: 10px 15px;",
        "    font-size: 15px;",
        "    line-height: 23px;",
        "    max-width: 68%;",
        "    shadow: 0;",
        "}",
        "",
        ".bubble-assistant {",
        "    background: #FFFFFF;",
        "    color: #1C1C1C;",
        "    radius: 22px;",
        "    padding: 10px 15px;",
        "    font-size: 15px;",
        "    line-height: 23px;",
        "    max-width: 68%;",
        "    shadow: 1;",
        "}",
        "",
        ".meta {",
        "    name-size: 13px;",
        "    name-color: #55534F;",
        "    time-size: 9px;",
        "    time-color: #9A9A9A;",
        "    line-color: #CFCDC6;",
        "    avatar-size: 34px;",
        "    avatar-radius: 10px;",
        "    show-avatar: 1;",
        "}"
    ).joinToString("\n")

    private fun blocks(source: String): Map<String, Map<String, String>> {
        val result = LinkedHashMap<String, Map<String, String>>()
        Regex("([.#a-zA-Z0-9_-]+)\\s*[{]([^}]*)[}]", RegexOption.DOT_MATCHES_ALL)
            .findAll(source)
            .forEach { match ->
                val selector = match.groupValues[1].trim()
                val declarations = LinkedHashMap<String, String>()
                match.groupValues[2].split(";").forEach { line ->
                    val index = line.indexOf(':')
                    if (index > 0) {
                        declarations[line.substring(0, index).trim().lowercase()] =
                            line.substring(index + 1).trim()
                    }
                }
                result[selector] = declarations
            }
        return result
    }

    private fun color(value: String?, fallback: Color): Color {
        if (value.isNullOrBlank()) return fallback
        return runCatching { Color(AndroidColor.parseColor(value.trim())) }.getOrDefault(fallback)
    }

    private fun number(value: String?, fallback: Float): Float {
        if (value.isNullOrBlank()) return fallback
        return Regex("-?\\d+(?:\\.\\d+)?").find(value)?.value?.toFloatOrNull() ?: fallback
    }

    private fun bubble(decl: Map<String, String>?, base: ChatBubbleStyle): ChatBubbleStyle {
        if (decl == null) return base
        val padding = decl["padding"]?.let { raw ->
            val numbers = Regex("\\d+(?:\\.\\d+)?").findAll(raw).map { it.value.toFloat() }.toList()
            when (numbers.size) {
                0 -> null
                1 -> numbers[0] to numbers[0]
                else -> numbers[1] to numbers[0]
            }
        }
        return base.copy(
            background = color(decl["background"], base.background),
            text = color(decl["color"], base.text),
            radius = number(decl["radius"] ?: decl["border-radius"], base.radius),
            paddingH = padding?.first ?: base.paddingH,
            paddingV = padding?.second ?: base.paddingV,
            fontSize = number(decl["font-size"], base.fontSize),
            lineHeight = number(decl["line-height"], base.lineHeight),
            maxWidth = number(decl["max-width"], base.maxWidth * 100f) / 100f,
            shadow = number(decl["shadow"], base.shadow)
        )
    }

    fun parse(source: String): MareaChatStyle {
        val blocks = runCatching { blocks(source) }.getOrDefault(emptyMap())
        val baseUser = ChatBubbleStyle(
            background = Color(0xFFF0F0F0),
            text = Color(0xFF1C1C1C),
            radius = 22f,
            paddingH = 15f,
            paddingV = 10f,
            fontSize = 15f,
            lineHeight = 23f,
            maxWidth = 0.68f,
            shadow = 0f
        )
        val baseAssistant = baseUser.copy(background = Color.White, shadow = 1f)
        val metaDecl = blocks[".meta"] ?: emptyMap()
        val baseMeta = ChatMetaStyle(
            nameSize = 13f,
            nameColor = Color(0xFF55534F),
            timeSize = 9f,
            timeColor = Color(0xFF9A9A9A),
            lineColor = Color(0xFFCFCDC6),
            avatarSize = 34f,
            avatarRadius = 10f,
            showAvatar = true
        )
        return MareaChatStyle(
            user = bubble(blocks[".bubble-user"], baseUser),
            assistant = bubble(blocks[".bubble-assistant"], baseAssistant),
            meta = baseMeta.copy(
                nameSize = number(metaDecl["name-size"], baseMeta.nameSize),
                nameColor = color(metaDecl["name-color"], baseMeta.nameColor),
                timeSize = number(metaDecl["time-size"], baseMeta.timeSize),
                timeColor = color(metaDecl["time-color"], baseMeta.timeColor),
                lineColor = color(metaDecl["line-color"], baseMeta.lineColor),
                avatarSize = number(metaDecl["avatar-size"], baseMeta.avatarSize),
                avatarRadius = number(metaDecl["avatar-radius"], baseMeta.avatarRadius),
                showAvatar = number(metaDecl["show-avatar"], 1f) > 0f
            )
        )
    }
}

object MareaChatStyleStore {
    private const val PREFS = "marea_gpt_chat"
    private const val KEY = "chat_style_source"

    var source by mutableStateOf(MareaChatStyleParser.defaultSource)
        private set
    var style by mutableStateOf(MareaChatStyleParser.parse(MareaChatStyleParser.defaultSource))
        private set

    fun load(context: Context) {
        val text = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null)
            ?.takeIf { it.isNotBlank() }
            ?: MareaChatStyleParser.defaultSource
        source = text
        style = MareaChatStyleParser.parse(text)
    }

    fun save(context: Context, text: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, text).apply()
        source = text
        style = MareaChatStyleParser.parse(text)
    }
}

/** 聊天的显示方式（有/无气泡、整段/分句），全局限时状态 + 本地保存，改完立刻生效。 */
object MareaChatOptions {
    private const val PREFS = "marea_gpt_chat"
    var bubbleMode by mutableStateOf(0)   // 0 有气泡，1 无气泡
        private set
    var replyMode by mutableStateOf(0)    // 0 整段一气泡，1 分句多气泡
        private set
    var bubbleMaterial by mutableStateOf(0) // 0 实色，1 液态玻璃，2 磨砂，3 线框
        private set
    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        bubbleMode = prefs.getInt("chat_bubble_mode", 0)
        replyMode = prefs.getInt("chat_reply_mode", 0)
        bubbleMaterial = prefs.getInt("chat_bubble_material", 0)
    }
    fun setBubbleMode(context: Context, value: Int) {
        bubbleMode = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("chat_bubble_mode", value).apply()
    }
    fun setBubbleMaterial(context: Context, value: Int) {
        bubbleMaterial = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("chat_bubble_material", value).apply()
    }
    fun setReplyMode(context: Context, value: Int) {
        replyMode = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("chat_reply_mode", value).apply()
    }
}
