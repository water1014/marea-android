package com.marea.android.features.chat

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.MediaController
import android.widget.VideoView
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.glass.mareaGlass
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val DiaryInk = Color(0xFF202124)
private val DiaryMuted = Color(0xFF858A90)
private val DiaryLine = Color(0x33858A90)

data class MareaDiaryMedia(val id: String, val uri: String, val name: String, val mimeType: String)
data class MareaDiaryEntry(val id: String, val title: String, val body: String, val tag: String, val at: Long, val media: List<MareaDiaryMedia> = emptyList())

object MareaDiaryStore {
    private const val PREFS = "marea_diary"
    private const val KEY = "entries"
    val entries = mutableStateListOf<MareaDiaryEntry>()
    val tags = listOf("日常", "心情", "纪念", "灵感")
    private var loaded = false
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val parsed = runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    add(MareaDiaryEntry(item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        item.optString("title"), item.optString("body"), item.optString("tag").ifBlank { "日常" },
                        item.optLong("at", System.currentTimeMillis()),
                        buildList {
                            val files = item.optJSONArray("media") ?: item.optJSONArray("attachments") ?: JSONArray()
                            for (j in 0 until files.length()) {
                                val file = files.optJSONObject(j) ?: continue
                                add(MareaDiaryMedia(file.optString("id"), file.optString("uri"), file.optString("name"), file.optString("mimeType")))
                            }
                        }))
                }
            }
        }.getOrDefault(emptyList())
        entries.clear()
        entries.addAll(parsed.sortedByDescending { it.at })
    }
    private fun persist(context: Context) {
        val array = JSONArray()
        entries.forEach { array.put(JSONObject().put("id", it.id).put("title", it.title)
            .put("body", it.body).put("tag", it.tag).put("at", it.at)
            .put("media", JSONArray().apply { it.media.forEach { file -> put(JSONObject().put("id", file.id).put("uri", file.uri).put("name", file.name).put("mimeType", file.mimeType)) } })) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }
    fun save(context: Context, entry: MareaDiaryEntry) {
        load(context)
        val index = entries.indexOfFirst { it.id == entry.id }
        if (index >= 0) entries[index] = entry else entries.add(entry)
        val sorted = entries.sortedByDescending { it.at }
        entries.clear(); entries.addAll(sorted); persist(context)
    }
    fun remove(context: Context, id: String) { entries.removeAll { it.id == id }; persist(context) }

    val liked = mutableStateListOf<String>()
    val saved = mutableStateListOf<String>()
    private var marksLoaded = false
    fun loadMarks(context: Context) {
        if (marksLoaded) return
        marksLoaded = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        liked.clear(); saved.clear()
        runCatching { val a = JSONArray(p.getString("liked", "[]") ?: "[]"); for (i in 0 until a.length()) liked.add(a.optString(i)) }
        runCatching { val a = JSONArray(p.getString("saved", "[]") ?: "[]"); for (i in 0 until a.length()) saved.add(a.optString(i)) }
    }
    private fun persistMarks(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        p.putString("liked", JSONArray(liked.toList()).toString())
        p.putString("saved", JSONArray(saved.toList()).toString())
        p.apply()
    }
    fun toggleLiked(context: Context, id: String) {
        if (liked.contains(id)) liked.remove(id) else liked.add(id)
        persistMarks(context)
    }
    fun toggleSaved(context: Context, id: String) {
        if (saved.contains(id)) saved.remove(id) else saved.add(id)
        persistMarks(context)
    }
}

