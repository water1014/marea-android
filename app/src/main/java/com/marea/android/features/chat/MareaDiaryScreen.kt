package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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

data class MareaDiaryEntry(val id: String, val title: String, val body: String, val tag: String, val at: Long)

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
                        item.optLong("at", System.currentTimeMillis())))
                }
            }
        }.getOrDefault(emptyList())
        entries.clear()
        entries.addAll(parsed.sortedByDescending { it.at })
    }
    private fun persist(context: Context) {
        val array = JSONArray()
        entries.forEach { array.put(JSONObject().put("id", it.id).put("title", it.title)
            .put("body", it.body).put("tag", it.tag).put("at", it.at)) }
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
}

@Composable
fun MareaDiaryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaDiaryStore.load(context) }
    var query by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("全部") }
    var editing by remember { mutableStateOf<MareaDiaryEntry?>(null) }
    var page by remember { mutableStateOf("list") }
    var selectedEntry by remember { mutableStateOf<MareaDiaryEntry?>(null) }
    val all = MareaDiaryStore.entries
    val shown = all.filter { e -> (tag == "全部" || e.tag == tag) &&
        (query.isBlank() || e.title.contains(query.trim(), true) || e.body.contains(query.trim(), true)) }
    val today = remember { Date() }
    val month = remember { SimpleDateFormat("MMMM", Locale.ENGLISH).format(today).uppercase(Locale.ENGLISH) }
    val day = remember { SimpleDateFormat("dd", Locale.getDefault()).format(today) }

    if (page == "list") Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) { Text("‹  返回", color = DiaryInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            Text("DIARY", color = DiaryMuted, fontFamily = FontFamily.Serif, fontSize = 13.sp, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { editing = null; page = "edit" }, contentPadding = PaddingValues(4.dp)) {
                Text("＋", color = DiaryInk, fontSize = 22.sp)
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 42.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            item {
                Column(Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(22.dp)).padding(20.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            Text("MY JOURNAL", color = DiaryMuted, fontSize = 10.sp, letterSpacing = 2.5.sp)
                            Spacer(Modifier.height(7.dp))
                            Text("日常的切片", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 27.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(month, color = DiaryMuted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                            Text(day, color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 34.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(DiaryLine))
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("已收藏的时刻", color = DiaryMuted, fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text(all.size.toString() + " 篇记录", color = DiaryMuted, fontSize = 11.sp)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = .30f))
                    .border(1.dp, Color.White.copy(alpha = .65f), RoundedCornerShape(16.dp)).padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("⌕", color = DiaryMuted, fontSize = 20.sp); Spacer(Modifier.width(10.dp))
                    BasicTextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                        textStyle = TextStyle(color = DiaryInk, fontSize = 13.sp),
                        decorationBox = { inner -> Box { if (query.isEmpty()) Text("搜索某个日期或片段", color = DiaryMuted, fontSize = 13.sp); inner() } })
                }
            }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    (listOf("全部") + MareaDiaryStore.tags).forEach { name ->
                        val active = tag == name
                        Column(Modifier.clickable { tag = name }.padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, color = if (active) DiaryInk else DiaryMuted, fontSize = 13.sp)
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.width(if (active) 18.dp else 0.dp).height(2.dp).clip(CircleShape).background(DiaryInk))
                        }
                    }
                }
            }
            if (shown.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 24.dp).mareaGlass(RoundedCornerShape(20.dp))
                    .padding(horizontal = 22.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✳", color = DiaryMuted, fontSize = 24.sp); Spacer(Modifier.height(12.dp))
                    Text(if (all.isEmpty()) "留一页给今天" else "没有找到这段记录", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 19.sp)
                    Spacer(Modifier.height(7.dp))
                    Text(if (all.isEmpty()) "把想记住的事，轻轻写下来。" else "试试其他关键词或分类", color = DiaryMuted, fontSize = 12.sp)
                    if (all.isEmpty()) { Spacer(Modifier.height(16.dp)); Text("开始记录  ↗", color = DiaryInk, fontSize = 13.sp,
                        modifier = Modifier.clickable { editing = null; page = "edit" }) }
                }
            } else items(shown, key = { it.id }) { entry ->
                DiaryPage(entry) { selectedEntry = entry; page = "read" }
            }
        }
    }
    if (page == "read" && selectedEntry != null) {
        DiaryReadScreen(selectedEntry!!, onBack = { page = "list" },
            onEdit = { editing = selectedEntry; page = "edit" },
            onDelete = { MareaDiaryStore.remove(context, selectedEntry!!.id); selectedEntry = null; page = "list" })
    } else if (page == "edit") {
        DiaryEditorScreen(editing, onBack = { page = if (editing == null) "list" else "read" },
            onSave = { title, body, selectedTag ->
                val base = editing
                val saved = MareaDiaryEntry(base?.id ?: UUID.randomUUID().toString(),
                    title, body, selectedTag, base?.at ?: System.currentTimeMillis())
                MareaDiaryStore.save(context, saved)
                selectedEntry = saved; editing = saved; page = "read"
            },
            onDelete = editing?.let { target -> {
                MareaDiaryStore.remove(context, target.id); editing = null; selectedEntry = null; page = "list"
            } })
    }
}

