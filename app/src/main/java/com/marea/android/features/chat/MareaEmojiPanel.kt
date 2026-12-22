package com.marea.android.features.chat
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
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
/** 表情面板：和输入栏同一套玻璃质感；最后一页「更多」放本地上传的表情包图片。 */
@Composable
fun MareaEmojiPanel(onPick: (String) -> Unit, onPickSticker: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE) }
    var recent by remember { mutableStateOf(loadRecentEmojis(prefs)) }
    var stickers by remember { mutableStateOf(loadCustomStickers(prefs)) }
    var tab by remember { mutableStateOf(0) }
    val isStickerTab = tab == EmojiTabs.size
    val stickerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val dir = File(context.filesDir, "stickers").apply { mkdirs() }
            val added = mutableListOf<String>()
            uris.forEachIndexed { index, uri ->
                runCatching {
                    val target = File(dir, System.currentTimeMillis().toString() + "_" + index + ".img")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (target.length() > 0) added.add(target.absolutePath)
                }
            }
            if (added.isNotEmpty()) {
                val next = stickers + added
                stickers = next
                prefs.edit().putString("custom_stickers", JSONArray(next).toString()).apply()
            }
        }
    }
    fun pick(emoji: String) {
        val next = (listOf(emoji) + recent.filter { it != emoji }).take(16)
        recent = next
        prefs.edit().putString("recent_emojis", JSONArray(next).toString()).apply()
        onPick(emoji)
    }
    fun removeSticker(path: String) {
        val next = stickers.filterNot { it == path }
        stickers = next
        prefs.edit().putString("custom_stickers", JSONArray(next).toString()).apply()
        runCatching { File(path).delete() }
    }
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Color(0xA6FFFFFF))
            .border(1.dp, Color(0xD9FFFFFF), RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            Modifier.align(Alignment.CenterHorizontally).width(38.dp).height(4.dp)
                .clip(RoundedCornerShape(2.dp)).background(Color(0x4D000000))
        )
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            (EmojiTabs.map { it.first } + listOf("更多")).forEachIndexed { index, label ->
                Box(
                    Modifier.padding(end = 6.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (tab == index) Color.White else Color.Transparent)
                        .clickable { tab = index }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(label, color = if (tab == index) Color(0xFF1A1A1A) else Color(0xFF7A7A7A), fontSize = 13.sp)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1F000000)))
        Column(Modifier.fillMaxWidth().height(216.dp).verticalScroll(rememberScrollState())) {
            if (isStickerTab) {
                Text(
                    if (stickers.isEmpty()) "还没有自定义表情包。点下面「＋ 添加」，从相册选图（可多选），长按可删除。"
                    else "自定义表情包 · 点一下发送，长按删除",
                    color = Color(0xFF7A7A7A), fontSize = 12.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 6.dp)
                )
                val cells: List<String?> = stickers.map { it as String? } + listOf(null)
                cells.chunked(5).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { item ->
                            if (item == null) {
                                Column(
                                    Modifier.weight(1f).aspectRatio(1f).padding(4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, Color(0x33000000), RoundedCornerShape(12.dp))
                                        .clickable { stickerPicker.launch("image/*") },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                                ) {
                                    Text("＋", color = Color(0xFF5A5A5A), fontSize = 20.sp)
                                    Text("添加", color = Color(0xFF7A7A7A), fontSize = 10.sp)
                                }
                            } else {
                                StickerCell(item, onTap = { onPickSticker(item) }, onLongPress = { removeSticker(item) })
                            }
                        }
                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                if (tab == 0 && recent.isNotEmpty()) {
                    Text("最近使用", color = Color(0xFF7A7A7A), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp))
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
                    color = Color(0xFF7A7A7A), fontSize = 12.sp,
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
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
@Composable
private fun RowScope.StickerCell(path: String, onTap: () -> Unit, onLongPress: () -> Unit) {
    val bitmap by produceState<Bitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
    }
    Box(
        Modifier.weight(1f).aspectRatio(1f).padding(4.dp).clip(RoundedCornerShape(12.dp))
            .background(Color(0x66FFFFFF))
            .pointerInput(path) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() })
            },
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else {
            Text("🖼", fontSize = 18.sp)
        }
    }
}
private fun loadRecentEmojis(prefs: SharedPreferences): List<String> = runCatching {
    val arr = JSONArray(prefs.getString("recent_emojis", "[]") ?: "[]")
    buildList { for (i in 0 until arr.length()) add(arr.optString(i)) }.filter { it.isNotBlank() }
}.getOrDefault(emptyList())
private fun loadCustomStickers(prefs: SharedPreferences): List<String> = runCatching {
    val arr = JSONArray(prefs.getString("custom_stickers", "[]") ?: "[]")
    buildList { for (i in 0 until arr.length()) add(arr.optString(i)) }.filter { it.isNotBlank() && File(it).exists() }
}.getOrDefault(emptyList())