@Composable
fun MareaDiaryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaDiaryStore.load(context) }
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var tag by remember { mutableStateOf("全部") }
    var editing by remember { mutableStateOf<MareaDiaryEntry?>(null) }
    var page by remember { mutableStateOf("list") }
    var selectedEntry by remember { mutableStateOf<MareaDiaryEntry?>(null) }
    var selectedMedia by remember { mutableStateOf<MareaDiaryMedia?>(null) }
    var mediaReturnPage by remember { mutableStateOf("list") }
    LaunchedEffect(Unit) { MareaDiaryStore.loadMarks(context) }
    val liked = MareaDiaryStore.liked
    val saved = MareaDiaryStore.saved
    val all = MareaDiaryStore.entries
    val shown = all.filter { e -> (tag == "全部" || e.tag == tag) &&
        (query.isBlank() || e.title.contains(query.trim(), true) || e.body.contains(query.trim(), true)) }

    if (page == "list") {
        Column(Modifier.fillMaxSize().background(Color(0xFFF0F0EF))) {
            Row(
                Modifier.fillMaxWidth().height(62.dp).background(Color(0xFFF0F0EF)).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("‹", color = DiaryMuted, fontSize = 31.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(end = 22.dp))
                Spacer(Modifier.weight(1f))
                Text("日记", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 22.sp)
                Spacer(Modifier.weight(1f))
                Text(if (searchOpen) "取消" else "⌕", color = DiaryMuted, fontSize = if (searchOpen) 13.sp else 25.sp,
                    modifier = Modifier.clickable { searchOpen = !searchOpen; if (!searchOpen) query = "" }.padding(start = 16.dp))
                Text("＋", color = DiaryInk, fontSize = 25.sp,
                    modifier = Modifier.clickable { editing = null; page = "edit" }.padding(start = 17.dp))
            }
            if (searchOpen) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 7.dp)
                    .background(Color.White, RoundedCornerShape(5.dp)).padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                        textStyle = TextStyle(color = DiaryInk, fontSize = 14.sp),
                        decorationBox = { inner -> Box {
                            if (query.isEmpty()) Text("搜索日记", color = DiaryMuted, fontSize = 14.sp)
                            inner()
                        } })
                    if (query.isNotEmpty()) Text("清除", color = DiaryMuted, fontSize = 12.sp,
                        modifier = Modifier.clickable { query = "" })
                }
            }
            if (tag != "全部" || !searchOpen) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(17.dp)) {
                    (listOf("全部") + MareaDiaryStore.tags).forEach { name ->
                        Text(name, color = if (tag == name) DiaryInk else DiaryMuted, fontSize = 12.sp,
                            modifier = Modifier.clickable { tag = name }.padding(vertical = 5.dp))
                    }
                }
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 7.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (shown.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(top = 42.dp, bottom = 30.dp)
                            .background(Color.White).padding(horizontal = 18.dp, vertical = 26.dp)) {
                            Text(if (all.isEmpty()) "还没有日记" else "没有找到相关记录",
                                color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 20.sp)
                            Spacer(Modifier.height(9.dp))
                            Text(if (all.isEmpty()) "写下第一段想留下来的话。" else "换个关键词或分类试试。",
                                color = DiaryMuted, fontSize = 13.sp)
                            if (all.isEmpty()) {
                                Spacer(Modifier.height(17.dp))
                                Text("写一篇日记  ↗", color = DiaryInk, fontSize = 13.sp,
                                    modifier = Modifier.clickable { editing = null; page = "edit" })
                            }
                        }
                    }
                } else {
                    items(shown, key = { it.id }) { entry ->
                        DiaryFeedCard(
                            entry = entry,
                            isLiked = liked.contains(entry.id),
                            isSaved = saved.contains(entry.id),
                            floor = all.indexOf(entry) + 1,
                            onOpen = { selectedEntry = entry; page = "read" },
                            onLike = { MareaDiaryStore.toggleLiked(context, entry.id) },
                            onSave = { MareaDiaryStore.toggleSaved(context, entry.id) },
                            onEdit = { editing = entry; selectedEntry = entry; page = "edit" },
                            onMediaOpen = { mediaReturnPage = page; selectedMedia = it; page = "media" }
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().background(Color.White).padding(start = 15.dp, end = 13.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f).height(43.dp).border(1.dp, Color(0xFFD8D8D8), RoundedCornerShape(7.dp))
                    .clickable { editing = null; page = "edit" }.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart) {
                    Text("写下想留下的话……", color = DiaryMuted, fontSize = 13.sp)
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(43.dp).border(1.dp, Color(0xFFD8D8D8), RoundedCornerShape(7.dp))
                    .clickable { editing = null; page = "edit" }, contentAlignment = Alignment.Center) {
                    Text("➤", color = DiaryMuted, fontSize = 19.sp)
                }
            }
        }
    }
    if (page == "read" && selectedEntry != null) {
        DiaryReadScreen(selectedEntry!!, onBack = { page = "list" },
            onEdit = { editing = selectedEntry; page = "edit" },
            onDelete = { MareaDiaryStore.remove(context, selectedEntry!!.id); selectedEntry = null; page = "list" },
            onMediaOpen = { mediaReturnPage = page; selectedMedia = it; page = "media" })
    } else if (page == "edit") {
        DiaryEditorScreen(editing, onBack = { page = if (editing == null) "list" else "read" },
            onSave = { title, body, selectedTag, media ->
                val base = editing
                val savedEntry = MareaDiaryEntry(base?.id ?: UUID.randomUUID().toString(),
                    title, body, selectedTag, base?.at ?: System.currentTimeMillis(), media)
                MareaDiaryStore.save(context, savedEntry)
                selectedEntry = savedEntry; editing = savedEntry; page = "read"
            },
            onDelete = editing?.let { target -> {
                MareaDiaryStore.remove(context, target.id); editing = null; selectedEntry = null; page = "list"
            } })
    } else if (page == "media" && selectedMedia != null) {
        DiaryImageViewer(selectedMedia!!, onBack = { page = mediaReturnPage })
    }
}

