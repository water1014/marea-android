package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class ChatMessage(
    val id: String,
    val text: String,
    val fromUser: Boolean
)

@Composable
fun ChatHomeScreen() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE)
    }
    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            addAll(readChatMessages(preferences.getString("messages", "[]") ?: "[]"))
        }
    }
    var draft by remember { mutableStateOf("") }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()

    fun saveMessages() {
        val array = JSONArray()
        messages.forEach { message ->
            array.put(
                JSONObject()
                    .put("id", message.id)
                    .put("text", message.text)
                    .put("fromUser", message.fromUser)
            )
        }
        preferences.edit().putString("messages", array.toString()).apply()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .imePadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.Top
                ) {
                    if (!message.fromUser) {
                        MessageAvatar("AI", true)
                        Spacer(Modifier.width(9.dp))
                    }
                    Surface(
                        modifier = Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = { selectedMessage = message }
                        ),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomEnd = if (message.fromUser) 4.dp else 16.dp,
                            bottomStart = if (message.fromUser) 16.dp else 4.dp
                        ),
                        color = if (message.fromUser) Color(0xFF111111) else Color(0xFFF3F3F3),
                        shadowElevation = 0.3.dp
                    ) {
                        Text(
                            message.text,
                            Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            fontSize = 14.sp,
                            color = if (message.fromUser) Color.White else Color(0xFF111111),
                            fontFamily = FontFamily.Serif
                        )
                    }
                    if (message.fromUser) {
                        Spacer(Modifier.width(9.dp))
                        MessageAvatar("我", false)
                    }
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "+",
                    modifier = Modifier
                        .size(38.dp)
                        .combinedClickable(onClick = {}, onLongClick = {}),
                    color = Color(0xFF222222),
                    fontSize = 25.sp
                )
                Spacer(Modifier.width(7.dp))
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(19.dp),
                    color = Color(0xFFF3F3F3)
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 14.sp,
                            color = Color(0xFF111111),
                            fontFamily = FontFamily.Serif
                        ),
                        decorationBox = { inner ->
                            if (draft.isEmpty()) {
                                Text("输入消息…", fontSize = 14.sp, color = Color(0xFF888888))
                            }
                            inner()
                        },
                        maxLines = 5
                    )
                }
                Spacer(Modifier.width(5.dp))
                TextButton(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        messages.add(
                            ChatMessage(
                                UUID.randomUUID().toString(),
                                draft.trim(),
                                true
                            )
                        )
                        saveMessages()
                        draft = ""
                    }
                ) {
                    Text("发送", color = Color(0xFF111111), fontWeight = FontWeight.Medium)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, top = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "☻",
                    fontSize = 21.sp,
                    color = Color(0xFF222222),
                    modifier = Modifier.combinedClickable(
                        onClick = { draft += "😊" },
                        onLongClick = { draft += "❤️" }
                    )
                )
            }
        }
    }

    selectedMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { selectedMessage = null },
            title = {
                Text("消息操作", color = Color(0xFF111111), fontFamily = FontFamily.Serif)
            },
            confirmButton = {
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("message", message.text))
                    selectedMessage = null
                }) {
                    Text("复制", color = Color(0xFF111111))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        messages.removeAll { it.id == message.id }
                        saveMessages()
                        selectedMessage = null
                    }) { Text("删除", color = Color(0xFF111111)) }
                    TextButton(onClick = { selectedMessage = null }) {
                        Text("取消", color = Color(0xFF777777))
                    }
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
private fun MessageAvatar(label: String, isAi: Boolean) {
    Surface(
        Modifier.size(34.dp),
        shape = if (isAi) CircleShape else RoundedCornerShape(11.dp),
        color = if (isAi) Color(0xFF111111) else Color(0xFFF0F0F0)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                color = if (isAi) Color.White else Color(0xFF111111),
                fontSize = 11.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun readChatMessages(raw: String): List<ChatMessage> = runCatching {
    val array = JSONArray(raw)
    buildList {
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val text = item.optString("text")
            if (text.isNotBlank()) {
                add(
                    ChatMessage(
                        item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        text,
                        item.optBoolean("fromUser")
                    )
                )
            }
        }
    }
}.getOrDefault(emptyList())
