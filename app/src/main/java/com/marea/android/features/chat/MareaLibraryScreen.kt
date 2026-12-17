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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.glass.mareaGlass
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val LibraryInk = Color(0xFF1A1A1A)
private val LibraryMuted = Color(0xFF8C8C8C)

data class MareaLibraryEntry(
    val id: String,
    val title: String,
    val content: String,
    val category: String,
    val enabled: Boolean,
    val at: Long
)

object MareaLibraryStore {
    private const val PREFS = "marea_library"
    private const val KEY = "entries"
    val entries = mutableStateListOf<MareaLibraryEntry>()
    val categories = listOf("世界书", "角色设定", "预设", "资料")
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
                    add(MareaLibraryEntry(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = item.optString("title"),
                        content = item.optString("content"),
                        category = item.optString("category").ifBlank { "资料" },
                        enabled = item.optBoolean("enabled", true),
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
                .put("content", entry.content)
                .put("category", entry.category)
                .put("enabled", entry.enabled)
                .put("at", entry.at))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun save(context: Context, entry: MareaLibraryEntry) {
        load(context)
        val index = entries.indexOfFirst { it.id == entry.id }
        if (index >= 0) entries[index] = entry else entries.add(entry)
        val sorted = entries.sortedByDescending { it.at }
        entries.clear()
        entries.addAll(sorted)
        persist(context)
    }

    fun toggle(context: Context, id: String) {
        val index = entries.indexOfFirst { it.id == id }
        if (index >= 0) {
            entries[index] = entries[index].copy(enabled = !entries[index].enabled)
            persist(context)
        }
    }

    fun remove(context: Context, id: String) {
        entries.removeAll { it.id == id }
        persist(context)
    }
}

@Composable
fun MareaLibraryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaLibraryStore.load(context) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("全部") }
    var editing by remember { mutableStateOf<MareaLibraryEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val all = MareaLibraryStore.entries
    val shown = all.filter { entry ->
        (category == "全部" || entry.category == category) &&
            (query.isBlank() || entry.title.contains(query.trim(), true) || entry.content.contains(query.trim(), true))
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) { Text("‹  返回", color = LibraryInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            Text("资料库", color = LibraryInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { editing = null; showEditor = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("＋ 新增", color = LibraryInk, fontSize = 14.sp)
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("搜索资料", fontSize = 13.sp) }, shape = RoundedCornerShape(14.dp))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                (listOf("全部") + MareaLibraryStore.categories).forEach { name ->
                    val active = category == name
                    Box(Modifier.padding(end = 8.dp).height(32.dp).clip(RoundedCornerShape(11.dp))
                        .background(if (active) LibraryInk else Color(0xFFF2F2F2))
                        .clickable { category = name }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(name, color = if (active) Color.White else LibraryInk, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (all.isEmpty()) "资料库还是空的。\n点右上角 ＋ 添加第一条资料。" else "没有符合条件的资料。",
                    color = LibraryMuted, fontSize = 13.sp, lineHeight = 22.sp)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(shown, key = { it.id }) { entry ->
                    Column(Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(18.dp))
                        .clickable { editing = entry; showEditor = true }
                        .padding(horizontal = 14.dp, vertical = 13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.title.ifBlank { "（无标题）" }, color = LibraryInk, fontSize = 15.sp,
                                fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f), maxLines = 1)
                            Text(entry.category, color = LibraryMuted, fontSize = 10.sp)
                        }
                        if (entry.content.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(entry.content, color = Color(0xFF555555), fontSize = 12.5.sp, lineHeight = 19.sp, maxLines = 3)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (entry.enabled) "已启用" else "已停用", color = LibraryMuted, fontSize = 10.sp)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { MareaLibraryStore.toggle(context, entry.id) },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                                Text(if (entry.enabled) "停用" else "启用", color = LibraryInk, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        LibraryEditorDialog(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { title, content, selectedCategory ->
                val base = editing
                MareaLibraryStore.save(context, MareaLibraryEntry(
                    id = base?.id ?: UUID.randomUUID().toString(),
                    title = title,
                    content = content,
                    category = selectedCategory,
                    enabled = base?.enabled ?: true,
                    at = System.currentTimeMillis()
                ))
                showEditor = false
            },
            onDelete = editing?.let { target -> { MareaLibraryStore.remove(context, target.id); showEditor = false } }
        )
    }
}

@Composable
private fun LibraryEditorDialog(
    initial: MareaLibraryEntry?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var content by remember(initial?.id) { mutableStateOf(initial?.content ?: "") }
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: "世界书") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增资料" else "编辑资料", color = LibraryInk, fontFamily = FontFamily.Serif) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("标题") }, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(content, { content = it }, Modifier.fillMaxWidth().heightIn(min = 132.dp),
                    placeholder = { Text("资料内容") }, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    MareaLibraryStore.categories.forEach { value ->
                        val active = category == value
                        Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (active) LibraryInk else Color(0xFFF2F2F2))
                            .clickable { category = value }, contentAlignment = Alignment.Center) {
                            Text(value, color = if (active) Color.White else LibraryInk, fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank() || content.isNotBlank()) onSave(title.trim(), content.trim(), category) }) {
                Text("保存", color = LibraryInk)
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("删除", color = Color(0xFFB3392B)) }
                TextButton(onClick = onDismiss) { Text("取消", color = LibraryMuted) }
            }
        },
        containerColor = Color.White
    )
}
