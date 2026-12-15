package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontStyle
import com.marea.android.design.theme.MareaSerif
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

private data class ChatMessage(
    val id: String,
    val text: String,
    val fromUser: Boolean,
    val at: Long = System.currentTimeMillis(),
    val isError: Boolean = false,
    val reasoning: String? = null,
    val usage: String? = null
)

@Composable
fun ChatHomeScreen(onBack: () -> Unit = {}, onOpenChatManagement: () -> Unit = {}, onOpenSettings: () -> Unit = {}) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE) }
    val profile = remember { context.getSharedPreferences("marea_profile", Context.MODE_PRIVATE) }
    val companionName = profile.getString("right_name", "宋祁") ?: "宋祁"
    val companionAvatar = profile.getString("right_avatar", null)
    val userAvatar = profile.getString("left_avatar", null)
    val userName = profile.getString("left_name", null)?.ifBlank { "You" } ?: "You"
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
    var editingId by remember { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun saveMessages() {
        val array = JSONArray()
        messages.forEach { array.put(JSONObject().put("id", it.id).put("text", it.text).put("fromUser", it.fromUser).put("at", it.at).put("isError", it.isError).put("reasoning", it.reasoning ?: "").put("usage", it.usage ?: "")) }
        preferences.edit().putString("messages", array.toString()).apply()
    }

    fun sendMessage() {
        val prompt = draft.trim()
        if (prompt.isEmpty() || isSending) return
        val cfg = MareaApi.load(context)
        if (!cfg.isReady) {
            onOpenSettings()
            return
        }
        editingId?.let { editing ->
            val index = messages.indexOfFirst { it.id == editing }
            if (index >= 0) {
                while (messages.size > index) messages.removeAt(messages.lastIndex)
            }
            editingId = null
        }
        messages.add(ChatMessage(UUID.randomUUID().toString(), prompt, true))
        saveMessages()
        draft = ""
        isSending = true
        scope.launch {
            try {
                val systemPrompt = MareaApi.systemPrompt(context)
                val history = messages.filter { !it.isError }.takeLast(40).map { it.fromUser to it.text }
                val result = withContext(Dispatchers.IO) { MareaApi.chat(cfg, systemPrompt, history) }
                messages.add(
                    ChatMessage(
                        UUID.randomUUID().toString(),
                        result.content,
                        false,
                        reasoning = result.reasoning,
                        usage = result.usageNote
                    )
                )
                saveMessages()
            } catch (error: Exception) {
                val reason = error.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                messages.add(ChatMessage(UUID.randomUUID().toString(), "请求失败：" + reason, false, isError = true))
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
        val cfg = MareaApi.load(context)
        if (!cfg.isReady) {
            isSending = false
            onOpenSettings()
            return
        }
        scope.launch {
            try {
                val systemPrompt = MareaApi.systemPrompt(context)
                val history = messages.filter { !it.isError }.takeLast(40).map { it.fromUser to it.text }
                val result = withContext(Dispatchers.IO) { MareaApi.chat(cfg, systemPrompt, history) }
                messages.add(
                    ChatMessage(
                        UUID.randomUUID().toString(),
                        result.content,
                        false,
                        reasoning = result.reasoning,
                        usage = result.usageNote
                    )
                )
                saveMessages()
            } catch (error: Exception) {
                val reason = error.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                messages.add(ChatMessage(UUID.randomUUID().toString(), "请求失败：" + reason, false, isError = true))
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
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.84f),
            shadowElevation = 2.dp
        ) {
        Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 8.dp), verticalAlignment=Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick=onBack, modifier=Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription="返回", tint=Color(0xFF1A1A1A))
            }
            Spacer(Modifier.width(8.dp))
            MareaSquareAvatar(companionAvatar, companionName, MareaChatStyleStore.style.meta)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement=Arrangement.Center) {
                Text(companionName, color=Color(0xFF1A1A1A), fontSize=16.sp, fontWeight=FontWeight.SemiBold, fontFamily=FontFamily.Serif)
            }
            androidx.compose.material3.IconButton(onClick=onOpenChatManagement, modifier=Modifier.size(40.dp)) {
                Icon(Icons.Filled.MoreHoriz, contentDescription="聊天管理", tint=Color(0xFF4A4D52))
            }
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
                    Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.32f)))
                } else {
                    Box(Modifier.fillMaxSize().background(Color.White))
                }
            } else {
                Box(Modifier.fillMaxSize().background(Color.White))
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal=12.dp, vertical=8.dp),
                    state=listState,
                    verticalArrangement=Arrangement.spacedBy(2.dp)
                ) {
                    items(messages, key={it.id}) { message -> MareaMessageBlock(
                            message = message,
                            name = if (message.fromUser) userName else companionName,
                            avatarUri = if (message.fromUser) userAvatar else companionAvatar,
                            isUser = message.fromUser,
                            containerWidth = maxWidth,
                            onLongClick = { selectedMessage = message }
                        )
                    }
                    if(isSending) item {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            MareaSquareAvatar(companionAvatar, companionName, MareaChatStyleStore.style.meta)
                            Spacer(Modifier.width(10.dp))
                            CircularProgressIndicator(Modifier.size(17.dp),color=Color(0xFF555555),strokeWidth=2.dp)
                        }
                    }
                }
            }
        }
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.9f),
            shadowElevation = 3.dp
        ) {
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),verticalAlignment=Alignment.Bottom) {
            androidx.compose.material3.IconButton(onClick=onOpenChatManagement,modifier=Modifier.size(42.dp)) {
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
                    if (message.fromUser && !isSending) {
                        TextButton(onClick = {
                            editingId = message.id
                            draft = message.text
                            selectedMessage = null
                        }) { Text("编辑", color = Color(0xFF111111)) }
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
                item.optString("id").ifBlank { UUID.randomUUID().toString() }, text,
                item.optBoolean("fromUser"), item.optLong("at", 0L),
                item.optBoolean("isError", false),
                item.optString("reasoning").takeIf { it.isNotBlank() },
                item.optString("usage").takeIf { it.isNotBlank() }
            ))
        }
    }
}.getOrDefault(emptyList())