@Composable
private fun DiaryFeedCard(
    entry: MareaDiaryEntry,
    isLiked: Boolean,
    isSaved: Boolean,
    floor: Int,
    onOpen: () -> Unit,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onMediaOpen: (MareaDiaryMedia) -> Unit
) {
    val date = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(entry.at))
    Column(Modifier.fillMaxWidth().background(Color.White).padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 0.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFE9E9E9)),
                contentAlignment = Alignment.Center) {
                Text("我", color = Color(0xFF555555), fontFamily = FontFamily.Serif, fontSize = 20.sp)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("我", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 17.sp)
                Text("@自己 · ${entry.tag}", color = Color(0xFFAAAAAA), fontSize = 11.sp)
            }
            Text(if (isLiked) "♥" else "♡", color = if (isLiked) Color(0xFF9A7777) else Color(0xFFB8B8B8),
                fontSize = 25.sp, modifier = Modifier.clickable(onClick = onLike).padding(horizontal = 4.dp))
        }
        Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(top = 13.dp, bottom = 13.dp)) {
            if (entry.title.isNotBlank()) {
                Text(entry.title, color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 19.sp,
                    lineHeight = 28.sp)
                Spacer(Modifier.height(5.dp))
            }
            Text(entry.body.ifBlank { " " }, color = Color(0xFF343434), fontSize = 17.sp,
                lineHeight = 27.sp)
        }
        if (entry.media.isNotEmpty()) {
            DiaryMediaGrid(entry.media, compact = true, onImageOpen = onMediaOpen)
            Spacer(Modifier.height(10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("◷  $date  ·  #$floor", color = Color(0xFFB0B0B0), fontSize = 11.sp,
                modifier = Modifier.clickable(onClick = onOpen))
        }
        Spacer(Modifier.height(13.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E5E5)))
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onLike), contentAlignment = Alignment.Center) {
                Text(if (isLiked) "♥ 已喜欢" else "♡ 喜欢", color = if (isLiked) Color(0xFF9A7777) else Color(0xFFAAAAAA), fontSize = 13.sp)
            }
            Box(Modifier.width(1.dp).height(25.dp).background(Color(0xFFE8E8E8)))
            Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onSave), contentAlignment = Alignment.Center) {
                Text(if (isSaved) "▣ 已收藏" else "⚐ 收藏", color = if (isSaved) DiaryInk else Color(0xFFAAAAAA), fontSize = 13.sp)
            }
            Box(Modifier.width(1.dp).height(25.dp).background(Color(0xFFE8E8E8)))
            Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onEdit), contentAlignment = Alignment.Center) {
                Text("✎ 编辑", color = Color(0xFFAAAAAA), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DiaryReadScreen(entry: MareaDiaryEntry, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, onMediaOpen: (MareaDiaryMedia) -> Unit) {
    val date = SimpleDateFormat("yyyy年 MM月 dd日 · EEEE", Locale.CHINESE).format(Date(entry.at))
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) { Text("‹  日记", color = DiaryInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onEdit) { Text("编辑", color = DiaryInk, fontSize = 13.sp) }
            TextButton(onClick = onDelete) { Text("删除", color = Color(0xFF9A5A55), fontSize = 13.sp) }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 24.dp, bottom = 48.dp)) {
            item {
                Text(date, color = DiaryMuted, fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(18.dp))
                Text(entry.title.ifBlank { "无标题" }, color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 29.sp, lineHeight = 38.sp)
                Spacer(Modifier.height(14.dp))
                Text(entry.tag, color = DiaryMuted, fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(26.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(DiaryLine))
                Spacer(Modifier.height(24.dp))
                Text(entry.body, color = DiaryInk, fontSize = 15.sp, lineHeight = 29.sp)
                if (entry.media.isNotEmpty()) {
                    Spacer(Modifier.height(28.dp))
                    DiaryMediaGrid(entry.media, onImageOpen = onMediaOpen)
                }
            }
        }
    }
}

