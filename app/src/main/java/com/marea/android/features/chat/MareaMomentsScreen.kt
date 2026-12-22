package com.marea.android.features.chat
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.glass.mareaGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MoInk = Color(0xFF1A1A1A)
private val MoMuted = Color(0xFF8C8C8C)
private val MoFaint = Color(0xFFBDBDBD)
private val MoLine = Color(0xFFEFEFEF)

@Composable
private fun rememberBitmap(context: Context, uri: String?): Bitmap? {
    val state = produceState<Bitmap?>(null, uri) {
        value = if (uri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
    }
    return state.value
}

@Composable
private fun MoAvatar(context: Context, uri: String?, name: String, size: Int) {
    val bitmap = rememberBitmap(context, uri)
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(Color(0xFFF0F0F0)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(
                name.trim().firstOrNull()?.uppercase() ?: "M",
                color = MoMuted,
                fontFamily = FontFamily.Serif,
                fontSize = (size * 0.38f).sp
            )
        }
    }
}

private fun moTime(at: Long): String {
    val now = System.currentTimeMillis()
    val day = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    return if (day.format(Date(now)) == day.format(Date(at))) {
        "今天 " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(at))
    } else {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(at))
    }
}

@Composable
fun MareaMomentsScreen(onBack: () -> Unit = {}, onOpenGallery: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaMomentsStore.load(context) }
    val profile = remember { context.getSharedPreferences("marea_profile", Context.MODE_PRIVATE) }
    val myName = profile.getString("left_name", null)?.ifBlank { "我" } ?: "我"
    val partnerName = profile.getString("right_name", null)?.ifBlank { "对方" } ?: "对方"
    val myAvatar = profile.getString("left_avatar", null)
    val partnerAvatar = profile.getString("right_avatar", null)
    var editingMoment by remember { mutableStateOf<Moment?>(null) }
    var viewerImage by remember { mutableStateOf<String?>(null) }

    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) } // 0 全部 1 置顶 2 带图
    var showComposer by remember { mutableStateOf(false) }
    var showBoard by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Moment?>(null) }
    var commentFor by remember { mutableStateOf<String?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    var commentAuthorPartner by remember { mutableStateOf(false) }
    var aiWriting by remember { mutableStateOf(false) }
    var lastAiWriteAt by remember { mutableStateOf(0L) }
    var aiHint by remember { mutableStateOf("") }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val all = MareaMomentsStore.items
    val shown = all.filter { moment ->
        (when (filter) {
            1 -> moment.pinned
            2 -> !moment.imageUri.isNullOrBlank()
            else -> true
        }) && (query.isBlank() || moment.text.contains(query.trim(), true))
    }
    val commentTotal = all.sumOf { it.comments.size }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MoCircleButton { onBack() }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                if (aiWriting) return@TextButton
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastAiWriteAt < 30000L) {
                    aiHint = "刚写过一条，过 " + ((30000L - (nowMs - lastAiWriteAt)) / 1000 + 1) + " 秒再让他写。"
                    return@TextButton
                }
                val cfg = MareaApi.load(context)
                if (!cfg.isReady) {
                    aiHint = "先在模型页接好 API，他才能自己写。"
                    return@TextButton
                }
                aiWriting = true
                aiHint = ""
                scope.launch {
                    try {
                        val recent = all.take(3).joinToString(" / ") { it.text.take(30) }
                        val prompt = MareaApi.systemPromptWithMemory(context) +
                            "\n\n你现在要在双人空间里发一条动态。只输出正文：1 到 3 句中文口语，像你自己在说话，不要引号、不要解释、不要标题、不要表情符号。"
                        val ask = "写一条此刻的动态。" + if (recent.isNotBlank()) "最近发生的事：$recent" else ""
                        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            MareaApi.stream(cfg, prompt, listOf(MareaApiMessage(true, ask)), context) { _, _ -> }
                        }
                        val text = result.content.trim().trim('"')
                        if (text.isNotBlank()) {
                            MareaMomentsStore.publish(context, text, null, "partner")
                            lastAiWriteAt = System.currentTimeMillis()
                        }
                        else aiHint = "他没写出内容，再点一次。"
                    } catch (error: Exception) {
                        aiHint = "写失败了：" + (error.message ?: "网络问题")
                    }
                    aiWriting = false
                }
            }) { Text(if (aiWriting) "他在写…" else "让他写", color = MoInk, fontSize = 13.sp) }
            MoCircleButton(Icons.Outlined.Search) { showSearch = !showSearch; if (!showSearch) query = "" }
            Spacer(Modifier.width(10.dp))
            MoCircleButton(Icons.Outlined.Add) { editingMoment = null; showComposer = true }
        }

        if (aiHint.isNotBlank()) {
            Text(aiHint, color = MoMuted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 40.dp)
        ) {
            item {
                if (showSearch) {
                    OutlinedTextField(
                        query,
                        { query = it },
                        Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("搜索动态", fontSize = 13.sp) },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MoAvatar(context, myAvatar, myName, 62)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(myName, color = MoInk, fontSize = 22.sp, fontFamily = FontFamily.Serif)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "共 ${all.size} 条动态 · 评论 $commentTotal 条",
                            color = MoMuted,
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MoQuick(Icons.Outlined.ChatBubbleOutline, "全部", filter == 0) { filter = 0 }
                    MoQuick(Icons.Outlined.Star, "置顶", filter == 1) { filter = 1 }
                    MoQuick(Icons.Outlined.Image, "带图", filter == 2) { filter = 2 }
                    MoQuick(Icons.Outlined.Email, "留言板", false) { showBoard = true }
                    MoQuick(Icons.Outlined.Image, "相册", false) { onOpenGallery() }
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth().height(52.dp)
                        .mareaGlass(RoundedCornerShape(18.dp))
                        .clickable { editingMoment = null; showComposer = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("分享新鲜事…", color = MoFaint, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.Image, contentDescription = "发图片", tint = MoMuted)
                }
                Spacer(Modifier.height(20.dp))
            }

            if (shown.isEmpty()) {
                item {
                    Text(
                        if (all.isEmpty()) "还没有动态。\n点上面那条，写第一句。" else "没有符合条件的动态。",
                        color = MoMuted,
                        fontSize = 13.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp)
                    )
                }
            }

            items(shown, key = { it.id }) { moment ->
                Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val isPartner = moment.author == "partner"
                        MoAvatar(context, if (isPartner) partnerAvatar else myAvatar, if (isPartner) partnerName else myName, 42)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (isPartner) partnerName else myName, color = MoInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            if (moment.pinned) {
                                Text("置顶", color = MoMuted, fontSize = 10.sp)
                            }
                        }
                        Text(moTime(moment.at), color = MoFaint, fontSize = 11.sp)
                        TextButton(onClick = { menuFor = moment }, contentPadding = PaddingValues(0.dp)) {
                            Text("⋯", color = MoMuted, fontSize = 15.sp)
                        }
                    }
                    if (moment.text.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(moment.text, color = MoInk, fontSize = 15.sp, lineHeight = 24.sp)
                    }
                    if (!moment.imageUri.isNullOrBlank()) {
                        val bitmap = rememberBitmap(context, moment.imageUri)
                        if (bitmap != null) {
                            Spacer(Modifier.height(10.dp))
                            Image(
                                bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp).clip(RoundedCornerShape(14.dp))
                                    .clickable { viewerImage = moment.imageUri },
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MAREA", color = MoFaint, fontSize = 9.sp, letterSpacing = 1.4.sp)
                        Spacer(Modifier.weight(1f))
                        MoAction(Icons.Outlined.ThumbUp, if (moment.likes > 0) "${moment.likes}" else "", moment.liked) {
                            MareaMomentsStore.toggleLike(context, moment.id)
                        }
                        Spacer(Modifier.width(18.dp))
                        MoAction(Icons.Outlined.ChatBubbleOutline, if (moment.comments.isNotEmpty()) "${moment.comments.size}" else "", commentFor == moment.id) {
                            commentFor = if (commentFor == moment.id) null else moment.id
                        }
                        Spacer(Modifier.width(18.dp))
                        MoAction(Icons.Outlined.Share, "", false) {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, moment.text)
                                }
                                context.startActivity(Intent.createChooser(intent, "分享这条动态"))
                            }
                        }
                    }
                    if (moment.comments.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(Color(0x66F4F4F4)).padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            moment.comments.forEach { comment ->
                                Text(
                                    comment.author + "：" + comment.text,
                                    color = Color(0xFF4A4A4A),
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.fillMaxWidth().combinedClickable(
                                        onClick = {},
                                        onLongClick = { MareaMomentsStore.removeComment(context, moment.id, comment.id) }
                                    ).padding(vertical = 3.dp)
                                )
                            }
                        }
                    }
                    if (commentFor == moment.id) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (commentAuthorPartner) partnerName else myName,
                                color = MoMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.clickable { commentAuthorPartner = !commentAuthorPartner }
                            )
                            Spacer(Modifier.width(8.dp))
                            BasicTextField(
                                commentDraft,
                                { commentDraft = it },
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFF2F2F2)).padding(horizontal = 12.dp, vertical = 9.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(color = MoInk, fontSize = 13.sp),
                                decorationBox = { inner ->
                                    if (commentDraft.isEmpty()) Text("说点什么…", color = MoFaint, fontSize = 13.sp)
                                    inner()
                                }
                            )
                            Spacer(Modifier.width(6.dp))
                            TextButton(onClick = {
                                if (commentDraft.isNotBlank()) {
                                    MareaMomentsStore.comment(
                                        context,
                                        moment.id,
                                        if (commentAuthorPartner) partnerName else myName,
                                        commentDraft.trim()
                                    )
                                    commentDraft = ""
                                }
                            }) { Text("发送", color = MoInk, fontSize = 13.sp) }
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(MoLine))
            }
        }
    }

    viewerImage?.let { uri ->
        val uris = shown.mapNotNull { it.imageUri }.ifEmpty { listOf(uri) }
        MomentPhotoViewer(uris, uri) { viewerImage = null }
    }

    if (showComposer) {
        MomentComposer(
            initial = editingMoment,
            myName = myName,
            partnerName = partnerName,
            onDismiss = { showComposer = false; editingMoment = null },
            onPublish = { text, image, author ->
                val target = editingMoment
                if (target == null) MareaMomentsStore.publish(context, text, image, author)
                else MareaMomentsStore.update(context, target.id, text, image, author)
                showComposer = false
                editingMoment = null
            }
        )
    }

    menuFor?.let { moment ->
        AlertDialog(
            onDismissRequest = { menuFor = null },
            title = { Text("这条动态", color = MoInk, fontFamily = FontFamily.Serif) },
            text = { Text(if (moment.pinned) "已置顶" else "未置顶", color = MoMuted, fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    MareaMomentsStore.togglePin(context, moment.id)
                    menuFor = null
                }) { Text(if (moment.pinned) "取消置顶" else "置顶", color = MoInk) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        editingMoment = moment
                        showComposer = true
                        menuFor = null
                    }) { Text("编辑", color = MoInk) }
                    TextButton(onClick = {
                        MareaMomentsStore.remove(context, moment.id)
                        menuFor = null
                    }) { Text("删除", color = Color(0xFFB3392B)) }
                    TextButton(onClick = { menuFor = null }) { Text("取消", color = MoMuted) }
                }
            },
            containerColor = Color.White
        )
    }

    if (showBoard) {
        val board = all.flatMap { moment -> moment.comments.map { it to moment.text.take(24) } }
            .sortedByDescending { it.first.at }
        AlertDialog(
            onDismissRequest = { showBoard = false },
            title = { Text("留言板", color = MoInk, fontFamily = FontFamily.Serif) },
            text = {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                    if (board.isEmpty()) {
                        item { Text("还没有留言。点动态下面的评论图标就能写。", color = MoMuted, fontSize = 13.sp) }
                    }
                    items(board) { (comment, source) ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(comment.author + "：" + comment.text, color = MoInk, fontSize = 13.sp, lineHeight = 19.sp)
                            Text(moTime(comment.at) + " · 来自「" + source + "」", color = MoFaint, fontSize = 10.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBoard = false }) { Text("关闭", color = MoInk) } },
            containerColor = Color.White
        )
    }
}

