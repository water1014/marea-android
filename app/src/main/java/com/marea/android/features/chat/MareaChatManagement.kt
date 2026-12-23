package com.marea.android.features.chat
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.glass.mareaGlass
import org.json.JSONArray

private val MgInk = Color(0xFF1A1A1A)
private val MgMuted = Color(0xFF8C8C8C)
private val MgGroup = Color(0xFF9A9A9A)
private val MgChevron = Color(0xFFBDBDBD)

@Composable
fun ChatManagementScreen(onBack: () -> Unit = {}, onOpenChatStyle: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("marea_gpt_chat", android.content.Context.MODE_PRIVATE) }

    var wallpaper by remember { mutableStateOf(prefs.getString("chat_wallpaper_uri", null)) }
    var translate by remember { mutableStateOf(prefs.getBoolean("chat_translate", false)) }
    var dnd by remember { mutableStateOf(prefs.getBoolean("chat_dnd", false)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("chat_sound", true)) }
    var proactive by remember { mutableStateOf(prefs.getBoolean("proactive_on", false)) }
    var proMorning by remember { mutableStateOf(MareaProactive.morning(context)) }
    var proEvening by remember { mutableStateOf(MareaProactive.evening(context)) }
    var showProactiveTime by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf(prefs.getBoolean("chat_pin", false)) }
    var showReasoning by remember { mutableStateOf(prefs.getBoolean("chat_show_reasoning", true)) }
    var webSearch by remember { mutableStateOf(prefs.getBoolean("chat_web_search", true)) }

    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf("") }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        if (uri != null) {
            val raw = prefs.getString("messages", "[]") ?: "[]"
            val transcript = runCatching {
                val array = JSONArray(raw)
                buildString {
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        append(if (item.optBoolean("fromUser")) "我" else "对话对象")
                        append("\n")
                        append(item.optString("text"))
                        append("\n\n")
                    }
                }
            }.getOrDefault("")
            val result = runCatching {
                (context.contentResolver.openOutputStream(uri) ?: error("无法创建文件"))
                    .use { it.write(transcript.toByteArray(Charsets.UTF_8)) }
            }
            exportStatus = if (result.isSuccess) "聊天记录已导出" else "导出失败，请重试"
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            runCatching { context.contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            wallpaper = it.toString()
            prefs.edit().putString("chat_wallpaper_uri", it.toString()).apply()
        }
    }
    val messageCount = remember {
        runCatching { JSONArray(prefs.getString("messages", "[]") ?: "[]").length() }.getOrDefault(0)
    }

    fun putBool(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = MgInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("聊天设置", color = MgInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            MgGroupLabel("外观与美化")
            MgCard {
                MgChoiceRow(
                    title = "气泡模式",
                    detail = "无气泡就是纯文字排版",
                    options = listOf("有气泡", "无气泡"),
                    selected = MareaChatOptions.bubbleMode
                ) { MareaChatOptions.setBubbleMode(context, it) }
                MgDivider()
                MgChoiceRow(
                    title = "气泡材质",
                    detail = "实色 / 液态玻璃 / 磨砂 / 线框，双方气泡都生效",
                    options = listOf("实色", "液态玻璃", "磨砂", "线框"),
                    selected = MareaChatOptions.bubbleMaterial
                ) { MareaChatOptions.setBubbleMaterial(context, it) }
                MgDivider()
                MgRow(
                    title = "聊天壁纸",
                    detail = if (wallpaper.isNullOrBlank()) "使用纯白背景" else "已设置自选壁纸",
                    showArrow = false
                ) {
                    TextButton(onClick = { picker.launch(arrayOf("image/*")) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("更换", color = MgInk, fontSize = 13.sp)
                    }
                }
                if (!wallpaper.isNullOrBlank()) {
                    MgDivider()
                    MgRow(title = "恢复默认背景", detail = null, showArrow = false) {
                        TextButton(
                            onClick = {
                                wallpaper = null
                                prefs.edit().remove("chat_wallpaper_uri").apply()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) { Text("恢复", color = MgMuted, fontSize = 13.sp) }
                    }
                }
                MgDivider()
                MgRow(
                    title = "自定义样式",
                    detail = "气泡、头像、字号、虚线的样式（美化）",
                    onClick = { onOpenChatStyle() }
                )
            }

            Spacer(Modifier.height(20.dp))
            MgGroupLabel("消息")
            MgCard {
                MgChoiceRow(
                    title = "回复显示",
                    detail = "分句会把长回复拆成几个气泡，像 QQ/微信",
                    options = listOf("整段一气泡", "分句多气泡"),
                    selected = MareaChatOptions.replyMode
                ) { MareaChatOptions.setReplyMode(context, it) }
                MgDivider()
                MgSwitchRow("自动显示译文", translate) { translate = it; putBool("chat_translate", it) }
                MgDivider()
                MgSwitchRow("消息免打扰", dnd) { dnd = it; putBool("chat_dnd", it) }
                MgDivider()
                MgSwitchRow("消息提示音", sound) { sound = it; putBool("chat_sound", it) }
                MgDivider()
                MgSwitchRow("置顶聊天", pin) { pin = it; putBool("chat_pin", it) }
                MgDivider()
                MgSwitchRow("显示思考过程", showReasoning) { showReasoning = it; putBool("chat_show_reasoning", it) }
                MgDivider()
                MgSwitchRow("让他联网查找（发文件/发链接也在这里）", webSearch) { webSearch = it; putBool("chat_web_search", it) }
            }

            Spacer(Modifier.height(20.dp))
            MgGroupLabel("主动找你")
            MgCard {
                MgSwitchRow("定时主动发消息", proactive) {
                    proactive = it
                    putBool("proactive_on", it)
                    MareaProactive.setEnabled(context, it)
                }
                MgDivider()
                MgRow(
                    title = "主动发消息的时间",
                    detail = "早上 " + proMorning + " · 晚上 " + proEvening,
                    onClick = { showProactiveTime = true }
                )
            }
            Spacer(Modifier.height(20.dp))
            MgGroupLabel("聊天记录")
            MgCard {
                MgRow(
                    title = "查找聊天内容",
                    detail = "按关键词搜本机消息",
                    onClick = { showSearch = true }
                )
                MgDivider()
                MgRow(
                    title = "消息记录",
                    detail = "$messageCount 条消息保存在本机",
                    showArrow = false
                ) {
                    TextButton(
                        onClick = { showClearConfirm = true },
                        enabled = messageCount > 0,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) { Text("清空", color = MgMuted, fontSize = 13.sp) }
                }
                MgDivider()
                MgRow(
                    title = "导出聊天记录",
                    detail = exportStatus.ifBlank { "存成一个 txt 文件" },
                    onClick = { exportPicker.launch("marea-chat.txt") }
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showProactiveTime) {
        AlertDialog(
            onDismissRequest = { showProactiveTime = false },
            title = { Text("主动发消息的时间", color = MgInk, fontFamily = FontFamily.Serif) },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    OutlinedTextField(proMorning, { proMorning = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("早上（如 08:00）") }, shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(proEvening, { proEvening = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("晚上（如 23:00）") }, shape = RoundedCornerShape(12.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val m = MareaProactive.normalizeTime(proMorning, "08:00")
                    val e = MareaProactive.normalizeTime(proEvening, "23:00")
                    proMorning = m
                    proEvening = e
                    MareaProactive.setTimes(context, m, e)
                    showProactiveTime = false
                }) { Text("保存", color = MgInk) }
            },
            dismissButton = { TextButton(onClick = { showProactiveTime = false }) { Text("取消", color = MgMuted) } },
            containerColor = Color.White
        )
    }
    if (showSearch) {
        val all = remember { runCatching {
            val array = JSONArray(prefs.getString("messages", "[]") ?: "[]")
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val text = item.optString("text")
                    if (text.isNotBlank()) add(Triple(text, item.optBoolean("fromUser"), item.optLong("at", 0L)))
                }
            }
        }.getOrDefault(emptyList()) }
        val hits = if (query.isBlank()) emptyList() else all.filter { it.first.contains(query.trim(), ignoreCase = true) }.take(30)
        AlertDialog(
            onDismissRequest = { showSearch = false },
            title = { Text("查找聊天内容", color = MgInk, fontFamily = FontFamily.Serif) },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        query,
                        { query = it },
                        Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("输入关键词") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        when {
                            query.isBlank() -> Text("输入关键词开始搜", color = MgMuted, fontSize = 12.sp)
                            hits.isEmpty() -> Text("没有找到", color = MgMuted, fontSize = 12.sp)
                            else -> hits.forEach { (text, fromUser, _) ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                    Text(if (fromUser) "我" else "对话对象", color = MgMuted, fontSize = 10.sp)
                                    Text(text, color = MgInk, fontSize = 13.sp, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSearch = false }) { Text("关闭", color = MgInk) } },
            containerColor = Color.White
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空聊天记录？", color = MgInk, fontFamily = FontFamily.Serif) },
            text = { Text("此操作会删除本机保存的全部聊天消息，无法恢复。", color = MgMuted) },
            confirmButton = {
                TextButton(onClick = {
                    MareaChatRuntime.clear(context)
                    showClearConfirm = false
                    onBack()
                }) { Text("清空记录", color = MgInk) }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("取消", color = MgMuted) } },
            containerColor = Color.White
        )
    }
}

@Composable
private fun MgGroupLabel(title: String) {
    Text(
        title,
        color = MgGroup,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        fontFamily = FontFamily.Serif,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun MgCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(18.dp)),
        content = content
    )
}

