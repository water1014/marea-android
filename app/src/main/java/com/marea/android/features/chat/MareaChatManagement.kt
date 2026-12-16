package com.marea.android.features.chat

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray

private val MgInk = Color(0xFF1A1A1A)
private val MgMuted = Color(0xFF8C8C8C)
private val MgLine = Color(0xFFEFEFEF)
private val MgIconBg = Color(0xFFF2F2F2)
private val MgIconTint = Color(0xFF4A4A4A)
private val MgChevron = Color(0xFFBDBDBD)
private val MgGroup = Color(0xFF9A9A9A)

@Composable
fun ChatManagementScreen(onBack: () -> Unit = {}, onOpenChatStyle: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("marea_gpt_chat", android.content.Context.MODE_PRIVATE) }
    var wallpaper by remember { mutableStateOf(prefs.getString("chat_wallpaper_uri", null)) }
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

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(
            Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = MgInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("聊天管理", color = MgInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Text(
                "APPEARANCE",
                color = MgGroup,
                fontSize = 10.sp,
                letterSpacing = 1.8.sp,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.padding(start = 6.dp)
            )
            Spacer(Modifier.height(8.dp))
            MgCard {
                MgRow(
                    icon = Icons.Outlined.Photo,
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
                    MgRow(icon = Icons.Outlined.DateRange, title = "恢复默认背景", detail = null, showArrow = false) {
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
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = "聊天样式",
                    detail = "气泡、头像、字号、虚线",
                    onClick = { onOpenChatStyle() }
                )
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "CONVERSATION",
                color = MgGroup,
                fontSize = 10.sp,
                letterSpacing = 1.8.sp,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.padding(start = 6.dp)
            )
            Spacer(Modifier.height(8.dp))
            MgCard {
                MgRow(
                    icon = Icons.Outlined.DateRange,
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
                    icon = Icons.Outlined.Share,
                    title = "导出聊天记录",
                    detail = exportStatus.ifBlank { "存成一个 txt 文件" },
                    showArrow = true,
                    onClick = { exportPicker.launch("marea-chat.txt") }
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空聊天记录？", color = MgInk, fontFamily = FontFamily.Serif) },
            text = { Text("此操作会删除本机保存的全部聊天消息，无法恢复。", color = MgMuted) },
            confirmButton = {
                TextButton(onClick = {
                    prefs.edit().putString("messages", "[]").apply()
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
private fun MgCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Column(content = content)
    }
}

@Composable
private fun MgDivider() {
    Box(
        Modifier.fillMaxWidth().padding(start = 56.dp, end = 14.dp).height(1.dp)
            .background(MgLine)
    )
}

@Composable
private fun MgRow(
    icon: ImageVector,
    title: String,
    detail: String?,
    showArrow: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(MgIconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MgIconTint, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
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