package com.marea.android.features.chat
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.Backdrop

import android.content.Context
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import android.os.Build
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.Send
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import android.graphics.BitmapFactory
import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

internal data class ChatQuote(val name: String, val text: String)
internal data class ChatToolStep(val title: String, val subtitle: String, val lines: List<String> = emptyList())
internal data class ChatMessage(
    val id: String,
    val text: String,
    val fromUser: Boolean,
    val at: Long = System.currentTimeMillis(),
    val isError: Boolean = false,
    val reasoning: String? = null,
    val usage: String? = null,
    val imageUri: String? = null,
    val attachments: List<ChatFileAttachment> = emptyList(),
    val links: List<ChatLink> = emptyList(),
    val imageUris: List<String> = emptyList(),
    val quote: ChatQuote? = null,
    val interrupted: Boolean = false,
    val steps: List<ChatToolStep> = emptyList()
) {
    fun images(): List<String> = imageUris.filter { it.isNotBlank() }.ifEmpty { listOfNotNull(imageUri?.takeIf { it.isNotBlank() }) }
}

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
    val wallpaperBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, chatWallpaper) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (chatWallpaper.isNullOrBlank()) null
                else context.contentResolver.openInputStream(Uri.parse(chatWallpaper))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            chatWallpaper = uri.toString()
            preferences.edit().putString("chat_wallpaper_uri", chatWallpaper).apply()
        }
    }
    MareaChatRuntime.ensureLoaded(context)
    val messages = MareaChatRuntime.messages
    var draft by remember { mutableStateOf("") }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var viewerUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var viewerStart by remember { mutableStateOf(0) }
    var replyQuote by remember { mutableStateOf<ChatMessage?>(null) }
    var viewingAttachment by remember { mutableStateOf<ChatFileAttachment?>(null) }
    var showEmoji by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    var modelTick by remember { mutableStateOf(0) }
    var editingId by remember { mutableStateOf<String?>(null) }
    val isSending = MareaChatRuntime.isSending
    val listState = rememberLazyListState()
    val chatBackdrop = rememberLayerBackdrop()
    val bubbleBackdrop = rememberLayerBackdrop()
    val scope = rememberCoroutineScope()
    val atBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()
            last == null || last.index >= info.totalItemsCount - 2
        }
    }

    fun saveMessages() {
        MareaChatRuntime.save(context)
    }

    fun requestReply() {
        MareaChatRuntime.requestReply(context) { onOpenSettings() }
    }
    var pendingImages by remember { mutableStateOf(listOf<String>()) }
    var pendingFiles by remember { mutableStateOf(listOf<ChatFileAttachment>()) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val added = mutableListOf<String>()
            var failed = 0
            uris.forEach { uri ->
                val saved = runCatching { MareaChatArtifacts.saveUserImage(context, uri) }.getOrNull()
                if (saved != null) added.add(saved) else failed++
            }
            if (added.isNotEmpty()) pendingImages = pendingImages + added
            if (failed > 0) {
                messages.add(ChatMessage(UUID.randomUUID().toString(), "有 " + failed + " 张图片读不到，已跳过。", false, isError = true))
                saveMessages()
            }
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val added = mutableListOf<ChatFileAttachment>()
            var failed = 0
            uris.forEach { uri ->
                val name = queryFileName(context, uri) ?: ("文件_" + System.currentTimeMillis())
                val mime = context.contentResolver.getType(uri) ?: MareaChatArtifacts.mimeOf(name)
                val att = MareaChatArtifacts.importUserFile(context, uri, name, mime)
                if (att != null) added.add(att) else failed++
            }
            if (added.isNotEmpty()) pendingFiles = pendingFiles + added
            if (failed > 0) {
                messages.add(ChatMessage(UUID.randomUUID().toString(), "有 " + failed + " 个文件读不到，或者超过 8MB，已跳过。", false, isError = true))
                saveMessages()
            }
        }
    }
    fun hasPending(): Boolean = pendingImages.isNotEmpty() || pendingFiles.isNotEmpty()
    fun retryInterrupted(message: ChatMessage) {
        if (isSending) return
        val index = messages.indexOfFirst { it.id == message.id }
        if (index < 0) return
        while (messages.size > index) messages.removeAt(messages.lastIndex)
        saveMessages()
        requestReply()
    }
    fun requestContinue() {
        MareaChatRuntime.requestReply(
            context,
            "你上一条回复被中断了。请从断掉的地方接着往下写，不要重复已经写过的内容，也不要从头重新开始。直接续写，不要解释。"
        ) { onOpenSettings() }
    }
    fun sendMessage() {
        if (isSending) return
        val prompt = draft.trim()
        val imgs = pendingImages
        val files = pendingFiles
        if (prompt.isEmpty() && imgs.isEmpty() && files.isEmpty()) return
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
        val quote = replyQuote?.let { q ->
            ChatQuote(if (q.fromUser) userName else companionName, q.text.take(300))
        }
        val now = System.currentTimeMillis()
        if (imgs.isNotEmpty()) {
            messages.add(
                ChatMessage(
                    UUID.randomUUID().toString(),
                    if (files.isEmpty()) prompt else "",
                    true,
                    at = now,
                    imageUris = imgs,
                    quote = quote
                )
            )
            if (files.isNotEmpty()) {
                messages.add(ChatMessage(UUID.randomUUID().toString(), prompt, true, at = now + 1, attachments = files))
            }
        } else if (files.isNotEmpty()) {
            messages.add(ChatMessage(UUID.randomUUID().toString(), prompt, true, at = now, attachments = files, quote = quote))
        } else {
            messages.add(ChatMessage(UUID.randomUUID().toString(), prompt, true, at = now, quote = quote))
        }
        saveMessages()
        draft = ""
        replyQuote = null
        pendingImages = emptyList()
        pendingFiles = emptyList()
        requestReply()
    }
    fun regenerateFrom(message: ChatMessage) {
        if (isSending || message.fromUser) return
        val selectedIndex = messages.indexOfFirst { it.id == message.id }
        if (selectedIndex < 0) return
        val userIndex = (selectedIndex - 1 downTo 0).firstOrNull { messages[it].fromUser } ?: return
        while (messages.size > userIndex + 1) messages.removeAt(messages.lastIndex)
        saveMessages()
        selectedMessage = null
        requestReply()
    }
    val streamingTail = if (isSending) (messages.lastOrNull()?.text?.length ?: 0) else 0
    LaunchedEffect(messages.size, isSending, streamingTail) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }

    Box(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.fillMaxSize().layerBackdrop(bubbleBackdrop)) { ChatWallpaper(chatWallpaper) }
        Box(Modifier.fillMaxSize().layerBackdrop(chatBackdrop)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal=12.dp),
                    state=listState,
                    contentPadding = PaddingValues(top = 84.dp, bottom = 150.dp),
                    verticalArrangement=Arrangement.spacedBy(2.dp)
                ) {
                    if (messages.isEmpty()) item {
                        Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "还没有话。\n说一句，我在。",
                                color = Color(0xFF9A9A9A),
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                fontFamily = MareaSerif,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    itemsIndexed(messages, key = { _, it -> it.id }) { index, message ->
                        val prevAt = messages.getOrNull(index - 1)?.at ?: 0L
                        if (message.at > 0 && (prevAt <= 0 || dayKeyOf(prevAt) != dayKeyOf(message.at))) {
                            DayDivider(message.at)
                        }
                        MareaMessageBlock(
                            message = message,
                            name = if (message.fromUser) userName else companionName,
                            avatarUri = if (message.fromUser) userAvatar else companionAvatar,
                            isUser = message.fromUser,
                            containerWidth = maxWidth,
                            glassBackdrop = bubbleBackdrop,
                            onImageClick = { uris, index -> viewerUris = uris; viewerStart = index },
                            onOpenAttachment = { viewingAttachment = it },
                            onLongClick = { selectedMessage = message }
                        )
                        if (message.interrupted && !message.fromUser && !isSending) {
                            val canContinue = message.text.isNotBlank() && !message.text.startsWith("（已停止回复）") && !message.text.startsWith("请求失败")
                            Row(
                                Modifier.fillMaxWidth().padding(start = 46.dp, top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canContinue) MareaSmallAction("继续写") { requestContinue() }
                                MareaSmallAction("重试") { retryInterrupted(message) }
                            }
                        }
                    }
                    if (isSending && (messages.lastOrNull()?.let { !it.fromUser && it.text.isBlank() } ?: true)) item {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            MareaSquareAvatar(companionAvatar, companionName, MareaChatStyleStore.style.meta)
                            Spacer(Modifier.width(10.dp))
                            CircularProgressIndicator(Modifier.size(17.dp),color=Color(0xFF555555),strokeWidth=2.dp)
                        }
                    }
                }
                if (messages.isNotEmpty() && !atBottom) {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 136.dp)
                            .clip(CircleShape)
                            .clickable { scope.launch { listState.animateScrollToItem(messages.lastIndex) } },
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp
                    ) {
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "回到底部",
                            tint = Color(0xFF3C3C3C),
                            modifier = Modifier.padding(7.dp).size(20.dp)
                        )
                    }
                }
        }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .navigationBarsPadding()
                .drawBackdrop(
                    backdrop = chatBackdrop,
                    shape = { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) },
                    effects = {
                        vibrancy()
                        blur(2f.dp.toPx())
                        lens(8f.dp.toPx(), 20f.dp.toPx())
                    },
                    onDrawSurface = {
                        drawRect(Color.White.copy(alpha = 0.22f))
                    }
                )
                .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 8.dp)
        ) {
            replyQuote?.let { q ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x14000000)).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "引用 " + (if (q.fromUser) userName else companionName) + "：" + q.text.replace("\n", " ").take(42),
                        fontSize = 11.sp,
                        color = Color(0xFF6E6E6E),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "取消引用",
                        tint = Color(0xFF7A7A7A),
                        modifier = Modifier.size(14.dp).clickable { replyQuote = null }
                    )
                }
            }
            if (pendingImages.isNotEmpty() || pendingFiles.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pendingImages.forEach { uri ->
                        PendingImageChip(uri) { pendingImages = pendingImages.filter { it != uri } }
                        Spacer(Modifier.width(8.dp))
                    }
                    pendingFiles.forEach { att ->
                        Row(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x14000000)).padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                att.name.take(14) + if (att.name.length > 14) "…" else "",
                                fontSize = 12.sp,
                                color = Color(0xFF3C3C3C),
                                maxLines = 1
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "移除",
                                tint = Color(0xFF7A7A7A),
                                modifier = Modifier.size(14.dp).clickable { pendingFiles = pendingFiles.filter { it.path != att.path } }
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp)) {
                if (draft.isEmpty()) {
                    Text(
                        "Don't leave me on read",
                        color = Color(0xFFB2B2B2),
                        fontSize = 16.sp,
                        fontFamily = MareaSerif
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 16.sp,
                        color = Color(0xFF1A1A1A),
                        fontFamily = MareaSerif,
                        lineHeight = 23.sp
                    ),
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (!isSending && (draft.isNotBlank() || hasPending())) sendMessage() })
                )
            }
            Spacer(Modifier.height(10.dp))
            if (showEmoji) {
                MareaEmojiPanel(
                    onPick = { draft += it },
                    onPickSticker = { path ->
                        if (!isSending) {
                            messages.add(ChatMessage(UUID.randomUUID().toString(), "", true, imageUri = Uri.fromFile(java.io.File(path)).toString()))
                            saveMessages()
                            requestReply()
                        }
                        showEmoji = false
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassRound(Icons.Outlined.Add, "发送文件") { filePicker.launch(arrayOf("*/*")) }
                Spacer(Modifier.width(8.dp))
                GlassRound(Icons.Outlined.Mood, "表情") { showEmoji = !showEmoji }
                Spacer(Modifier.width(8.dp))
                GlassRound(Icons.Outlined.Photo, "发送图片") { imagePicker.launch("image/*") }
                Spacer(Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0x12000000), modifier = Modifier.clickable { showModelPicker = true }) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            remember(modelTick) { MareaApi.load(context).model }.ifBlank { "选模型" },
                            fontSize = 11.sp,
                            color = Color(0xFF5F5D57)
                        )
                        Text(" ▾", fontSize = 9.sp, color = Color(0xFF8C8C8C))
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (isSending) {
                    GlassRound(Icons.Outlined.Close, "停止回复") { MareaChatRuntime.interrupt(context) }
                } else {
                    GlassRound(Icons.Outlined.Send, "发送") {
                        if (draft.isNotBlank() || hasPending()) sendMessage()
                    }
                }
            }
        }
        Box(
            Modifier.align(Alignment.TopCenter).statusBarsPadding().fillMaxWidth()
        ) {
        val modelLabel = remember(modelTick) {
            runCatching { MareaApi.load(context).model }.getOrDefault("")
        }.ifBlank { "未配置模型" }
        val lastUsage = messages.lastOrNull { !it.fromUser && !it.usage.isNullOrBlank() }?.usage.orEmpty()
        val subtitle = "在线 · " + modelLabel + if (lastUsage.isNotBlank()) " · " + lastUsage else ""
        Box(
            Modifier.fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassPill(
                    backdrop = chatBackdrop,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f).clickable { onOpenChatManagement() }
                ) {
                    Row(
                        Modifier.padding(start = 7.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(companionAvatar, companionName, Modifier.size(34.dp))
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                companionName,
                                color = Color(0xFF1C1C1C),
                                fontSize = 15.sp,
                                fontFamily = MareaSerif,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                subtitle,
                                color = Color(0xFF9A9A9A),
                                fontSize = 8.5.sp,
                                letterSpacing = 0.3.sp,
                                maxLines = 1
                            )
                        }
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color(0xFFB0B0B0),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                GlassPill(
                    backdrop = chatBackdrop,
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TopPillIcon(Icons.Outlined.Menu, "侧栏") { onBack() }
                        TopPillIcon(Icons.Outlined.Tune, "模型") { onOpenSettings() }
                        TopPillIcon(Icons.Outlined.MoreHoriz, "聊天管理") { onOpenChatManagement() }
                    }
                }
            }
        }
        }
    }
    if (viewerUris.isNotEmpty()) {
        ChatImageViewer(viewerUris, viewerStart) { viewerUris = emptyList() }
    }
    viewingAttachment?.let { att ->
        MareaAttachmentViewer(att) { viewingAttachment = null }
    }
    if (showModelPicker) {
        val currentModel = MareaApi.load(context).model
        MareaModelPickerDialog(currentModel, onDismiss = { showModelPicker = false }) { picked ->
            val cfg = MareaApi.load(context)
            MareaApi.save(context, cfg.copy(model = picked))
            modelTick++
            showModelPicker = false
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
                Column(horizontalAlignment = Alignment.End) {
                    Row {
                        if (message.text.isNotBlank()) {
                            TextButton(onClick = { replyQuote = message; selectedMessage = null }) {
                                Text("引用", color = Color(0xFF111111))
                            }
                            TextButton(onClick = {
                                MareaMemoryStore.save(
                                    context,
                                    MareaMemoryEntry(
                                        id = UUID.randomUUID().toString(),
                                        title = message.text.trim().take(14),
                                        body = message.text.trim(),
                                        category = "关键",
                                        pinned = false,
                                        at = System.currentTimeMillis()
                                    )
                                )
                                selectedMessage = null
                            }) { Text("存记忆", color = Color(0xFF111111)) }
                        }
                    }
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
            val imageUri = item.optString("imageUri").takeIf { it.isNotBlank() }
            val imageUris = runCatching {
                val arr = item.optJSONArray("imageUris") ?: JSONArray()
                buildList { for (k in 0 until arr.length()) { val u = arr.optString(k); if (u.isNotBlank()) add(u) } }
            }.getOrDefault(emptyList()).ifEmpty { listOfNotNull(imageUri) }
            val quote = item.optString("quoteText").takeIf { it.isNotBlank() }?.let { ChatQuote(item.optString("quoteName"), it) }
            val steps = runCatching {
                val arr = item.optJSONArray("steps") ?: JSONArray()
                buildList {
                    for (k in 0 until arr.length()) {
                        val o = arr.optJSONObject(k) ?: continue
                        val la = o.optJSONArray("l") ?: JSONArray()
                        val lines = buildList { for (j in 0 until la.length()) add(la.optString(j)) }
                        add(ChatToolStep(o.optString("t"), o.optString("s"), lines))
                    }
                }
            }.getOrDefault(emptyList())
            val atts = runCatching {
                val arr = item.optJSONArray("attachments") ?: JSONArray()
                buildList {
                    for (k in 0 until arr.length()) {
                        val a = arr.getJSONObject(k)
                        val path = a.optString("path")
                        if (path.isNotBlank()) add(ChatFileAttachment(a.optString("name"), path, a.optString("mime"), a.optLong("size", 0L)))
                    }
                }
            }.getOrDefault(emptyList())
            val lks = runCatching {
                val arr = item.optJSONArray("links") ?: JSONArray()
                buildList {
                    for (k in 0 until arr.length()) {
                        val l = arr.getJSONObject(k)
                        val url = l.optString("url")
                        if (url.isNotBlank()) add(ChatLink(url, l.optString("title"), l.optString("desc")))
                    }
                }
            }.getOrDefault(emptyList())
            if (text.isNotBlank() || imageUris.isNotEmpty() || atts.isNotEmpty() || lks.isNotEmpty()) add(ChatMessage(
                id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                text = text,
                fromUser = item.optBoolean("fromUser"),
                at = item.optLong("at", 0L),
                isError = item.optBoolean("isError", false),
                reasoning = item.optString("reasoning").takeIf { it.isNotBlank() },
                usage = item.optString("usage").takeIf { it.isNotBlank() },
                imageUri = imageUris.firstOrNull(),
                attachments = atts,
                links = lks,
                imageUris = imageUris,
                quote = quote,
                interrupted = item.optBoolean("interrupted", false),
                steps = steps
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
    glassBackdrop: com.kyant.backdrop.Backdrop? = null,
    onImageClick: (List<String>, Int) -> Unit = { _, _ -> },
    onOpenAttachment: (ChatFileAttachment) -> Unit = {},
    onLongClick: () -> Unit
) {
    val st = MareaChatStyleStore.style
    val bubble = if (isUser) st.user else st.assistant
    val meta = st.meta
    val plain = MareaChatOptions.bubbleMode == 1
    val parts = if (!isUser && MareaChatOptions.replyMode == 1) splitReplyText(message.text) else listOf(message.text)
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
        if (!plain) {
            MareaDashedDivider(meta.lineColor)
            Spacer(Modifier.height(7.dp))
        }
        if (message.steps.isNotEmpty()) {
            Column(Modifier.padding(bottom = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                message.steps.forEach { step -> MareaStepRow(step) }
            }
        }
        message.quote?.let { q ->
            MareaQuoteBlock(q)
            Spacer(Modifier.height(4.dp))
        }
        MareaReasoning(message)
        if (plain) {
            Column(
                Modifier.widthIn(max = containerWidth * 0.86f).pointerInput(message.id) {
                    detectTapGestures(onLongPress = { onLongClick() })
                }
            ) {
                if (message.images().isNotEmpty()) {
                    MareaChatImages(message.images(), onImageClick)
                }
                if (message.text.isNotBlank()) {
                    SelectionContainer {
                        Text(
                            message.text,
                            Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                            fontSize = bubble.fontSize.sp,
                            color = bubble.text,
                            fontFamily = MareaSerif,
                            lineHeight = bubble.lineHeight.sp
                        )
                    }
                }
            }
        } else {
            parts.forEachIndexed { partIndex, part ->
                if (partIndex > 0) Spacer(Modifier.height(6.dp))
                val bubbleShape = RoundedCornerShape(bubble.radius.dp)
                val bubbleContent: @Composable () -> Unit = {
                    Column {
                        if (partIndex == 0 && message.images().isNotEmpty()) {
                            MareaChatImages(message.images(), onImageClick)
                        }
                        if (part.isNotBlank()) {
                            SelectionContainer {
                                Text(
                                    part,
                                    Modifier.padding(horizontal = bubble.paddingH.dp, vertical = bubble.paddingV.dp),
                                    fontSize = bubble.fontSize.sp,
                                    color = bubble.text,
                                    fontFamily = MareaSerif,
                                    lineHeight = bubble.lineHeight.sp
                                )
                            }
                        }
                    }
                }
                val bubbleModifier = Modifier.widthIn(max = containerWidth * bubble.maxWidth).pointerInput(message.id) {
                    detectTapGestures(onLongPress = { onLongClick() })
                }
                when (MareaChatOptions.bubbleMaterial) {
                    1, 2 -> if (glassBackdrop != null) {
                        Box(
                            bubbleModifier.drawBackdrop(
                                backdrop = glassBackdrop,
                                shape = { bubbleShape },
                                effects = {
                                    if (MareaChatOptions.bubbleMaterial == 1) {
                                        vibrancy()
                                        blur(2f.dp.toPx())
                                        lens(8f.dp.toPx(), 18f.dp.toPx())
                                    } else {
                                        blur(8f.dp.toPx())
                                    }
                                },
                                onDrawSurface = {
                                    drawRect(bubble.background.copy(alpha = if (MareaChatOptions.bubbleMaterial == 1) 0.16f else 0.30f))
                                }
                            )
                        ) { bubbleContent() }
                    } else {
                        Surface(
                            bubbleModifier,
                            shape = bubbleShape,
                            color = bubble.background,
                            shadowElevation = bubble.shadow.dp
                        ) { bubbleContent() }
                    }
                    3 -> Box(
                        bubbleModifier.clip(bubbleShape).border(1.dp, bubble.text.copy(alpha = 0.20f), bubbleShape)
                    ) { bubbleContent() }
                    else -> Surface(
                        bubbleModifier,
                        shape = bubbleShape,
                        color = bubble.background,
                        shadowElevation = bubble.shadow.dp
                    ) { bubbleContent() }
                }
            }
        }
        if (message.attachments.isNotEmpty() || message.links.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            val attachContext = LocalContext.current
            Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
                message.attachments.forEach { att ->
                    MareaFileCard(att) { onOpenAttachment(att) }
                    Spacer(Modifier.height(5.dp))
                }
                message.links.forEach { link ->
                    MareaLinkCard(link) { openMareaLink(attachContext, link.url) }
                    Spacer(Modifier.height(5.dp))
                }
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
    Surface(Modifier.size(size), shape = shape, color = Color(0xFFECECEC)) {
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
    val showReasoning = LocalContext.current
        .getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE)
        .getBoolean("chat_show_reasoning", true)
    if (!showReasoning) return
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

@Composable
private fun GlassRound(symbol: String, onClick: () -> Unit) {
    Surface(
        Modifier.size(38.dp).clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.8f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, fontSize = 15.sp, color = Color(0xFF4A4A46))
        }
    }
}

@Composable
private fun GlassRound(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        Modifier.size(38.dp).clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(0.9.dp, Color.White.copy(alpha = 0.85f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color(0xFF4A4A46), modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun ChatWallpaper(uriString: String?) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, uriString) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (uriString.isNullOrBlank()) null
                else context.contentResolver.openInputStream(Uri.parse(uriString))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "聊天背景",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.26f)))
    } else {
        Box(Modifier.fillMaxSize().background(Color(0xFFFBFBF9)))
    }
}

/** 像 QQ/微信那样把长回复拆成几句几个气泡；短句、代码块、含标签的原文不拆。 */
private fun splitReplyText(text: String): List<String> {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || trimmed.length < 8) return listOf(trimmed)
    if (trimmed.contains("```") || trimmed.contains('<')) return listOf(trimmed)
    val lines = trimmed.lines()
    if (lines.any { line ->
            val t = line.trim()
            t.startsWith("- ") || t.startsWith("* ") || t.startsWith("#") || Regex("^\\d+[.、)]").containsMatchIn(t)
        }) return listOf(trimmed)
    val chunks = mutableListOf<String>()
    var carry = ""
    val buffer = StringBuilder()
    val enders = "。！？!?"
    val closers = "」”』）)】"
    fun flush() {
        var piece = buffer.toString().trim()
        buffer.clear()
        if (piece.isEmpty()) return
        if (piece.none { it.isLetterOrDigit() }) {
            carry += piece
            return
        }
        piece = (carry + piece).trim()
        carry = ""
        if (piece.isNotEmpty()) chunks.add(piece)
    }
    var i = 0
    while (i < trimmed.length) {
        val c = trimmed[i]
        if (c == '\n' || c == '\r') {
            flush()
            i++
            continue
        }
        buffer.append(c)
        if (c in enders) {
            var j = i + 1
            while (j < trimmed.length && (trimmed[j] in enders || trimmed[j] in closers)) {
                buffer.append(trimmed[j])
                j++
            }
            flush()
            i = j
            continue
        }
        i++
    }
    flush()
    if (carry.isNotEmpty()) {
        if (chunks.isNotEmpty()) chunks[chunks.lastIndex] = chunks.last() + carry else chunks.add(carry)
    }
    val cleaned = chunks.filter { it.any { ch -> ch.isLetterOrDigit() } }
    return if (cleaned.size <= 1) listOf(trimmed) else cleaned
}

private val MareaEmojiList = listOf(
    "😀","😄","😁","😆","😊","😋","😎","😍","🥰","😘","😗","😙","🙂","🤗","🤭","🤔",
    "😐","😑","😶","😏","😒","🙄","😬","😮","😲","🥺","😢","😭","😤","😠","😡","🤯",
    "😳","🥵","🥶","😱","😨","😰","😥","😓","🤤","😴","🤢","🤮","🤧","🥴","😵","🤐",
    "🥳","😕","😟","🙁","😣","😖","😫","😩","🥱","😈","👿","💀","💩","🤡","👻","🎃",
    "🙌","👏","🙏","🤝","👍","👎","👌","✌️","🤞","💪","❤️","🧡","💛","💚","💙","💜",
    "🖤","🤍","💔","💕","💞","✨","🌟","🔥","🎉","🎈","🍀","🌸","🌹","🌙","☀️","☔"
)

private fun queryFileName(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}.getOrNull()

private fun openMareaLinkPlaceholder() {}

private fun dayKeyOf(at: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(at))

@Composable
private fun DayDivider(at: Long) {
    val label = remember(at) { SimpleDateFormat("M月d日 EEEE", Locale.getDefault()).format(Date(at)) }
    Box(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
        Text(
            label,
            color = Color(0xFF9A9A9A),
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
            fontFamily = MareaSerif
        )
    }
}

@Composable
private fun MareaChatImage(uri: String, onClick: (String) -> Unit = {}) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "图片",
            modifier = Modifier.padding(4.dp).widthIn(max = 200.dp).heightIn(max = 240.dp).clip(RoundedCornerShape(16.dp)).clickable { onClick(uri) },
            contentScale = ContentScale.Fit
        )
    } else {
        Box(
            Modifier.padding(4.dp).size(120.dp, 80.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF0F0F0))
        )
    }
}