@Composable
private fun MgDivider() {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp)
            .background(Color(0xFFF0F0F0))
    )
}

@Composable
private fun MgRow(
    title: String,
    detail: String?,
    showArrow: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MgInk, fontSize = 15.sp, fontFamily = FontFamily.Serif)
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(detail, color = MgMuted, fontSize = 11.sp)
            }
        }
        trailing()
        if (showArrow) {
            Text("›", color = MgChevron, fontSize = 20.sp)
        }
    }
}

@Composable
private fun MgSwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .clickable { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f), color = MgInk, fontSize = 15.sp, fontFamily = FontFamily.Serif)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MgInk,
                checkedBorderColor = MgInk,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFE6E6E6),
                uncheckedBorderColor = Color(0xFFE6E6E6)
            )
        )
    }
}
@Composable
private fun MgChoiceRow(
    title: String,
    detail: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(title, color = MgInk, fontSize = 15.sp, fontFamily = FontFamily.Serif)
        Spacer(Modifier.height(3.dp))
        Text(detail, color = MgMuted, fontSize = 11.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { index, name ->
                val active = selected == index
                Box(
                    Modifier.weight(1f).height(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (active) MgInk else Color(0xFFF2F2F2))
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(name, color = if (active) Color.White else MgInk, fontSize = 12.sp)
                }
            }
        }
    }
}
