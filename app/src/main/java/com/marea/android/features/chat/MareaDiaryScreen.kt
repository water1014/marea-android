package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.glass.mareaGlass
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val DiaryInk = Color(0xFF1A1A1A)
private val DiaryMuted = Color(0xFF8C8C8C)
private val DiaryFaint = Color(0xFFBDBDBD)

data class MareaDiaryEntry(
    val id: String,
    val title: String,
    val body: String,
    val tag: String,
    val at: Long
)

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
                    add(MareaDiaryEntry(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = item.optString("title"),
                        body = item.optString("body"),
                        tag = item.optString("tag").ifBlank { "日常" },
                        at = item.optLong("at", System.currentTimeMillis())
                    ))
                }
            }
        }.getOrDefault(emptyList())
        entries.clear()
        entries.addAll(parsed.sortedByDescending { it.at })
    }

    private fun persist(context: Context) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject()
                .put("id", entry.id)
                .put("title", entry.title)
                .put("body", entry.body)
                .put("tag", entry.tag)
                .put("at", entry.at))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun save(context: Context, entry: MareaDiaryEntry) {
        load(context)
        val index = entries.indexOfFirst { it.id == entry.id }
        if (index >= 0) entries[index] = entry else entries.add(entry)
        val sorted = entries.sortedByDescending { it.at }
        entries.clear()
        entries.addAll(sorted)
        persist(context)
    }

    fun remove(context: Context, id: String) {
        entries.removeAll { it.id == id }
        persist(context)
    }
}

@Composable
fun MareaDiaryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaDiaryStore.load(context) }
    var query by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("全部") }
    var editing by remember { mutableStateOf<MareaDiaryEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val all = MareaDiaryStore.entries
    val shown = all.filter { entry ->
        (tag == "全部" || entry.tag == tag) &&
            (query.isBlank() || entry.title.contains(query.trim(), true) || entry.body.contains(query.trim(), true))
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = DiaryInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("日记", color = DiaryInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { editing = null; showEditor = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("＋ 新增", color = DiaryInk, fontSize = 14.sp)
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            OutlinedTextField(
                query,
                { query = it },
                Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("搜索日记", fontSize = 13.sp) },
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                (listOf("全部") + MareaDiaryStore.tags).forEach { name ->
                    val active = tag == name
                    Box(
                        Modifier.padding(end = 8.dp).height(32.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) DiaryInk else Color(0xFFF2F2F2))
                            .clickable { tag = name }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(name, color = if (active) Color.White else DiaryInk, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (all.isEmpty()) "还没有日记。\n点右上角 ＋ 写下今天。" else "没有符合条件的日记。",
                    color = DiaryMuted,
                    fontSize = 13.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shown, key = { it.id }) { entry ->
                    Column(
                        Modifier.fillMaxWidth()
                            .mareaGlass(RoundedCornerShape(18.dp))
                            .clickable { editing = entry; showEditor = true }
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.title.ifBlank { "（无标题）" }, color = DiaryInk, fontSize = 15.sp,
                                fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f), maxLines = 1)
                            Text(entry.tag, color = DiaryMuted, fontSize = 10.sp)
                        }
                        if (entry.body.isNotBlank()) {
                            Spacer(Modifier.height(7.dp))
                            Text(entry.body, color = Color(0xFF555555), fontSize = 12.5.sp, lineHeight = 19.sp, maxLines = 4)
                        }
                        Spacer(Modifier.height(9.dp))
                        Text(SimpleDateFormat("yyyy年MM月dd日 · HH:mm", Locale.getDefault()).format(Date(entry.at)),
                            color = DiaryFaint, fontSize = 10.sp)
                    }
                }
            }
        }
    }

    if (showEditor) {
        DiaryEditorDialog(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { title, body, selectedTag ->
                val base = editing
                MareaDiaryStore.save(context, MareaDiaryEntry(
                    id = base?.id ?: UUID.randomUUID().toString(),
                    title = title,
                    body = body,
                    tag = selectedTag,
                    at = System.currentTimeMillis()
                ))
                showEditor = false
            },
            onDelete = editing?.let { target ->
                { MareaDiaryStore.remove(context, target.id); showEditor = false }
            }
        )
    }
}

@Composable
private fun DiaryEditorDialog(
    initial: MareaDiaryEntry?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var body by remember(initial?.id) { mutableStateOf(initial?.body ?: "") }
    var tag by remember(initial?.id) { mutableStateOf(initial?.tag ?: "日常") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新建日记" else "编辑日记", color = DiaryInk, fontFamily = FontFamily.Serif) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("标题") }, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth().heightIn(min = 128.dp),
                    placeholder = { Text("写下此刻…") }, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MareaDiaryStore.tags.forEach { name ->
                        val active = tag == name
                        Box(Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (active) DiaryInk else Color(0xFFF2F2F2))
                            .clickable { tag = name }, contentAlignment = Alignment.Center) {
                            Text(name, color = if (active) Color.White else DiaryInk, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank() || body.isNotBlank()) onSave(title.trim(), body.trim(), tag) }) {
                Text("保存", color = DiaryInk)
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("删除", color = Color(0xFFB3392B)) }
                TextButton(onClick = onDismiss) { Text("取消", color = DiaryMuted) }
            }
        },
        containerColor = Color.White
    )
}