@Composable
private fun DiaryEditorScreen(initial: MareaDiaryEntry?, onBack: () -> Unit,
    onSave: (String, String, String, List<MareaDiaryMedia>) -> Unit, onDelete: (() -> Unit)?) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var body by remember(initial?.id) { mutableStateOf(initial?.body ?: "") }
    var tag by remember(initial?.id) { mutableStateOf(initial?.tag ?: "日常") }
    val context = LocalContext.current
    val media = remember(initial?.id) { mutableStateListOf<MareaDiaryMedia>().apply { addAll(initial?.media ?: emptyList()) } }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(9)) { uris ->
        uris.take((9 - media.size).coerceAtLeast(0)).forEach { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = runCatching { context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } }.getOrNull() ?: "照片与视频"
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            if (media.none { it.uri == uri.toString() }) media.add(MareaDiaryMedia(UUID.randomUUID().toString(), uri.toString(), name, mime))
        }
    }
    val today = remember { SimpleDateFormat("yyyy年 MM月 dd日", Locale.CHINESE).format(Date()) }
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) { Text("‹  返回", color = DiaryInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            if (onDelete != null) TextButton(onClick = onDelete) { Text("删除", color = Color(0xFF9A5A55), fontSize = 13.sp) }
            TextButton(onClick = { if (title.isNotBlank() || body.isNotBlank() || media.isNotEmpty()) onSave(title.trim(), body.trim(), tag, media.toList()) }) {
                Text("完成", color = DiaryInk, fontSize = 14.sp)
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 20.dp, bottom = 42.dp)) {
            item {
                Text(if (initial == null) "NEW JOURNAL" else "EDIT JOURNAL", color = DiaryMuted, fontSize = 10.sp, letterSpacing = 2.4.sp)
                Spacer(Modifier.height(12.dp)); Text(today, color = DiaryMuted, fontSize = 12.sp)
                Spacer(Modifier.height(28.dp))
                BasicTextField(title, { title = it }, Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = DiaryInk, fontSize = 25.sp, fontFamily = FontFamily.Serif, lineHeight = 34.sp),
                    decorationBox = { inner -> Box { if (title.isEmpty()) Text("写下这一页的标题", color = DiaryMuted, fontSize = 25.sp, fontFamily = FontFamily.Serif); inner() } })
                Spacer(Modifier.height(18.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(DiaryLine))
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    MareaDiaryStore.tags.forEach { name ->
                        Column(Modifier.clickable { tag = name }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, color = if (tag == name) DiaryInk else DiaryMuted, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.width(if (tag == name) 18.dp else 0.dp).height(1.5.dp).background(DiaryInk, CircleShape))
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
                BasicTextField(body, { body = it }, Modifier.fillMaxWidth().heightIn(min = 220.dp),
                    textStyle = TextStyle(color = DiaryInk, fontSize = 15.sp, lineHeight = 29.sp),
                    decorationBox = { inner -> Box { if (body.isEmpty()) Text("把今天的心情、遇见的人，或不想忘记的瞬间写在这里……", color = DiaryMuted, fontSize = 14.sp, lineHeight = 27.sp); inner() } })
                Spacer(Modifier.height(28.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("添加到这篇日记", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 17.sp)
                    Spacer(Modifier.weight(1f))
                    Text("选择照片 / 视频  ＋", color = DiaryMuted, fontSize = 12.sp,
                        modifier = Modifier.clickable {
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }.padding(vertical = 8.dp))
                }
                if (media.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    DiaryMediaGrid(media, compact = true, onRemove = { item -> media.remove(item) })
                    Spacer(Modifier.height(8.dp))
                    Text("已选择 ${media.size}/9", color = DiaryMuted, fontSize = 11.sp)
                }

            }
        }
    }
}


@Composable
private fun DiaryImageViewer(media: MareaDiaryMedia, onBack: () -> Unit) {
    val context = LocalContext.current
    val isVideo = media.mimeType.startsWith("video/")
    var videoView by remember(media.uri) { mutableStateOf<VideoView?>(null) }
    DisposableEffect(media.uri) { onDispose { videoView?.stopPlayback() } }
    BackHandler(onBack = onBack)
    var scale by remember(media.uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(media.uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(media.uri) { mutableFloatStateOf(0f) }
    val gestureState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offsetX = if (scale > 1f) offsetX + panChange.x else 0f
        offsetY = if (scale > 1f) offsetY + panChange.y else 0f
    }
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, media.uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(media.uri)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val sample = maxOf(1, kotlin.math.ceil(maxOf(bounds.outWidth, bounds.outHeight) / 2400.0).toInt())
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = Color.White, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 20.dp))
            Spacer(Modifier.weight(1f))
            Text(if (isVideo) "视频" else if (scale > 1f) "双指缩放 · " + (scale * 100).toInt() + "%" else "照片", color = Color(0xFFBBBBBB), fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("重置", color = Color(0xFFBBBBBB), fontSize = 12.sp, modifier = Modifier.clickable { scale = 1f; offsetX = 0f; offsetY = 0f })
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (isVideo) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            videoView = this
                            setVideoURI(Uri.parse(media.uri))
                            setMediaController(MediaController(ctx))
                            setOnPreparedListener { player -> player.isLooping = false; start() }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
            } else if (bitmap != null) {
                Image(bitmap = bitmap!!, contentDescription = null,
                    modifier = Modifier.fillMaxWidth().graphicsLayer {
                        scaleX = scale; scaleY = scale; translationX = offsetX; translationY = offsetY
                    }.transformable(gestureState).pointerInput(media.uri) {
                        detectTapGestures(onDoubleTap = {
                            if (scale > 1f) {
                                scale = 1f; offsetX = 0f; offsetY = 0f
                            } else {
                                scale = 2.5f
                            }
                        })
                    }, contentScale = ContentScale.Fit)
            } else {
                Text("无法读取这张照片", color = Color(0xFFAAAAAA), fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun DiaryMediaGrid(
    media: List<MareaDiaryMedia>,
    compact: Boolean = false,
    onRemove: ((MareaDiaryMedia) -> Unit)? = null,
    onImageOpen: ((MareaDiaryMedia) -> Unit)? = null
) {
    val context = LocalContext.current
    val columns = when {
        media.size == 1 -> 1
        media.size == 2 -> 2
        else -> 3
    }
    val rows = media.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEach { rowFiles ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                rowFiles.forEach { file ->
                    val image = file.mimeType.startsWith("image/")
                    val video = file.mimeType.startsWith("video/")
                    val thumbnail by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, file.uri, file.mimeType) {
                        value = withContext(Dispatchers.IO) {
                            runCatching {
                                val uri = Uri.parse(file.uri)
                                if (image) {
                                    context.contentResolver.openInputStream(uri)?.use { stream ->
                                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                                    }
                                } else if (video) {
                                    val retriever = android.media.MediaMetadataRetriever()
                                    try {
                                        retriever.setDataSource(context, uri)
                                        retriever.getFrameAtTime(1_000_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.asImageBitmap()
                                    } finally {
                                        retriever.release()
                                    }
                                } else null
                            }.getOrNull()
                        }
                    }
                    val ratio = when {
                        media.size == 1 -> if (compact) 1.38f else 1.18f
                        else -> 1f
                    }
                    Box(
                        Modifier.weight(1f)
                            .aspectRatio(ratio)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFE9E9E8))
                            .clickable {
                                if ((image || video) && onImageOpen != null) {
                                    onImageOpen(file)
                                } else {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW)
                                            .setDataAndType(Uri.parse(file.uri), file.mimeType)
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        context.startActivity(intent)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumbnail != null) {
                            Image(thumbnail!!, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Text(if (video) "▶" else "▧", color = DiaryMuted, fontSize = 25.sp)
                        }
                        if (video) {
                            Box(
                                Modifier.align(Alignment.Center).size(34.dp)
                                    .background(Color(0x66000000), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("▶", color = Color.White, fontSize = 13.sp)
                            }
                        }
                        if (onRemove != null) {
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(5.dp).size(23.dp)
                                    .background(Color(0x99000000), CircleShape)
                                    .clickable { onRemove(file) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("×", color = Color.White, fontSize = 17.sp)
                            }
                        }
                    }
                }
                repeat(columns - rowFiles.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
