package com.marea.android

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color

/**
 * Small, intentionally safe CSS-like theme language for native Compose views.
 * Supported selectors: .message-user and .message-assistant
 * Supported declarations: background, color, border-radius, padding.
 */
data class MareaBubbleStyle(
    val background: Color,
    val foreground: Color,
    val radius: Float,
    val horizontalPadding: Float,
    val verticalPadding: Float
)

data class MareaStyles(
    val userBubble: MareaBubbleStyle = MareaBubbleStyle(
        background = Color(0xFFE5E9E7),
        foreground = Color(0xFF343431),
        radius = 20f,
        horizontalPadding = 16f,
        verticalPadding = 13f
    ),
    val assistantBubble: MareaBubbleStyle = MareaBubbleStyle(
        background = Color.White,
        foreground = Color(0xFF343431),
        radius = 20f,
        horizontalPadding = 16f,
        verticalPadding = 13f
    )
)

object MareaStyleParser {
    val defaultSource = """
.message-assistant {
    background: #FFFFFF;
    color: #343431;
    border-radius: 22px;
    padding: 13px 16px;
}

.message-user {
    background: #E5E9E7;
    color: #343431;
    border-radius: 22px;
    padding: 13px 16px;
}
""".trimIndent()

    fun parse(source: String): MareaStyles {
        var result = MareaStyles()
        val blockPattern = Regex("([.#a-zA-Z0-9_-]+)\\s*\\{([^}]*)}", RegexOption.DOT_MATCHES_ALL)

        blockPattern.findAll(source).forEach { match ->
            val selector = match.groupValues[1].trim()
            val declarations = match.groupValues[2]
                .split(";")
                .mapNotNull { declaration ->
                    val separator = declaration.indexOf(':')
                    if (separator <= 0) null
                    else declaration.substring(0, separator).trim().lowercase() to
                        declaration.substring(separator + 1).trim()
                }.toMap()

            val base = when (selector) {
                ".message-user" -> result.userBubble
                ".message-assistant" -> result.assistantBubble
                else -> return@forEach
            }

            val updated = base.copy(
                background = declarations["background"]?.let(::parseColor) ?: base.background,
                foreground = declarations["color"]?.let(::parseColor) ?: base.foreground,
                radius = declarations["border-radius"]?.let { parsePixels(it, base.radius) } ?: base.radius,
                horizontalPadding = declarations["padding"]?.let {
                    parsePadding(it, base.horizontalPadding, base.verticalPadding).first
                } ?: base.horizontalPadding,
                verticalPadding = declarations["padding"]?.let {
                    parsePadding(it, base.horizontalPadding, base.verticalPadding).second
                } ?: base.verticalPadding
            )

            result = when (selector) {
                ".message-user" -> result.copy(userBubble = updated)
                ".message-assistant" -> result.copy(assistantBubble = updated)
                else -> result
            }
        }
        return result
    }

    private fun parseColor(value: String): Color? = try {
        Color(AndroidColor.parseColor(value.trim()))
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun parsePixels(value: String, fallback: Float): Float =
        Regex("-?\\d+(?:\\.\\d+)?")
            .find(value)?.value?.toFloatOrNull()?.coerceIn(0f, 64f) ?: fallback

    private fun parsePadding(value: String, horizontalFallback: Float, verticalFallback: Float): Pair<Float, Float> {
        val numbers = Regex("\\d+(?:\\.\\d+)?")
            .findAll(value)
            .mapNotNull { it.value.toFloatOrNull() }
            .toList()
        return when (numbers.size) {
            0 -> horizontalFallback to verticalFallback
            1 -> numbers[0].coerceIn(0f, 48f) to numbers[0].coerceIn(0f, 48f)
            else -> numbers[1].coerceIn(0f, 48f) to numbers[0].coerceIn(0f, 48f)
        }
    }
}