@Composable
private fun MareaMessageBlock(
    message: ChatMessage,
    name: String,
    avatarUri: String?,
    isUser: Boolean,
    containerWidth: androidx.compose.ui.unit.Dp,
    onLongClick: () -> Unit
) {
    val st = MareaChatStyleStore.style
    val bubble = if (isUser) st.user else st.assistant
    val meta = st.meta
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isUser) {
                MareaNameStamp(name, message.at, meta, alignEnd = true)
                Spacer(Modifier.width(10.dp))
                MareaSquareAvatar(avatarUri, name, meta)
            } else {
                MareaSquareAvatar(avatarUri, name, meta)
                Spacer(Modifier.width(10.dp))
                MareaNameStamp(name, message.at, meta, alignEnd = false)
            }
        }
        Spacer(Modifier.height(5.dp))
        MareaDashedDivider(meta.lineColor)
        Spacer(Modifier.height(7.dp))
        MareaReasoning(message)
        Surface(
            Modifier.widthIn(max = containerWidth * bubble.maxWidth).combinedClickable(
                onClick = {},
                onLongClick = onLongClick
            ),
            shape = RoundedCornerShape(bubble.radius.dp),
            color = bubble.background,
            shadowElevation = bubble.shadow.dp
        ) {
            SelectionContainer {
                Text(
                    message.text,
                    Modifier.padding(horizontal = bubble.paddingH.dp, vertical = bubble.paddingV.dp),
                    fontSize = bubble.fontSize.sp,
                    color = bubble.text,
                    fontFamily = MareaSerif,
                    lineHeight = bubble.lineHeight.sp
                )
            }
        }
        if (!message.usage.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                message.usage!!,
                fontFamily = MareaSerif,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                color = Color(0xFFB0AEA8)
            )
        }
    }
}

@Composable
private fun MareaNameStamp(name: String, at: Long, meta: ChatMetaStyle, alignEnd: Boolean) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            name,
            fontFamily = MareaSerif,
            fontStyle = FontStyle.Italic,
            fontSize = meta.nameSize.sp,
            color = meta.nameColor,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Text(
            formatChatStamp(at),
            fontFamily = MareaSerif,
            fontSize = meta.timeSize.sp,
            letterSpacing = 1.2.sp,
            color = meta.timeColor
        )
    }
}

@Composable
private fun MareaDashedDivider(color: Color) {
    Canvas(Modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(size.width, 0f),
            strokeWidth = 1f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
        )
    }
}

@Composable
private fun MareaSquareAvatar(uri: String?, name: String, meta: ChatMetaStyle) {
    if (!meta.showAvatar) return
    val context = LocalContext.current
    val size = meta.avatarSize.dp
    val shape = RoundedCornerShape(meta.avatarRadius.dp)
    val bitmap by produceState<android.graphics.Bitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (uri.isNullOrBlank()) null
                else context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    Surface(Modifier.size(size), shape = shape, color = Color(0xFFE9E7E1)) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize().clip(shape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    name.take(1),
                    fontFamily = MareaSerif,
                    fontSize = (meta.avatarSize * 0.38f).sp,
                    color = Color(0xFF6B6A66)
                )
            }
        }
    }
}

private fun formatChatStamp(at: Long): String {
    if (at <= 0L) return ""
    return runCatching {
        SimpleDateFormat("EEE · HH:mm:ss", Locale.ENGLISH).format(Date(at)).uppercase(Locale.ENGLISH)
    }.getOrDefault("")
}

@Composable
private fun MareaReasoning(message: ChatMessage) {
    val text = message.reasoning
    if (text.isNullOrBlank()) return
    var expanded by remember(message.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
        Text(
            if (expanded) "Reasoning ⌃" else "Reasoning ⌄",
            modifier = Modifier.clickable { expanded = !expanded }.padding(vertical = 3.dp),
            fontFamily = MareaSerif,
            fontStyle = FontStyle.Italic,
            fontSize = 12.sp,
            letterSpacing = 0.4.sp,
            color = Color(0xFF8F8D87)
        )
        if (expanded) {
            Text(
                text,
                Modifier.fillMaxWidth().padding(start = 11.dp, top = 2.dp, bottom = 4.dp)
                    .drawBehind {
                        drawRect(Color(0xFFD8D6CF), size = androidx.compose.ui.geometry.Size(1f, size.height))
                    },
                fontFamily = MareaSerif,
                fontSize = 12.5.sp,
                lineHeight = 20.sp,
                color = Color(0xFF6F6D67)
            )
        }
    }
}
