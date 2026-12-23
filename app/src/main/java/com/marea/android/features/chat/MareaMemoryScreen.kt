package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.theme.MareaSerif
import java.util.Calendar
import java.util.UUID

private val PaperInk = Color(0xFF1A1A1A)
private val PaperBody = Color(0xFF4A4A4A)
private val PaperMuted = Color(0xFF9A9A9A)
private val PaperFaint = Color(0xFFC4C4C4)
private val PaperLine = Color(0xFFEDEDED)

/** 记忆页 · 信笺风：纯白纸面 + 衬线字，左边日期栏、中间细竖线，一条记忆一封短简。 */
@Composable
fun MareaMemoryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaMemoryStore.load(context) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("全部") }
    var editing by remember { mutableStateOf<MareaMemoryEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showPending by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { MareaMemoryAuto.loadPending(context) }

    val all = MareaMemoryStore.entries
    val shown = all.filter { entry ->
        (category == "全部" || entry.category == category) &&
            (query.isBlank() || entry.title.contains(query.trim(), true) || entry.body.contains(query.trim(), true))
    }
    val pinned = shown.filter { it.pinned }
    val normal = shown.filter { !it.pinned }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // 顶部：返回 / 写一条
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) { Text("‹ 返回", color = PaperInk, fontSize = 14.sp, fontFamily = MareaSerif) }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { editing = null; showEditor = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) { Text("＋ 写一条", color = PaperInk, fontSize = 14.sp, fontFamily = MareaSerif) }
            }

            // 大标题
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text("记忆", color = PaperInk, fontSize = 34.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "MEMORIES  ·  " + all.size + " 条  ·  置顶 " + all.count { it.pinned } + " 条",
                    color = PaperMuted, fontSize = 9.5.sp, letterSpacing = 2.sp, fontFamily = MareaSerif
                )
            }
            Spacer(Modifier.height(16.dp))

            if (MareaMemoryAuto.pending.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Color(0xFFF6F6F6))
                        .clickable { showPending = true }.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "新摘了 " + MareaMemoryAuto.pending.size + " 条，待你确认",
                        color = PaperInk, fontSize = 12.5.sp, fontFamily = MareaSerif,
                        modifier = Modifier.weight(1f)
                    )
                    Text("看看 ›", color = PaperMuted, fontSize = 12.sp, fontFamily = MareaSerif)
                }
            }

            // 搜索：只有一条底线
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("搜一搜", color = PaperFaint, fontSize = 13.sp, fontFamily = MareaSerif)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(PaperInk),
                        textStyle = TextStyle(fontSize = 13.sp, color = PaperInk, fontFamily = MareaSerif)
                    )
                }
                if (query.isNotEmpty()) {
                    Text(
                        "✕",
                        color = PaperMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 8.dp, end = 2.dp).clickable { query = "" }.padding(4.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.padding(horizontal = 24.dp).fillMaxWidth().height(1.dp).background(PaperLine))

            // 分类：文字页签 + 一条短下划线
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                (listOf("全部") + MareaMemoryStore.categories).forEach { name ->
                    val active = category == name
                    Column(
                        Modifier.clickable { category = name },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            name,
                            color = if (active) PaperInk else PaperMuted,
                            fontSize = 13.sp,
                            fontFamily = MareaSerif,
                            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier.width(if (active) 18.dp else 0.dp).height(1.5.dp)
                                .background(if (active) PaperInk else Color.Transparent)
                        )
                    }
                }
            }

            // 列表
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 110.dp)
            ) {
                if (shown.isEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 96.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("—", color = Color(0xFFDADADA), fontSize = 18.sp)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                if (all.isEmpty()) "还没有记忆。\n写下第一条，留在纸页上。" else "没有符合的记忆。",
                                color = PaperMuted, fontSize = 13.sp, fontFamily = MareaSerif,
                                lineHeight = 22.sp, textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                if (pinned.isNotEmpty()) {
                    item { SectionLabel("置顶", "PINNED") }
                    items(pinned, key = { it.id }) { entry ->
                        MemoryLetterRow(
                            entry = entry,
                            onOpen = { editing = entry; showEditor = true },
                            onTogglePin = { MareaMemoryStore.togglePin(context, entry.id) }
                        )
                    }
                }
                if (normal.isNotEmpty()) {
                    item { SectionLabel(if (pinned.isEmpty()) "所有记忆" else "全部", "ALL") }
                    items(normal, key = { it.id }) { entry ->
                        MemoryLetterRow(
                            entry = entry,
                            onOpen = { editing = entry; showEditor = true },
                            onTogglePin = { MareaMemoryStore.togglePin(context, entry.id) }
                        )
                    }
                }
            }
        }

        // 右下角写一条
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 22.dp, bottom = 22.dp)
                .size(52.dp).clip(CircleShape).background(Color(0xFF141414))
                .clickable { editing = null; showEditor = true },
            contentAlignment = Alignment.Center
        ) {
            Text("＋", color = Color.White, fontSize = 24.sp, fontFamily = MareaSerif)
        }
    }

    if (showPending) {
        val list = MareaMemoryAuto.pending.toList()
        AlertDialog(
            onDismissRequest = { showPending = false },
            title = { Text("待确认的记忆", color = PaperInk, fontFamily = MareaSerif) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (list.isEmpty()) {
                        Text("没有待确认的了。", color = PaperMuted, fontSize = 12.sp, fontFamily = MareaSerif)
                    }
                    list.forEach { item ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(item.title.ifBlank { "（无标题）" }, color = PaperInk, fontSize = 14.sp, fontFamily = MareaSerif)

                            Spacer(Modifier.height(4.dp))
                            Text(item.body, color = PaperBody, fontSize = 12.5.sp, lineHeight = 19.sp, fontFamily = MareaSerif)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { MareaMemoryAuto.discard(context, item.id) }) {
                                    Text("丢掉", color = PaperMuted, fontSize = 12.sp)
                                }
                                TextButton(onClick = { MareaMemoryAuto.confirm(context, item.id) }) {
                                    Text("留下", color = PaperInk, fontSize = 12.sp)
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(PaperLine))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    MareaMemoryAuto.confirmAll(context)
                    showPending = false
                }) { Text("全部留下", color = PaperInk) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        MareaMemoryAuto.discardAll(context)
                        showPending = false
                    }) { Text("全部丢掉", color = PaperMuted) }
                    TextButton(onClick = { showPending = false }) { Text("关闭", color = PaperMuted) }
                }
            },
            containerColor = Color.White
        )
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
private fun SectionLabel(cn: String, en: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(cn, color = PaperMuted, fontSize = 10.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
        Spacer(Modifier.width(6.dp))
        Text(en, color = PaperFaint, fontSize = 8.sp, letterSpacing = 2.sp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(PaperLine))
    }
}