@Composable
private fun MoCircleButton(icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFF1F1F1)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (icon == null) Text("‹", color = MoInk, fontSize = 22.sp)
        else Icon(icon, contentDescription = null, tint = MoInk, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun MoQuick(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(58.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = if (active) MoInk else Color(0xFF5A5A5A), modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, color = if (active) MoInk else MoMuted, fontSize = 10.sp)
    }
}

@Composable
private fun MoAction(icon: androidx.compose.ui.graphics.vector.ImageVector, count: String, active: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (active) MoInk else Color(0xFF6A6A6A), modifier = Modifier.size(18.dp))
        if (count.isNotBlank()) {
            Spacer(Modifier.width(4.dp))
            Text(count, color = MoMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MomentComposer(initial: Moment?, myName: String, partnerName: String, onDismiss: () -> Unit, onPublish: (String, String?, String) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var image by remember { mutableStateOf<String?>(initial?.imageUri) }
    var author by remember { mutableStateOf(initial?.author ?: "me") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            image = uri.toString()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新动态" else "编辑动态", color = MoInk, fontFamily = FontFamily.Serif) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    text,
                    { text = it },
                    Modifier.fillMaxWidth().heightIn(min = 110.dp),
                    placeholder = { Text("分享新鲜事…") },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("me" to myName, "partner" to partnerName).forEach { (key, label) ->
                        val active = author == key
                        Box(
                            Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoInk else Color(0xFFF2F2F2))
                                .clickable { author = key },
                            contentAlignment = Alignment.Center
                        ) { Text(label, color = if (active) Color.White else MoInk, fontSize = 12.sp) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { picker.launch(arrayOf("image/*")) }) {
                        Text(if (image == null) "添加图片" else "换一张", color = MoInk, fontSize = 13.sp)
                    }
                    if (image != null) {
                        val bitmap = rememberBitmap(context, image)
                        if (bitmap != null) {
                            Image(
                                bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        TextButton(onClick = { image = null }) { Text("移除", color = MoMuted, fontSize = 12.sp) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank() || image != null) onPublish(text.trim(), image, author) }
            ) { Text(if (initial == null) "发布" else "保存", color = MoInk) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = MoMuted) } },
        containerColor = Color.White
    )
}
@Composable
private fun MomentPhotoViewer(uris: List<String>, startUri: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val start = uris.indexOfFirst { it == startUri }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = start) { uris.size }
    var chrome by remember { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), userScrollEnabled = !zoomed) { pageIndex ->
                val uri = uris.getOrNull(pageIndex)
                if (uri != null) {
                    MomentZoomPage(uri, onTap = { chrome = !chrome }, onZoom = { zoomed = it })
                }
            }
            if (chrome) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) { Text("‹", color = Color.White, fontSize = 24.sp) }
                    Spacer(Modifier.weight(1f))
                    if (uris.size > 1) Text("${pager.currentPage + 1} / ${uris.size}", color = Color.White, fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.size(36.dp))
                }
            }
        }
    }
}
@Composable
private fun MomentZoomPage(uri: String, onTap: () -> Unit, onZoom: (Boolean) -> Unit) {
    val context = LocalContext.current
    val bitmap = rememberBitmap(context, uri)
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(uri) { mutableFloatStateOf(0f) }
    LaunchedEffect(scale) { onZoom(scale > 1f) }
    val gesture = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offsetX = if (scale > 1f) offsetX + panChange.x else 0f
        offsetY = if (scale > 1f) offsetY + panChange.y else 0f
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale; scaleY = scale; translationX = offsetX; translationY = offsetY
                }.then(if (scale > 1f) Modifier.transformable(gesture) else Modifier).pointerInput(uri, scale) {
                    detectTapGestures(
                        onTap = { onTap() },
                        onDoubleTap = { if (scale > 1f) { scale = 1f; offsetX = 0f; offsetY = 0f } else scale = 2.5f }
                    )
                },
                contentScale = ContentScale.Fit
            )
        }
    }
}