@Composable
private fun TopPillIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xFF3C3C3C), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun GlassPill(
    backdrop: Backdrop,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(3f.dp.toPx())
                lens(12f.dp.toPx(), 26f.dp.toPx())
            },
            onDrawSurface = {
                drawRect(Color.White.copy(alpha = 0.20f))
            }
        )
    ) {
        content()
    }
}

@Composable
private fun ChatImageViewer(uris: List<String>, startIndex: Int, onDismiss: () -> Unit) {
    if (uris.isEmpty()) return
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = startIndex.coerceIn(0, uris.lastIndex)) { uris.size }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) }
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                val uri = uris[page]
                val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, uri) {
                    value = withContext(Dispatchers.IO) {
                        runCatching { context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "图片",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
            if (uris.size > 1) {
                Text(
                    (pagerState.currentPage + 1).toString() + " / " + uris.size,
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun MareaModelPickerDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    var models by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf(current) }
    LaunchedEffect(Unit) {
        val cfg = MareaApi.load(context)
        val result = runCatching { MareaApi.listModels(cfg) }
        models = result.getOrDefault(emptyList())
        error = result.exceptionOrNull()?.message ?: ""
        loading = false
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("换模型", color = Color(0xFF1A1A1A), fontFamily = MareaSerif) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                if (loading) {
                    Text("正在拉取模型列表…", color = Color(0xFF8C8C8C), fontSize = 12.sp)
                } else if (models.isEmpty()) {
                    Text(
                        if (error.isBlank()) "没拉到模型列表，可以手动填名字。" else "拉取失败：" + error.take(90),
                        color = Color(0xFF8C8C8C), fontSize = 11.sp
                    )
                } else {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        models.forEach { id ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(id) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(id, color = Color(0xFF1A1A1A), fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (id == current) Text("当前", color = Color(0xFF8C8C8C), fontSize = 10.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    manual, { manual = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("手动输入模型名") }, shape = RoundedCornerShape(10.dp)
                )
                TextButton(onClick = { if (manual.isNotBlank()) onPick(manual.trim()) }) {
                    Text("用这个名字", color = Color(0xFF1A1A1A))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭", color = Color(0xFF8C8C8C)) } },
        containerColor = Color.White
    )
}

@Composable
private fun PendingImageChip(uri: String, onRemove: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    Box(Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFEFEFEF))) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Box(
            Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(Color(0xB3000000)).clickable { onRemove() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Close, contentDescription = "移除", tint = Color.White, modifier = Modifier.size(11.dp))
        }
    }
}


/** 聊天请求的“常驻引擎”：回复跑在进程级作用域里，离开聊天页/切到其他页都不会停；只有用户点停止才会中断。 */
internal object MareaChatRuntime {
    val messages = mutableStateListOf<ChatMessage>()
    var isSending by mutableStateOf(false)
        private set
    private var loaded = false
    private var job: Job? = null
    private var placeholderId: String? = null
    private var stopFlag: java.util.concurrent.atomic.AtomicBoolean? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private fun prefs(context: Context) =
        context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val raw = prefs(context).getString("messages", "[]") ?: "[]"
        messages.addAll(readChatMessages(raw))
    }

    fun save(context: Context) {
        val array = JSONArray()
        messages.forEach { msg ->
            val files = JSONArray()
            msg.attachments.forEach { a -> files.put(JSONObject().put("name", a.name).put("path", a.path).put("mime", a.mime).put("size", a.size)) }
            val links = JSONArray()
            msg.links.forEach { l -> links.put(JSONObject().put("url", l.url).put("title", l.title).put("desc", l.desc)) }
            val imgArr = JSONArray()
            msg.images().forEach { imgArr.put(it) }
            val stepsArr = JSONArray()
            msg.steps.forEach { st ->
                val ls = JSONArray()
                st.lines.forEach { ls.put(it) }
                stepsArr.put(JSONObject().put("t", st.title).put("s", st.subtitle).put("l", ls))
            }
            array.put(JSONObject().put("id", msg.id).put("text", msg.text).put("fromUser", msg.fromUser).put("at", msg.at).put("isError", msg.isError).put("reasoning", msg.reasoning ?: "").put("usage", msg.usage ?: "").put("imageUri", msg.imageUri ?: "").put("imageUris", imgArr).put("steps", stepsArr).put("attachments", files).put("links", links).put("quoteName", msg.quote?.name ?: "").put("quoteText", msg.quote?.text ?: "").put("interrupted", msg.interrupted))
        }
        prefs(context).edit().putString("messages", array.toString()).apply()
    }

    fun requestReply(context: Context, continueNote: String? = null, onNotReady: () -> Unit) {
        if (isSending) return
        val cfg = MareaApi.load(context)
        if (!cfg.isReady) {
            isSending = false
            onNotReady()
            return
        }
        val appContext = context.applicationContext
        val preferences = prefs(appContext)
        val abilities = "\n\n【你能做的事】\n" +
            "- 需要联网查资料、看最新消息时，只输出 [SEARCH]搜索词[/SEARCH]，系统会替你联网查好，把结果交回来你再回答；不要假装已经查过。\n" +
            "- 分享网页或出处用 [LINK url=\"https://...\" title=\"标题\" desc=\"一句说明\"]，系统会显示成链接卡片，点开就能看。\n" +
            "- 要真的给我发文件（文档、图稿、清单、网页等），用 [FILE name=\"文件名.ext\" mime=\"类型\"]文件完整内容[/FILE]。系统会把内容真正写成文件存下来发给我，文件本身就是成品，不要再说“你可以复制保存”。\n"
        val history = messages.filter { !it.isError || it.interrupted }
            .takeLast(cfg.contextLimit.coerceIn(2, 200))
            .map { msg ->
                val extra = buildString {
                    if (msg.attachments.isNotEmpty()) {
                        append("\n（随消息发了文件：" + msg.attachments.joinToString("、") { it.name } + "）")
                        msg.attachments.forEach { att ->
                            if (MareaChatArtifacts.isTextMime(att.mime)) {
                                val text = MareaChatArtifacts.readText(att.path, 1500).trim()
                                if (text.isNotEmpty()) append("\n【" + att.name + " 内容】\n" + text)
                            }
                        }
                    }
                    if (msg.links.isNotEmpty()) append("\n（链接：" + msg.links.joinToString("、") { it.url } + "）")
                                    if (msg.quote != null) append("\n（这是在回复「" + msg.quote.name + "：" + msg.quote.text.take(80) + "」）")
}
                val body = msg.text.ifBlank { if (msg.images().isNotEmpty()) "[图片]" else msg.text }
                MareaApiMessage(msg.fromUser, body + extra, msg.images())
            }.let { list -> if (continueNote != null) list + MareaApiMessage(true, "接着上面没说完的继续写，不要重复，不要从头开始。") else list }
        val recallQuery = messages.filter { !it.isError || it.interrupted }.takeLast(8)
            .joinToString(" ") { m -> m.text + " " + m.attachments.joinToString(" ") { a -> a.name } }
            .take(600)
        val baseSystem = MareaApi.systemPromptWithMemory(appContext, recallQuery) + abilities + if (continueNote != null) "\n\n【系统提示】" + continueNote else ""
        val id = UUID.randomUUID().toString()
        val stop = java.util.concurrent.atomic.AtomicBoolean(false)
        stopFlag = stop
        placeholderId = id
        messages.add(ChatMessage(id, "", false))
        isSending = true
        val webSearchOn = preferences.getBoolean("chat_web_search", true)
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        job = scope.launch {
            var streamFinished = false
            try {
                var sysPrompt = baseSystem
                var finalContent = ""
                var finalReasoning: String? = null
                var finalUsage: String? = null
                var round = 0
                while (true) {
                    streamFinished = false
                    val result = withContext(Dispatchers.IO) {
                        MareaApi.stream(cfg, sysPrompt, history, appContext, shouldStop = { stop.get() }) { content, reasoning ->
                            handler.post {
                                if (streamFinished) return@post
                                val i = messages.indexOfFirst { it.id == id }
                                if (i >= 0) {
                                    val visible = MareaChatArtifacts.stripForDisplay(content)
                                    messages[i] = messages[i].copy(
                                        text = visible,
                                        reasoning = reasoning.takeIf { it.isNotBlank() }
                                    )
                                }
                            }
                        }
                    }
                    streamFinished = true
                    val parsed = MareaChatArtifacts.parse(result.content)
                    if (parsed.searchQuery != null && webSearchOn && round < 2) {
                        round++
                        val q = parsed.searchQuery
                        handler.post {
                            val i = messages.indexOfFirst { it.id == id }
                            if (i >= 0) messages[i] = messages[i].copy(
                                text = "正在联网查：" + q,
                                steps = messages[i].steps + ChatToolStep("联网搜索", "搜「" + q + "」· 搜索中…", emptyList())
                            )
                        }
                        val hits = withContext(Dispatchers.IO) { MareaWebSearch.search(q) }
                        handler.post {
                            val i = messages.indexOfFirst { it.id == id }
                            if (i >= 0) {
                                val stepLines = hits.map { h -> h.title + "\n" + h.url }
                                messages[i] = messages[i].copy(
                                    steps = messages[i].steps.map { st ->
                                        if (st.title == "联网搜索" && st.subtitle.startsWith("搜「" + q + "」") && st.lines.isEmpty())
                                            st.copy(subtitle = "搜「" + q + "」· " + hits.size + " 条结果", lines = stepLines)
                                        else st
                                    }
                                )
                            }
                        }
                        val block = if (hits.isEmpty()) "（这次没搜到结果，直接回答或直说没查到，不要再输出 [SEARCH]）" else MareaWebSearch.formatForPrompt(hits)
                        sysPrompt = baseSystem + "\n\n【系统已替你联网，搜索「" + q + "」的结果】\n" + block +
                            "\n请据此直接回答；不要再输出 [SEARCH]；引用来源用 [LINK url=\"...\" title=\"...\"]。"
                        continue
                    }
                    finalContent = result.content
                    finalReasoning = result.reasoning
                    finalUsage = result.usageNote
                    break
                }
                val parsed = MareaChatArtifacts.parse(finalContent)
                val attachments = if (parsed.files.isEmpty()) emptyList() else withContext(Dispatchers.IO) { MareaChatArtifacts.saveFiles(appContext, parsed.files) }
                val i = messages.indexOfFirst { it.id == id }
                if (i >= 0) {
                    messages[i] = messages[i].copy(
                        text = parsed.text,
                        reasoning = finalReasoning,
                        usage = finalUsage,
                        attachments = attachments,
                        links = parsed.links
                    )
                }
                save(appContext)
                if (preferences.getBoolean("chat_sound", true) && !preferences.getBoolean("chat_dnd", false)) {
                    runCatching {
                        val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                        android.media.RingtoneManager.getRingtone(appContext, uri)?.play()
                    }
                }
                scope.launch { runCatching { MareaMemoryAuto.maybeArchive(appContext) } }
            } catch (ce: CancellationException) {
                streamFinished = true
                if (placeholderId == id) {
                    val i = messages.indexOfFirst { it.id == id }
                    if (i >= 0) {
                        val cur = messages[i].text
                        messages[i] = if (cur.isBlank()) messages[i].copy(text = "（已停止回复）", isError = true, interrupted = true)
                            else messages[i].copy(text = cur + "\n\n（已停止）", isError = true, interrupted = true)
                    }
                    save(appContext)
                }
            } catch (error: Exception) {
                streamFinished = true
                if (placeholderId == id) {
                    val reason = error.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                    val i = messages.indexOfFirst { it.id == id }
                    if (i >= 0) {
                        val partial = messages[i].text
                        messages[i] = messages[i].copy(
                            text = if (partial.isBlank()) "请求失败：" + reason else partial + "\n\n[中断] " + reason,
                            isError = true, interrupted = true
                        )
                    } else {
                        messages.add(ChatMessage(UUID.randomUUID().toString(), "请求失败：" + reason, false, isError = true))
                    }
                    save(appContext)
                }
            } finally {
                if (placeholderId == id) {
                    placeholderId = null
                    isSending = false
                    job = null
                }
            }
        }
    }

    fun deliverProactive(context: Context, text: String, at: Long = System.currentTimeMillis()) {
        val app = context.applicationContext
        val run = Runnable {
            ensureLoaded(app)
            messages.add(ChatMessage(UUID.randomUUID().toString(), text, false, at = at))
            save(app)
        }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) run.run()
        else android.os.Handler(android.os.Looper.getMainLooper()).post(run)
    }

    fun clear(context: Context) {
        stopFlag?.set(true)
        job?.cancel()
        placeholderId = null
        isSending = false
        job = null
        messages.clear()
        save(context)
    }

    fun interrupt(context: Context) {
        val id = placeholderId ?: return
        stopFlag?.set(true)
        job?.cancel()
        val i = messages.indexOfFirst { it.id == id }
        if (i >= 0) {
            val cur = messages[i].text
            messages[i] = if (cur.isBlank()) messages[i].copy(text = "（已停止回复）", isError = true, interrupted = true)
                else messages[i].copy(text = cur + "\n\n（已停止）", isError = true, interrupted = true)
        }
        placeholderId = null
        isSending = false
        job = null
        save(context)
    }
}

@Composable
private fun MareaQuoteBlock(quote: ChatQuote) {
    Row(
        Modifier.widthIn(max = 250.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x12000000))
    ) {
        Box(Modifier.width(2.dp).height(34.dp).background(Color(0x55000000)))
        Spacer(Modifier.width(6.dp))
        Column(Modifier.padding(end = 8.dp, top = 3.dp, bottom = 3.dp)) {
            Text(quote.name, fontSize = 10.sp, color = Color(0xFF8C8C8C), fontFamily = MareaSerif, maxLines = 1)
            Text(
                quote.text.replace("\n", " "),
                fontSize = 11.sp,
                color = Color(0xFF6A6A6A),
                fontFamily = MareaSerif,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MareaChatImages(uris: List<String>, onImageClick: (List<String>, Int) -> Unit) {
    if (uris.isEmpty()) return
    if (uris.size == 1) {
        MareaChatImage(uris[0]) { onImageClick(uris, 0) }
        return
    }
    val columns = if (uris.size == 2 || uris.size == 4) 2 else 3
    val cell = if (uris.size <= 4) 88.dp else 66.dp
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        var index = 0
        uris.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEach { uri ->
                    val mine = index++
                    MareaChatThumb(uri, Modifier.size(cell)) { onImageClick(uris, mine) }
                }
            }
        }
    }
}

@Composable
private fun MareaChatThumb(uri: String, modifier: Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, opts) }
            }.getOrNull()
        }
    }
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFF0F0F0)).clickable(onClick = onClick)) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun MareaSmallAction(label: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x14000000))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(label, fontSize = 11.sp, color = Color(0xFF4A4A4A), fontFamily = MareaSerif)
    }
}

@Composable
private fun MareaStepRow(step: ChatToolStep) {
    var open by remember(step) { mutableStateOf(false) }
    Column(
        Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x0F000000))
            .clickable { if (step.lines.isNotEmpty()) open = !open }
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(step.title, fontSize = 11.sp, color = Color(0xFF6E6E6E), fontFamily = MareaSerif)
            Spacer(Modifier.width(6.dp))
            Text(
                step.subtitle,
                fontSize = 11.sp,
                color = Color(0xFF8C8C8C),
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (step.lines.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                Text(if (open) "▴" else "▾", fontSize = 10.sp, color = Color(0xFF9A9A9A))
            }
        }
        if (open && step.lines.isNotEmpty()) {
            Column(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp)) {
                step.lines.forEach { line ->
                    Text(
                        line,
                        fontSize = 10.sp,
                        color = Color(0xFF7A7A7A),
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }
    }
}