@Composable
private fun MemoryLetterRow(
    entry: MareaMemoryEntry,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit
) {
    val cal = remember(entry.at) {
        Calendar.getInstance().apply { timeInMillis = entry.at }
    }
    Column {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                .clickable(onClick = onOpen).padding(vertical = 14.dp)
        ) {
            // 左：日期
            Column(Modifier.width(42.dp)) {
                Text(
                    String.format("%02d", cal.get(Calendar.DAY_OF_MONTH)),
                    color = PaperInk, fontSize = 23.sp, fontFamily = MareaSerif
                )
                Text(
                    String.format("%02d", cal.get(Calendar.MONTH) + 1) + " 月",
                    color = PaperMuted, fontSize = 9.sp, fontFamily = MareaSerif, letterSpacing = 1.sp
                )
                Text(
                    cal.get(Calendar.YEAR).toString(),
                    color = PaperFaint, fontSize = 8.sp, fontFamily = MareaSerif
                )
            }
            Spacer(Modifier.width(10.dp))
            // 中：细竖线
            Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0xFFE6E6E6)))
            // 右：标题 / 正文 / 脚注
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.pinned) {
                        Text("★", color = PaperInk, fontSize = 10.sp)
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        entry.title.ifBlank { "（无标题）" },
                        color = PaperInk, fontSize = 17.sp, fontFamily = MareaSerif,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(entry.category, color = PaperMuted, fontSize = 9.5.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
                }
                if (entry.body.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        entry.body,
                        color = PaperBody, fontSize = 13.sp, fontFamily = MareaSerif,
                        lineHeight = 21.sp, maxLines = 4, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("点开改", color = Color(0xFFC4C4C4), fontSize = 9.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (entry.pinned) "取消置顶" else "置顶",
                        color = PaperMuted, fontSize = 10.sp, fontFamily = MareaSerif,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onTogglePin).padding(4.dp)
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF4F4F4)))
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
        title = { Text(if (initial == null) "新增记忆" else "编辑记忆", color = PaperInk, fontFamily = MareaSerif) },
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
                    Modifier.fillMaxWidth().height(96.dp),
                    placeholder = { Text("内容，可写细节") },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MareaMemoryStore.categories.forEach { name ->
                        val active = category == name
                        Box(
                            Modifier.height(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) PaperInk else Color(0xFFF2F2F2))
                                .clickable { category = name }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                name,
                                color = if (active) Color.White else PaperInk,
                                fontSize = 11.sp,
                                fontFamily = MareaSerif
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank() || body.isNotBlank()) onSave(title.trim(), body.trim(), category) }
            ) { Text("保存", color = PaperInk) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("删除", color = Color(0xFFB3392B)) }
                }
                TextButton(onClick = onDismiss) { Text("取消", color = PaperMuted) }
            }
        },
        containerColor = Color.White
    )
}