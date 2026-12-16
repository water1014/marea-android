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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val MemInk = Color(0xFF1A1A1A)
private val MemMuted = Color(0xFF8C8C8C)
private val MemFaint = Color(0xFFBDBDBD)

@Composable
fun MareaMemoryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaMemoryStore.load(context) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("全部") }
    var editing by remember { mutableStateOf<MareaMemoryEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val all = MareaMemoryStore.entries
    val shown = all.filter { entry ->
        (category == "全部" || entry.category == category) &&
            (query.isBlank() || entry.title.contains(query.trim(), true) || entry.body.contains(query.trim(), true))
    }
    val pinnedCount = all.count { it.pinned }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = MemInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("记忆", color = MemInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = {
                    editing = null
                    showEditor = true
                },
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) { Text("＋ 新增", color = MemInk, fontSize = 14.sp) }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Text(
                "共 ${all.size} 条 · 置顶 $pinnedCount 条 · 置顶与最新会带进聊天",
                color = MemMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 4.dp)
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                query,
                { query = it },
                Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("搜索记忆", fontSize = 13.sp) },
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                (listOf("全部") + MareaMemoryStore.categories).forEach { name ->
                    val active = category == name
                    Box(
                        Modifier.padding(end = 8.dp).height(32.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) MemInk else Color(0xFFF2F2F2))
                            .clickable { category = name }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(name, color = if (active) Color.White else MemInk, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (all.isEmpty()) "还没有记忆。\n点右上角 ＋ 写下第一条。" else "没有符合条件的记忆。",
                    color = MemMuted,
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
                            .clickable {
                                editing = entry
                                showEditor = true
                            }
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                entry.title.ifBlank { "（无标题）" },
                                color = MemInk,
                                fontSize = 15.sp,
                                fontFamily = FontFamily.Serif,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            Icon(
                                Icons.Outlined.Star,
                                contentDescription = "置顶",
                                tint = if (entry.pinned) MemInk else MemFaint,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { MareaMemoryStore.togglePin(context, entry.id) }
                                    .padding(4.dp)
                                    .height(20.dp)
                            )
                        }
                        if (entry.body.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(entry.body, color = Color(0xFF555555), fontSize = 12.5.sp, lineHeight = 19.sp, maxLines = 4)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.category, color = MemMuted, fontSize = 10.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(entry.at)),
                                color = MemFaint,
                                fontSize = 10.sp
                            )
                            Spacer(Modifier.weight(1f))
                            if (entry.pinned) Text("置顶", color = MemMuted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MemoryEditorDialog(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { title, body, cat ->
                val now = System.currentTimeMillis()
                val base = editing
                MareaMemoryStore.save(
                    context,
                    MareaMemoryEntry(
                        id = base?.id ?: UUID.randomUUID().toString(),
                        title = title,
                        body = body,
                        category = cat,
                        pinned = base?.pinned ?: false,
                        at = base?.at ?: now
                    )
                )
                showEditor = false
            },
            onDelete = editing?.let { target ->
                {
                    MareaMemoryStore.remove(context, target.id)
                    showEditor = false
                }
            }
        )
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: MareaMemoryEntry?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "生活") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增记忆" else "编辑记忆", color = MemInk, fontFamily = FontFamily.Serif) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    title,
                    { title = it },
                    Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("标题，比如：她不吃香菜") },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    body,
                    { body = it },
                    Modifier.fillMaxWidth().heightIn(min = 96.dp),
                    placeholder = { Text("内容，可写细节") },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MareaMemoryStore.categories.forEach { name ->
                        val active = category == name
                        Box(
                            Modifier.weight(1f).height(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MemInk else Color(0xFFF2F2F2))
                                .clickable { category = name },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(name, color = if (active) Color.White else MemInk, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank() || body.isNotBlank()) onSave(title.trim(), body.trim(), category) }
            ) { Text("保存", color = MemInk) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("删除", color = Color(0xFFB3392B)) }
                }
                TextButton(onClick = onDismiss) { Text("取消", color = MemMuted) }
            }
        },
        containerColor = Color.White
    )
}