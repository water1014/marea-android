package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private data class ChatMessage(val id: String, val text: String, val fromUser: Boolean)

@Composable
fun ChatHomeScreen() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE) }
    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            addAll(readChatMessages(preferences.getString("messages", "[]") ?: "[]"))
        }
    }
    var draft by remember { mutableStateOf("") }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showModelSettings by remember { mutableStateOf(false) }
    var endpoint by remember { mutableStateOf(preferences.getString("api_endpoint", "") ?: "") }
    var apiKey by remember { mutableStateOf(preferences.getString("api_key", "") ?: "") }
    var model by remember { mutableStateOf(preferences.getString("model_name", "") ?: "") }
    var isSending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun saveMessages() {
        val array = JSONArray()
        messages.forEach { array.put(JSONObject().put("id", it.id).put("text", it.text).put("fromUser", it.fromUser)) }
        preferences.edit().putString("messages", array.toString()).apply()
    }

    fun sendMessage() {
        val prompt = draft.trim()
        if (prompt.isEmpty() || isSending) return
        val apiEndpoint = endpoint.trim()
        val apiModel = model.trim()
        val apiSecret = apiKey.trim()
        if (apiEndpoint.isBlank() || apiModel.isBlank()) {
            showModelSettings = true
            return
        }
        messages.add(ChatMessage(UUID.randomUUID().toString(), prompt, true))
        saveMessages()
        draft = ""
        isSending = true
        scope.launch {
            try {
                val history = messages.map { it.fromUser to it.text }
                val reply = withContext(Dispatchers.IO) {
                    requestChatCompletion(apiEndpoint, apiSecret, apiModel, history)
                }
                messages.add(ChatMessage(UUID.randomUUID().toString(), reply, false))
                saveMessages()
            } catch (error: Exception) {
                val reason = error.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                messages.add(ChatMessage(UUID.randomUUID().toString(), "请求失败：" + reason, false))
                saveMessages()
            } finally {
                isSending = false
            }
        }
    }

    fun regenerateFrom(message: ChatMessage) {
        if (isSending || message.fromUser) return
        val selectedIndex = messages.indexOfFirst { it.id == message.id }
        if (selectedIndex < 0) return
        val userIndex = (selectedIndex - 1 downTo 0).firstOrNull { messages[it].fromUser } ?: return
        while (messages.size > userIndex + 1) messages.removeAt(messages.lastIndex)
        saveMessages()
        selectedMessage = null
        isSending = true
        val apiEndpoint = endpoint.trim()
        val apiModel = model.trim()
        val apiSecret = apiKey.trim()
        if (apiEndpoint.isBlank() || apiModel.isBlank()) {
            isSending = false
            showModelSettings = true
            return
        }
        scope.launch {
            try {
                val history = messages.map { it.fromUser to it.text }
                val reply = withContext(Dispatchers.IO) {
                    requestChatCompletion(apiEndpoint, apiSecret, apiModel, history)
                }
                messages.add(ChatMessage(UUID.randomUUID().toString(), reply, false))
                saveMessages()
            } catch (error: Exception) {
                val reason = error.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                messages.add(ChatMessage(UUID.randomUUID().toString(), "请求失败：" + reason, false))
                saveMessages()
            } finally {
                isSending = false
            }
        }
    }

    LaunchedEffect(messages.size, isSending) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(Modifier.fillMaxSize().background(Color.White).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(end = 8.dp, top = 2.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { showModelSettings = true }) {
                Text("⚙", color = Color(0xFF333333), fontSize = 18.sp)
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 13.dp, vertical = 8.dp),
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
                        modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { selectedMessage = message }),
                        shape = RoundedCornerShape(
                            topStart = 16.dp, topEnd = 16.dp,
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
            if (isSending) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MessageAvatar("AI", true)
                        Spacer(Modifier.width(10.dp))
                        CircularProgressIndicator(Modifier.size(17.dp), color = Color(0xFF333333), strokeWidth = 2.dp)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("+", Modifier.size(38.dp), color = Color(0xFF222222), fontSize = 25.sp)
                Spacer(Modifier.width(7.dp))
                Surface(Modifier.weight(1f), shape = RoundedCornerShape(19.dp), color = Color(0xFFF3F3F3)) {
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = Color(0xFF111111), fontFamily = FontFamily.Serif),
                        decorationBox = { inner ->
                            if (draft.isEmpty()) Text("输入消息…", fontSize = 14.sp, color = Color(0xFF888888))
                            inner()
                        },
                        maxLines = 5
                    )
                }
                Spacer(Modifier.width(5.dp))
                TextButton(enabled = draft.isNotBlank() && !isSending, onClick = { sendMessage() }) {
                    Text(if (isSending) "…" else "发送", color = Color(0xFF111111), fontWeight = FontWeight.Medium)
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("☻", fontSize = 21.sp, color = Color(0xFF222222), modifier = Modifier.combinedClickable(
                    onClick = { draft += "😊" }, onLongClick = { draft += "❤️" }
                ))
            }
        }
    }

    if (showModelSettings) {
        AlertDialog(
            onDismissRequest = { showModelSettings = false },
            title = { Text("模型设置", color = Color(0xFF111111), fontFamily = FontFamily.Serif) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(endpoint, { endpoint = it }, label = { Text("API 地址") }, placeholder = { Text("https://api.example.com/v1") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, label = { Text("模型名称") }, placeholder = { Text("例如 gpt-4o-mini") }, singleLine = true)
                    OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API Key") }, singleLine = true)
                    Text("支持 OpenAI Chat Completions 兼容接口。密钥仅保存在本机。", fontSize = 11.sp, color = Color(0xFF777777))
                }
            },
            confirmButton = {
                TextButton(enabled = endpoint.isNotBlank() && model.isNotBlank(), onClick = {
                    preferences.edit().putString("api_endpoint", endpoint.trim())
                        .putString("api_key", apiKey.trim()).putString("model_name", model.trim()).apply()
                    showModelSettings = false
                }) { Text("保存", color = Color(0xFF111111)) }
            },
            dismissButton = { TextButton(onClick = { showModelSettings = false }) { Text("取消", color = Color(0xFF777777)) } },
            containerColor = Color.White
        )
    }

    selectedMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { selectedMessage = null },
            title = { Text("消息操作", color = Color(0xFF111111), fontFamily = FontFamily.Serif) },
            confirmButton = {
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("message", message.text))
                    selectedMessage = null
                }) { Text("复制", color = Color(0xFF111111)) }
            },
            dismissButton = {
                Row {
                    if (!message.fromUser && !isSending) {
                        TextButton(onClick = { regenerateFrom(message) }) {
                            Text("重新生成", color = Color(0xFF111111))
                        }
                    }
                    TextButton(onClick = { messages.removeAll { it.id == message.id }; saveMessages(); selectedMessage = null }) {
                        Text("删除", color = Color(0xFF111111))
                    }
                    TextButton(onClick = { selectedMessage = null }) { Text("取消", color = Color(0xFF777777)) }
                }
            },
            containerColor = Color.White
        )
    }
}

