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
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) { Text("‹  返回", color = DiaryInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { editing = null; page = "edit" }, contentPadding = PaddingValues(4.dp)) {
                Text("＋", color = DiaryInk, fontSize = 23.sp)
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 2.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(25.dp)
        ) {
            item {
                Column(Modifier.fillMaxWidth()) {
                    Text("PERSONAL JOURNAL", color = DiaryMuted, fontSize = 9.sp, letterSpacing = 2.8.sp)
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("日记", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 34.sp, lineHeight = 42.sp)
                        Spacer(Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(month, color = DiaryMuted, fontSize = 10.sp, letterSpacing = 1.8.sp)
                            Text(day, color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 29.sp, lineHeight = 32.sp)
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(DiaryLine))
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(SimpleDateFormat("yyyy年 M月 d日 · EEEE", Locale.CHINESE).format(today), color = DiaryMuted, fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text("${all.size} 篇记录", color = DiaryMuted, fontSize = 11.sp)
                    }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(22.dp)).padding(horizontal = 20.dp, vertical = 19.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("TODAY", color = DiaryMuted, fontSize = 9.sp, letterSpacing = 2.2.sp)
                        Spacer(Modifier.weight(1f))
                        Text("留给自己的时间", color = DiaryMuted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("今天有什么，想留下来？", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 21.sp, lineHeight = 29.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("不必完整，也不必特别。", color = DiaryMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("写下今天", color = DiaryInk, fontSize = 13.sp,
                            modifier = Modifier.clickable { editing = null; page = "edit" }.padding(vertical = 7.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("↗", color = DiaryMuted, fontSize = 14.sp,
                            modifier = Modifier.clickable { editing = null; page = "edit" })
                        Spacer(Modifier.weight(1f))
                        Text("✳", color = DiaryMuted, fontSize = 21.sp)
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("THE COLLECTION", color = DiaryMuted, fontSize = 9.sp, letterSpacing = 2.1.sp)
                        Spacer(Modifier.height(5.dp))
                        Text("生活的片段", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 22.sp)
                    }
                    Text("按时间记录", color = DiaryMuted, fontSize = 10.sp)
                }
            }
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .36f))
                    .border(1.dp, Color.White.copy(alpha = .72f), RoundedCornerShape(13.dp)).padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("⌕", color = DiaryMuted, fontSize = 19.sp)
                    Spacer(Modifier.width(9.dp))
                    BasicTextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                        textStyle = TextStyle(color = DiaryInk, fontSize = 12.sp),
                        decorationBox = { inner -> Box {
                            if (query.isEmpty()) Text("搜索标题或日记内容", color = DiaryMuted, fontSize = 12.sp)
                            inner()
                        } })
                    if (query.isNotEmpty()) Text("清除", color = DiaryMuted, fontSize = 11.sp,
                        modifier = Modifier.clickable { query = "" }.padding(start = 8.dp))
                }
            }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(19.dp)) {
                    (listOf("全部") + MareaDiaryStore.tags).forEach { name ->
                        val active = tag == name
                        Column(Modifier.clickable { tag = name }.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, color = if (active) DiaryInk else DiaryMuted, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.width(if (active) 17.dp else 0.dp).height(1.5.dp).clip(CircleShape).background(DiaryInk))
                        }
                    }
                }
            }
            if (shown.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp), horizontalAlignment = Alignment.Start) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(DiaryLine))
                    Spacer(Modifier.height(24.dp))
                    Text(if (all.isEmpty()) "第一页，留给今天。" else "暂时没有找到这段记录", color = DiaryInk,
                        fontFamily = FontFamily.Serif, fontSize = 20.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(if (all.isEmpty()) "把想记住的事，慢慢写下来。" else "试试其他关键词或分类。", color = DiaryMuted, fontSize = 12.sp)
                    if (all.isEmpty()) {
                        Spacer(Modifier.height(17.dp))
                        Text("开始写日记  ↗", color = DiaryInk, fontSize = 12.sp,
                            modifier = Modifier.clickable { editing = null; page = "edit" })
                    }
                }
            } else {
                items(shown, key = { it.id }) { entry ->
                    DiaryPage(entry) { selectedEntry = entry; page = "read" }
                }
            }
            if (all.isNotEmpty()) item {
                val thisMonthCount = all.count {
                    SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date(it.at)) ==
                        SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(today)
                }
                Column(Modifier.fillMaxWidth().padding(top = 3.dp)) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(DiaryLine))
                    Spacer(Modifier.height(15.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("THIS MONTH", color = DiaryMuted, fontSize = 9.sp, letterSpacing = 2.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(SimpleDateFormat("yyyy · MM", Locale.getDefault()).format(today),
                                color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
                        }
                        Text("$thisMonthCount 篇", color = DiaryMuted, fontSize = 11.sp)
                    }
                }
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
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.width(54.dp), horizontalAlignment = Alignment.Start) {
                Text(day, color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 27.sp, lineHeight = 30.sp)
                Spacer(Modifier.height(3.dp))
                Text(month, color = DiaryMuted, fontSize = 9.sp)
            }
            Box(Modifier.width(1.dp).height(62.dp).background(DiaryLine))
            Spacer(Modifier.width(15.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.tag, color = DiaryMuted, fontSize = 9.sp, letterSpacing = 1.1.sp)
                    Spacer(Modifier.weight(1f))
                    Text("↗", color = DiaryMuted, fontSize = 13.sp)
                }
                Spacer(Modifier.height(7.dp))
                Text(entry.title.ifBlank { "无标题" }, color = DiaryInk, fontFamily = FontFamily.Serif,
                    fontSize = 18.sp, lineHeight = 25.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (entry.body.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(entry.body, color = Color(0xFF62676C), fontSize = 12.sp, lineHeight = 20.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(17.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(DiaryLine))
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
