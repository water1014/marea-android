package com.marea.android.features.chat
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
private val EmojiTabs: List<Pair<String, List<String>>> = listOf(
    "表情" to listOf(
        "😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","😉","😊","😇","🥰","😍","🤩",
        "😘","😗","😚","😙","😋","😛","😜","🤪","😝","🤑","🤗","🤭","🤫","🤔","😐","😑",
        "😶","😏","😒","🙄","😬","🤥","😌","😔","😪","🤤","😴","😷","🤒","🤕","🤢","🤮",
        "🤧","🥵","🥶","🥴","😵","🤯","🤠","🥳","😎","🤓","🧐","😕","😟","🙁","😮","😯",
        "😲","😳","🥺","😦","😧","😨","😰","😥","😢","😭","😱","😖","😣","😞","😓","😩",
        "😫","🥱","😤","😡","😠","🤬","😈","👿","💀","💩","🤡","👻","👽","🤖","😺","😸"
    ),
    "手势" to listOf(
        "👋","🤚","🖐️","✋","🖖","👌","🤏","✌️","🤞","🤟","🤘","🤙","👈","👉","👆","👇",
        "☝️","👍","👎","✊","👊","🤛","🤜","👏","🙌","👐","🤲","🤝","🙏","💪","🦾","☺️",
        "😊","🙂","😉","😍","🥰","😘","😜","🤪"
    ),
    "心" to listOf(
        "❤️","🧡","💛","💚","💙","💜","🖤","🤍","🤎","💔","❣️","💕","💞","💓","💗","💖",
        "💘","💝","💟","♥️","💋","💌","💤","💢","💥","💫","💦","💨","✨","⭐","🌟","🌈",
        "☀️","🌙","⛅","☁️","🌧️","⛈️","🌩️","❄️"
    ),
    "动物" to listOf(
        "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯","🦁","🐮","🐷","🐸","🐵","🙈",
        "🙉","🙊","🐔","🐧","🐦","🐤","🐣","🦆","🦉","🦄","🐝","🐛","🦋","🐌","🐞","🐢",
        "🐍","🐙","🦑","🦀","🐠","🐟","🐬","🐳","🐋","🦈","🐊","🐅","🐆","🦓","🦍","🐘",
        "🌸","🌹","🌺","🌻","🌼","🌷","🍀","🌿","🌱","🌳","🌲","🎄","🍁","🍂","🌾","🌵"
    )
)
@Composable
fun MareaEmojiPanel(onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE) }
    var recent by remember { mutableStateOf(loadRecentEmojis(prefs)) }
    var tab by remember { mutableStateOf(0) }
    fun pick(emoji: String) {
        val next = (listOf(emoji) + recent.filter { it != emoji }).take(16)
        recent = next
        prefs.edit().putString("recent_emojis", JSONArray(next).toString()).apply()
        onPick(emoji)
    }
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFF4F4F4))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            Modifier.align(Alignment.CenterHorizontally).width(38.dp).height(4.dp)
                .clip(RoundedCornerShape(2.dp)).background(Color(0xFFD2D2D2))
        )
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            EmojiTabs.forEachIndexed { index, (label, _) ->
                Box(
                    Modifier.padding(end = 6.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (tab == index) Color.White else Color.Transparent)
                        .clickable { tab = index }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(label, color = if (tab == index) Color(0xFF1A1A1A) else Color(0xFF8C8C8C), fontSize = 13.sp)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE3E3E3)))
        Column(Modifier.fillMaxWidth().height(216.dp).verticalScroll(rememberScrollState())) {
            if (tab == 0 && recent.isNotEmpty()) {
                Text("最近使用", color = Color(0xFF8A8A8A), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp))
                recent.chunked(8).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { emoji ->
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).clickable { pick(emoji) },
                                contentAlignment = Alignment.Center
                            ) { Text(emoji, fontSize = 22.sp) }
                        }
                        repeat(8 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Text(
                if (tab == 0) "所有表情" else EmojiTabs[tab].first,
                color = Color(0xFF8A8A8A), fontSize = 12.sp,
                modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp)
            )
            EmojiTabs[tab].second.chunked(8).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { emoji ->
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).clickable { pick(emoji) },
                            contentAlignment = Alignment.Center
                        ) { Text(emoji, fontSize = 22.sp) }
                    }
                    repeat(8 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
private fun loadRecentEmojis(prefs: SharedPreferences): List<String> = runCatching {
    val arr = JSONArray(prefs.getString("recent_emojis", "[]") ?: "[]")
    buildList { for (i in 0 until arr.length()) add(arr.optString(i)) }.filter { it.isNotBlank() }
}.getOrDefault(emptyList())