private suspend fun requestChatCompletion(
    endpoint: String,
    apiKey: String,
    model: String,
    history: List<Pair<Boolean, String>>
): String {
    val base = endpoint.trim().trimEnd('/')
    val requestUrl = when {
        base.endsWith("/chat/completions") -> base
        base.endsWith("/v1") -> base + "/chat/completions"
        else -> base + "/v1/chat/completions"
    }
    val requestMessages = JSONArray()
    history.forEach { (fromUser, text) ->
        requestMessages.put(JSONObject().put("role", if (fromUser) "user" else "assistant").put("content", text))
    }
    val body = JSONObject().put("model", model).put("messages", requestMessages).put("stream", false)
    val connection = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 20000
        readTimeout = 90000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("Accept", "application/json")
        if (apiKey.isNotBlank()) setRequestProperty("Authorization", "Bearer " + apiKey)
    }
    try {
        connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val responseText = (if (status in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            val detail = runCatching { JSONObject(responseText).optJSONObject("error")?.optString("message") }.getOrNull()
            throw IllegalStateException("HTTP " + status + if (!detail.isNullOrBlank()) "：" + detail else "")
        }
        val content = JSONObject(responseText).optJSONArray("choices")
            ?.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.trim().orEmpty()
        if (content.isBlank()) throw IllegalStateException("模型返回内容为空")
        return content
    } finally {
        connection.disconnect()
    }
}

@Composable
private fun MessageAvatar(label: String, isAi: Boolean) {
    Surface(Modifier.size(34.dp), shape = if (isAi) CircleShape else RoundedCornerShape(11.dp),
        color = if (isAi) Color(0xFF111111) else Color(0xFFF0F0F0)) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (isAi) Color.White else Color(0xFF111111), fontSize = 11.sp,
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium)
        }
    }
}

private fun readChatMessages(raw: String): List<ChatMessage> = runCatching {
    val array = JSONArray(raw)
    buildList {
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val text = item.optString("text")
            if (text.isNotBlank()) add(ChatMessage(
                item.optString("id").ifBlank { UUID.randomUUID().toString() }, text, item.optBoolean("fromUser")
            ))
        }
    }
}.getOrDefault(emptyList())