@Composable
private fun DiaryPage(entry: MareaDiaryEntry, onClick: () -> Unit) {
    val date = Date(entry.at)
    val day = SimpleDateFormat("dd", Locale.getDefault()).format(date)
    val month = SimpleDateFormat("yyyy · MM", Locale.getDefault()).format(date)
    Column(Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(day, color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 27.sp)
                Text(month, color = DiaryMuted, fontSize = 9.sp)
            }
            Spacer(Modifier.width(14.dp)); Box(Modifier.width(1.dp).height(38.dp).background(DiaryLine)); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.title.ifBlank { "无标题" }, color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 17.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp)); Text(entry.tag, color = DiaryMuted, fontSize = 10.sp, letterSpacing = 1.sp)
            }
            Text("↗", color = DiaryMuted, fontSize = 15.sp)
        }
        if (entry.body.isNotBlank()) {
            Spacer(Modifier.height(13.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(DiaryLine)); Spacer(Modifier.height(10.dp))
            Text(entry.body, color = Color(0xFF555B61), fontSize = 12.5.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}


@Composable
private fun DiaryReadScreen(entry: MareaDiaryEntry, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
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
            }
        }
    }
}

@Composable
private fun DiaryEditorScreen(initial: MareaDiaryEntry?, onBack: () -> Unit,
    onSave: (String, String, String) -> Unit, onDelete: (() -> Unit)?) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var body by remember(initial?.id) { mutableStateOf(initial?.body ?: "") }
    var tag by remember(initial?.id) { mutableStateOf(initial?.tag ?: "日常") }
    val today = remember { SimpleDateFormat("yyyy年 MM月 dd日", Locale.CHINESE).format(Date()) }
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) { Text("‹  返回", color = DiaryInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            if (onDelete != null) TextButton(onClick = onDelete) { Text("删除", color = Color(0xFF9A5A55), fontSize = 13.sp) }
            TextButton(onClick = { if (title.isNotBlank() || body.isNotBlank()) onSave(title.trim(), body.trim(), tag) }) {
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
                BasicTextField(body, { body = it }, Modifier.fillMaxWidth().heightIn(min = 300.dp),
                    textStyle = TextStyle(color = DiaryInk, fontSize = 15.sp, lineHeight = 29.sp),
                    decorationBox = { inner -> Box { if (body.isEmpty()) Text("把今天的心情、遇见的人，或不想忘记的瞬间写在这里……", color = DiaryMuted, fontSize = 14.sp, lineHeight = 27.sp); inner() } })
            }
        }
    }
}
