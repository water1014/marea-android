package com.marea.android.features.chat

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import android.graphics.BitmapFactory
import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private data class ChatMessage(val id: String, val text: String, val fromUser: Boolean)

@Composable
fun ChatHomeScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE) }
    val profile = remember { context.getSharedPreferences("marea_profile", Context.MODE_PRIVATE) }
    val companionName = profile.getString("right_name", "宋祁") ?: "宋祁"
    val companionAvatar = profile.getString("right_avatar", null)
    val userAvatar = profile.getString("left_avatar", null)
    var showMoreActions by remember { mutableStateOf(false) }
    var chatWallpaper by remember { mutableStateOf(preferences.getString("chat_wallpaper_uri", null)) }
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            chatWallpaper = uri.toString()
            preferences.edit().putString("chat_wallpaper_uri", chatWallpaper).apply()
        }
    }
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
        Row(Modifier.fillMaxWidth().height(64.dp).background(Color.White).padding(horizontal=14.dp), verticalAlignment=Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick=onBack, modifier=Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription="返回", tint=Color(0xFF1A1A1A))
            }
            Spacer(Modifier.width(8.dp))
            ProfileAvatar(companionAvatar, companionName, Modifier.size(36.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement=Arrangement.Center) {
                Text(companionName, color=Color(0xFF1A1A1A), fontSize=16.sp, fontWeight=FontWeight.SemiBold, fontFamily=FontFamily.Serif)
            }
            androidx.compose.material3.IconButton(onClick={showMoreActions=true}, modifier=Modifier.size(40.dp)) {
                Icon(Icons.Filled.MoreHoriz, contentDescription="更多", tint=Color(0xFF4A4D52))
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (!chatWallpaper.isNullOrBlank()) {
                val wallpaperUri = remember(chatWallpaper) { Uri.parse(chatWallpaper) }
                val wallpaperBitmap by produceState<android.graphics.Bitmap?>(null, wallpaperUri) {
                    value = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(wallpaperUri)?.use { BitmapFactory.decodeStream(it) }
                        }.getOrNull()
                    }
                }
                if (wallpaperBitmap != null) {
                    Image(
                        bitmap = wallpaperBitmap!!.asImageBitmap(),
                        contentDescription = "聊天背景壁纸",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.5f)))
                } else {
                    Box(Modifier.fillMaxSize().background(Color.White))
                }
            } else {
                Box(Modifier.fillMaxSize().background(Color.White))
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val bubbleMaxWidth = maxWidth * 0.62f
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal=12.dp, vertical=8.dp),
                    state=listState,
                    verticalArrangement=Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key={it.id}) { message ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement=if(message.fromUser) Arrangement.End else Arrangement.Start,
                            verticalAlignment=Alignment.Bottom
                        ) {
                            if(!message.fromUser) {
                                ProfileAvatar(companionAvatar, companionName, Modifier.size(36.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Surface(
                                Modifier.widthIn(max=bubbleMaxWidth).combinedClickable(
                                    onClick={},
                                    onLongClick={selectedMessage=message}
                                ),
                                shape=RoundedCornerShape(16.dp),
                                color=if(message.fromUser) Color(0xFFF2F2F2) else Color.White,
                                border=if(message.fromUser) null else androidx.compose.foundation.BorderStroke(1.dp,Color(0xFFE6E6E6)),
                                shadowElevation=0.dp
                            ) {
                                SelectionContainer {
                                    Text(
                                        message.text,
                                        Modifier.padding(horizontal=13.dp, vertical=9.dp),
                                        fontSize=16.sp,
                                        color=Color(0xFF1A1A1A),
                                        fontFamily=FontFamily.Serif,
                                        lineHeight=22.4.sp
                                    )
                                }
                            }
                            if(message.fromUser) {
                                Spacer(Modifier.width(9.dp))
                                ProfileAvatar(userAvatar, "我", Modifier.size(36.dp))
                            }
                        }
                    }
                    if(isSending) item {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            ProfileAvatar(companionAvatar, companionName, Modifier.size(36.dp))
                            Spacer(Modifier.width(10.dp))
                            CircularProgressIndicator(Modifier.size(17.dp),color=Color(0xFF555555),strokeWidth=2.dp)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(Color.White).padding(start=12.dp,end=14.dp,top=9.dp,bottom=10.dp),verticalAlignment=Alignment.Bottom) {
            androidx.compose.material3.IconButton(onClick={showMoreActions=true},modifier=Modifier.size(42.dp)) {
                Icon(Icons.Filled.Add,contentDescription="添加",tint=Color(0xFF4A4D52))
            }
            Spacer(Modifier.width(5.dp))
            Surface(Modifier.weight(1f).defaultMinSize(minHeight=44.dp),shape=RoundedCornerShape(14.dp),color=Color(0xFFF5F6F7)) {
                BasicTextField(
                    value=draft,onValueChange={draft=it},
                    modifier=Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=12.dp),
                    textStyle=androidx.compose.ui.text.TextStyle(fontSize=16.sp,color=Color(0xFF1A1A1A),fontFamily=FontFamily.Serif,lineHeight=22.sp),
                    maxLines=6,
                    keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),
                    keyboardActions=KeyboardActions(onSend={ if(!isSending && draft.isNotBlank()) sendMessage() }),
                    decorationBox={ inner ->
                        Box {
                            if(draft.isEmpty()) Text("发送消息…",color=Color(0xFFA8A8A8),fontSize=15.sp,fontFamily=FontFamily.Serif)
                            inner()
                        }
                    }
                )
            }
            Spacer(Modifier.width(5.dp))
            androidx.compose.material3.IconButton(onClick={draft+="😊"},modifier=Modifier.size(42.dp)) {
                Icon(Icons.Filled.EmojiEmotions,contentDescription="表情",tint=Color(0xFF777777))
            }
            androidx.compose.material3.IconButton(onClick={if(!isSending && draft.isNotBlank()) sendMessage()},enabled=!isSending && draft.isNotBlank(),modifier=Modifier.size(42.dp)) {
                if(isSending) CircularProgressIndicator(Modifier.size(19.dp),color=Color(0xFF777777),strokeWidth=2.dp)
                else Icon(Icons.AutoMirrored.Filled.Send,contentDescription="发送",tint=if(draft.isNotBlank()) Color(0xFF1A1A1A) else Color(0xFFB8B8B8))
            }
        }
    }
    if(showMoreActions) AlertDialog(
        onDismissRequest={showMoreActions=false},
        title={Text("聊天设置",color=Color(0xFF171717),fontFamily=FontFamily.Serif)},
        text={
            Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                TextButton(onClick={showMoreActions=false;wallpaperPicker.launch(arrayOf("image/*"))}) {
                    Text("更换聊天壁纸",color=Color(0xFF171717))
                }
                if (!chatWallpaper.isNullOrBlank()) {
                    TextButton(onClick={
                        chatWallpaper=null
                        preferences.edit().remove("chat_wallpaper_uri").apply()
                        showMoreActions=false
                    }) { Text("恢复纯白背景",color=Color(0xFF777777)) }
                }
            }
        },
        confirmButton={TextButton(onClick={showMoreActions=false;showModelSettings=true}){Text("模型设置",color=Color(0xFF171717))}},
        dismissButton={TextButton(onClick={showMoreActions=false}){Text("取消",color=Color(0xFF777777))}},
        containerColor=Color.White
    )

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
private fun ProfileAvatar(uri:String?,fallback:String,modifier:Modifier=Modifier) {
 val context=LocalContext.current
 val bitmap by produceState<android.graphics.Bitmap?>(null,uri) {
  value=withContext(Dispatchers.IO){runCatching{if(uri.isNullOrBlank()) null else context.contentResolver.openInputStream(Uri.parse(uri))?.use{BitmapFactory.decodeStream(it)}}.getOrNull()}
 }
 Surface(modifier,shape=CircleShape,color=Color(0xFFE2E2E2)) {
  if(bitmap!=null) Image(bitmap!!.asImageBitmap(),contentDescription=fallback,modifier=Modifier.fillMaxSize().clip(CircleShape),contentScale=ContentScale.Crop)
  else Box(contentAlignment=Alignment.Center){Text(fallback.take(1),color=Color(0xFF333333),fontFamily=FontFamily.Serif,fontSize=15.sp)}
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
