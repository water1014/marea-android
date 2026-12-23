package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
private val PaperBorder = Color(0xFFE4E4E4)

/** 记忆页 · 参考「记忆库」档案风：顶部资料条、记忆篇章（叠放磁盘线稿）、分类档案格、档案列表。 */
@Composable
fun MareaMemoryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val profile = remember { context.getSharedPreferences("marea_profile", Context.MODE_PRIVATE) }
    val leftName = profile.getString("left_name", null)?.ifBlank { "淼淼" } ?: "淼淼"
    val rightName = profile.getString("right_name", null)?.ifBlank { "宋祁" } ?: "宋祁"

    LaunchedEffect(Unit) {
        MareaMemoryStore.load(context)
        MareaMemoryAuto.loadPending(context)
    }

    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var chapter by remember { mutableStateOf("全部") }
    var onlyPinned by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MareaMemoryEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showPending by remember { mutableStateOf(false) }

    val all = MareaMemoryStore.entries
    val pinnedCount = all.count { it.pinned }
    val chapters = listOf("全部") + MareaMemoryStore.categories
    val chapterIndex = chapters.indexOf(chapter).coerceAtLeast(0)

    val shown = all.filter { entry ->
        (chapter == "全部" || entry.category == chapter) &&
            (!onlyPinned || entry.pinned) &&
            (query.isBlank() || entry.title.contains(query.trim(), true) || entry.body.contains(query.trim(), true))
    }

    fun countOf(name: String): Int =
        if (name == "全部") all.size else all.count { it.category == name }

    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { maxOf(1, shown.size) })
    LaunchedEffect(chapter, query, onlyPinned) {
        runCatching { pagerState.scrollToPage(0) }
    }

    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        // 顶栏：<  名字 ∞ 名字  搜索
        Row(
            Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { Text("〈", color = PaperInk, fontSize = 20.sp, fontFamily = MareaSerif) }
            Spacer(Modifier.weight(1f))
            Text(
                leftName + " ∞ " + rightName,
                color = PaperInk, fontSize = 15.sp, fontFamily = MareaSerif, fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(42.dp).clickable {
                    showSearch = !showSearch
                    if (!showSearch) query = ""
                },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Search, contentDescription = "搜索", tint = PaperInk, modifier = Modifier.size(19.dp)) }
        }

        if (showSearch) {
            Column(Modifier.padding(horizontal = 18.dp)) {
                Box(Modifier.fillMaxWidth().height(34.dp)) {
                    if (query.isEmpty()) {
                        Text("搜记忆…", color = PaperFaint, fontSize = 13.sp, fontFamily = MareaSerif, modifier = Modifier.align(Alignment.CenterStart))
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().align(Alignment.CenterStart),
                        singleLine = true,
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(PaperInk),
                        textStyle = TextStyle(fontSize = 13.sp, color = PaperInk, fontFamily = MareaSerif)
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(PaperLine))
                Spacer(Modifier.height(6.dp))
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            // 统计胶囊
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp)
                        .height(42.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, PaperBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatCell("篇章", String.format("%02d", chapters.size), Modifier.weight(1f))
                    Box(Modifier.width(1.dp).height(14.dp).background(Color(0xFFE9E9E9)))
                    StatCell("档案", String.format("%02d", all.size), Modifier.weight(1f))
                    Box(Modifier.width(1.dp).height(14.dp).background(Color(0xFFE9E9E9)))
                    StatCell("永远记住", String.format("%02d", pinnedCount), Modifier.weight(1.2f))
                }
            }

            // 记忆卡片（可左右滑、点卡翻面）
            item {
                SectionHeader(
                    "记忆卡片",
                    right = if (shown.isEmpty()) "00" else String.format("%02d", pagerState.currentPage + 1) + " / " + String.format("%02d", shown.size),
                    trailing = {
                        Text(
                            "＋", color = PaperInk, fontSize = 18.sp, fontFamily = MareaSerif,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .clickable { editing = null; showEditor = true }.padding(horizontal = 4.dp)
                        )
                    }
                )
            }
            item {
                if (shown.isEmpty()) {
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(240.dp)
                            .clip(RoundedCornerShape(18.dp)).border(1.dp, PaperBorder, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (all.isEmpty()) "卡盒还是空的。\n点「＋」写第一条，装进存储卡。" else "这一篇还没有卡。",
                            color = PaperMuted, fontSize = 13.sp, fontFamily = MareaSerif,
                            textAlign = TextAlign.Center, lineHeight = 22.sp
                        )
                    }
                } else {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                        contentPadding = PaddingValues(horizontal = 72.dp),
                        pageSpacing = 6.dp
                    ) { page ->
                        val entry = shown.getOrNull(page) ?: return@HorizontalPager
                        val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        var flipped by remember(entry.id) { mutableStateOf(false) }
                        Box(
                            Modifier.fillMaxSize().graphicsLayer {
                                val a = kotlin.math.abs(offset).coerceAtMost(2f)
                                val sc = 1f - a * 0.14f
                                scaleX = sc
                                scaleY = sc
                                rotationZ = (-offset * 4.5f).coerceIn(-9f, 9f)
                                translationY = a * 16f * density
                                alpha = 1f - a * 0.32f
                                cameraDistance = 16f * density
                            }
                        ) {
                            MemoryCard(
                                entry = entry,
                                flipped = flipped,
                                onFlip = { flipped = !flipped },
                                onEdit = { editing = entry; showEditor = true }
                            )
                        }
                    }
                }
            }
            item {
                if (shown.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "‹", color = PaperMuted, fontSize = 18.sp, fontFamily = MareaSerif,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                if (pagerState.currentPage > 0) scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                        Spacer(Modifier.weight(1f))
                        Text("左右滑 · 点卡翻面 · 长按编辑", color = PaperMuted, fontSize = 10.sp, fontFamily = MareaSerif)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "›", color = PaperMuted, fontSize = 18.sp, fontFamily = MareaSerif,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                if (pagerState.currentPage < shown.size - 1) scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // 记忆档案 2x2 + 两张宽卡
            item { SectionHeader("记忆档案", right = String.format("%02d", all.size)) }
            item {
                val cats = listOf("关系", "关键", "生活", "纪念日")
                val icons = mapOf(
                    "关系" to Icons.Filled.Favorite,
                    "关键" to Icons.Filled.Star,
                    "生活" to Icons.Filled.Home,
                    "纪念日" to Icons.Filled.DateRange
                )
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(16.dp)).border(1.dp, PaperBorder, RoundedCornerShape(16.dp))
                ) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        ArchiveCell(cats[0], countOf(cats[0]), icons[cats[0]]!!, chapter == cats[0], Modifier.weight(1f)) { chapter = cats[0]; onlyPinned = false }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(PaperLine))
                        ArchiveCell(cats[1], countOf(cats[1]), icons[cats[1]]!!, chapter == cats[1], Modifier.weight(1f)) { chapter = cats[1]; onlyPinned = false }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(PaperLine))
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        ArchiveCell(cats[2], countOf(cats[2]), icons[cats[2]]!!, chapter == cats[2], Modifier.weight(1f)) { chapter = cats[2]; onlyPinned = false }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(PaperLine))
                        ArchiveCell(cats[3], countOf(cats[3]), icons[cats[3]]!!, chapter == cats[3], Modifier.weight(1f)) { chapter = cats[3]; onlyPinned = false }
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WideCard(
                        title = "自动归档", sub = "它摘的 · 已入库",
                        count = countOf("自动"), active = chapter == "自动", modifier = Modifier.weight(1f)
                    ) { chapter = "自动"; onlyPinned = false }
                    WideCard(
                        title = "待确认", sub = "看过再留下",
                        count = MareaMemoryAuto.pending.size, active = false, modifier = Modifier.weight(1f)
                    ) { showPending = true }
                }
            }

            // 记忆管理
            item {
                SectionHeader(
                    "记忆管理",
                    right = String.format("%02d", all.size) + " · 置顶 " + String.format("%02d", pinnedCount)
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(42.dp)
                        .clip(RoundedCornerShape(14.dp)).border(1.dp, PaperBorder, RoundedCornerShape(14.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomCell("全部 " + String.format("%02d", all.size), true, Modifier.weight(1f)) {
                        chapter = "全部"; onlyPinned = false
                    }
                    Box(Modifier.width(1.dp).height(16.dp).background(Color(0xFFE9E9E9)))
                    BottomCell("置顶 " + String.format("%02d", pinnedCount), onlyPinned, Modifier.weight(1f)) {
                        onlyPinned = !onlyPinned
                        if (onlyPinned) chapter = "全部"
                    }
                    Box(Modifier.width(1.dp).height(16.dp).background(Color(0xFFE9E9E9)))
                    BottomCell("＋ 写一条", false, Modifier.weight(1f)) {
                        editing = null; showEditor = true
                    }
                }
            }

            if (MareaMemoryAuto.pending.isNotEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 12.dp)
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
            }

            // 本篇章列表
            item { SectionHeader("本篇章", right = String.format("%02d", shown.size) + " 条") }
            if (shown.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 48.dp, bottom = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("—", color = Color(0xFFDADADA), fontSize = 18.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (all.isEmpty()) "还没有记忆。\n点「＋ 写一条」，留在档案里。" else "这里还没有档案。",
                            color = PaperMuted, fontSize = 13.sp, fontFamily = MareaSerif,
                            lineHeight = 22.sp, textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(shown, key = { it.id }) { entry ->
                    MemoryLetterRow(
                        entry = entry,
                        modifier = Modifier.padding(horizontal = 18.dp),
                        onOpen = { editing = entry; showEditor = true },
                        onTogglePin = { MareaMemoryStore.togglePin(context, entry.id) }
                    )
                }
            }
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
private fun StatCell(label: String, value: String, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = PaperMuted, fontSize = 11.sp, fontFamily = MareaSerif)
        Spacer(Modifier.width(5.dp))
        Text(value, color = PaperInk, fontSize = 13.sp, fontFamily = MareaSerif, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SectionHeader(
    title: String,
    right: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(3.dp).height(13.dp).background(PaperInk))
        Spacer(Modifier.width(6.dp))
        Text(title, color = PaperInk, fontSize = 13.sp, fontFamily = MareaSerif, fontWeight = FontWeight.Medium)
        Text(" ›", color = PaperMuted, fontSize = 12.sp)
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.weight(1f).height(1.dp).drawBehind {
                drawLine(
                    color = Color(0xFFCFCFCF),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.4f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 6f), 0f)
                )
            }
        )
        if (right != null) {
            Spacer(Modifier.width(8.dp))
            Text(right, color = PaperMuted, fontSize = 11.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
        }
        trailing?.let {
            Spacer(Modifier.width(4.dp))
            it()
        }
    }
}

/** 记忆篇章：左侧叠小卡 + 右侧叠大卡（线稿风），大卡上写篇章名。 */
@Composable
private fun ChapterFrame(title: String, count: Int, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.fillMaxWidth().height(206.dp)
            .clip(RoundedCornerShape(6.dp)).border(1.dp, Color(0xFFECECEC), RoundedCornerShape(6.dp))
    ) {
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            val ink = PaperInk
            val pw = size.width
            val ph = size.height
            // 左侧小叠卡
            val sw = pw * 0.16f
            val sh = ph * 0.34f
            for (i in 3 downTo 0) {
                val cx = pw * 0.16f + i * sw * 0.30f
                val cy = ph * 0.62f + i * sh * 0.16f
                drawRoundRect(
                    color = ink.copy(alpha = if (i == 0) 0.95f else 0.55f - i * 0.10f),
                    topLeft = Offset(cx - sw / 2, cy - sh / 2),
                    size = Size(sw, sh),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawRect(
                    color = ink.copy(alpha = if (i == 0) 0.9f else 0.4f),
                    topLeft = Offset(cx - sw * 0.32f, cy - sh * 0.26f),
                    size = Size(sw * 0.26f, sh * 0.18f)
                )
            }
            // 右侧大叠卡
            val lw = pw * 0.34f
            val lh = ph * 0.46f
            for (i in 4 downTo 0) {
                val cx = pw * 0.60f + i * lw * 0.14f
                val cy = ph * 0.44f + i * lh * 0.13f
                drawRoundRect(
                    color = ink.copy(alpha = if (i == 0) 1f else 0.55f - i * 0.08f),
                    topLeft = Offset(cx - lw / 2, cy - lh / 2),
                    size = Size(lw, lh),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = (if (i == 0) 1.8f else 1.3f).dp.toPx())
                )
                if (i == 0) {
                    drawRect(
                        color = ink,
                        topLeft = Offset(cx - lw * 0.30f, cy - lh * 0.28f),
                        size = Size(lw * 0.22f, lh * 0.20f)
                    )
                }
            }
        }
        // 大卡上的篇章名
        Column(
            Modifier.align(Alignment.TopStart)
                .offset(x = w * 0.505f, y = h * 0.435f)
                .width(w * 0.26f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                title, color = PaperInk, fontSize = 11.sp, fontFamily = MareaSerif,
                maxLines = 2, textAlign = TextAlign.Center, lineHeight = 14.sp,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(String.format("%02d", count) + " 条", color = PaperMuted, fontSize = 8.5.sp, fontFamily = MareaSerif)
        }
    }
}

@Composable
private fun RulerTicks(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cy = size.height
        for (i in 0..40) {
            val x = size.width * i / 40f
            val th = if (i % 5 == 0) size.height else size.height * 0.45f
            drawLine(Color(0xFFBDBDBD), Offset(x, cy - th), Offset(x, cy), strokeWidth = 1f)
        }
        drawLine(Color(0xFF9A9A9A), Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1f)
    }
}

@Composable
private fun ArchiveCell(
    name: String,
    count: Int,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier.clickable(onClick = onClick).padding(vertical = 14.dp).padding(start = 10.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).drawBehind {
                val c = if (active) PaperInk else Color(0xFF555555)
                val l = 6.dp.toPx()
                val st = 1.3.dp.toPx()
                drawLine(c, Offset(0f, 0f), Offset(l, 0f), st)
                drawLine(c, Offset(0f, 0f), Offset(0f, l), st)
                drawLine(c, Offset(size.width, 0f), Offset(size.width - l, 0f), st)
                drawLine(c, Offset(size.width, 0f), Offset(size.width, l), st)
                drawLine(c, Offset(0f, size.height), Offset(l, size.height), st)
                drawLine(c, Offset(0f, size.height), Offset(0f, size.height - l), st)
                drawLine(c, Offset(size.width, size.height), Offset(size.width - l, size.height), st)
                drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - l), st)
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (active) PaperInk else Color(0xFF555555), modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(
            name,
            color = if (active) PaperInk else Color(0xFF333333),
            fontSize = 13.sp, fontFamily = MareaSerif,
            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(4.dp))
        Text(String.format("%02d", count), color = PaperMuted, fontSize = 11.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
    }
}

@Composable
private fun WideCard(
    title: String,
    sub: String,
    count: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier.clip(RoundedCornerShape(14.dp))
            .border(1.dp, if (active) PaperInk else PaperBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = PaperInk, fontSize = 12.5.sp, fontFamily = MareaSerif, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(sub, color = PaperMuted, fontSize = 9.sp, fontFamily = MareaSerif)
        }
        Text(String.format("%02d", count), color = PaperMuted, fontSize = 11.sp, fontFamily = MareaSerif)
    }
}

@Composable
private fun BottomCell(text: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxHeight().clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (active) PaperInk else Color(0xFF333333),
            fontSize = 12.sp,
            fontFamily = MareaSerif,
            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun MemoryLetterRow(
    entry: MareaMemoryEntry,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit
) {
    val cal = remember(entry.at) {
        Calendar.getInstance().apply { timeInMillis = entry.at }
    }
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                .clickable(onClick = onOpen).padding(vertical = 14.dp)
        ) {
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
            Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0xFFE6E6E6)))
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MemoryCard(
    entry: MareaMemoryEntry,
    flipped: Boolean,
    onFlip: () -> Unit,
    onEdit: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "cardFlip"
    )
    val cal = remember(entry.at) { Calendar.getInstance().apply { timeInMillis = entry.at } }
    val dateText = String.format(
        "%04d.%02d.%02d",
        cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH)
    )
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .combinedClickable(onClick = onFlip, onLongClick = onEdit)
    ) {
        if (rotation <= 90f) {
            // 正面：存储卡
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                    .background(Color.White).border(1.5.dp, PaperInk, RoundedCornerShape(18.dp))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val ink = PaperInk
                    val cut = 16.dp.toPx()
                    drawLine(ink, Offset(size.width - cut, 0f), Offset(size.width, cut), 1.6.dp.toPx())
                    val x0 = 18.dp.toPx()
                    val yBottom = size.height - 10.dp.toPx()
                    val yTop = size.height - 21.dp.toPx()
                    for (i in 0..5) {
                        val x = x0 + i * 7.5.dp.toPx()
                        drawLine(ink, Offset(x, yBottom), Offset(x, yTop), 1.3.dp.toPx())
                    }
                    drawLine(
                        Color(0xFFBDBDBD),
                        Offset(x0, size.height - 28.dp.toPx()),
                        Offset(size.width - 14.dp.toPx(), size.height - 28.dp.toPx()),
                        1f
                    )
                }
                Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 15.dp, bottom = 38.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.category, color = PaperMuted, fontSize = 10.sp, letterSpacing = 2.sp, fontFamily = MareaSerif)
                        Spacer(Modifier.weight(1f))
                        if (entry.pinned) {
                            Text("★ ", color = PaperInk, fontSize = 11.sp)
                        }
                        Text(dateText, color = PaperMuted, fontSize = 10.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        entry.title.ifBlank { "（无标题）" },
                        color = PaperInk, fontSize = 17.sp, fontFamily = MareaSerif,
                        fontWeight = FontWeight.Medium, maxLines = 2, lineHeight = 23.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.body.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            entry.body,
                            color = Color(0xFF777777), fontSize = 11.sp, fontFamily = MareaSerif,
                            lineHeight = 16.5.sp, maxLines = 3, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("TAP · 翻面看正文", color = PaperFaint, fontSize = 8.5.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.weight(1f))
                        Text("MEMORY CARD", color = PaperFaint, fontSize = 8.5.sp, letterSpacing = 1.5.sp)
                    }
                }
            }
        } else {
            // 背面：正文
            Box(
                Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xFF161616))
                    .border(1.5.dp, PaperInk, RoundedCornerShape(18.dp))
            ) {
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.category, color = Color(0xFF9A9A9A), fontSize = 10.sp, letterSpacing = 2.sp, fontFamily = MareaSerif)
                        Spacer(Modifier.weight(1f))
                        Text(dateText, color = Color(0xFF9A9A9A), fontSize = 10.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        entry.title.ifBlank { "（无标题）" },
                        color = Color.White, fontSize = 15.sp, fontFamily = MareaSerif,
                        fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF3A3A3A)))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        entry.body.ifBlank { "（没有正文）" },
                        color = Color(0xFFECECEC), fontSize = 12.5.sp, fontFamily = MareaSerif, lineHeight = 20.sp,
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("再点一下翻回 · 长按编辑", color = Color(0xFF8A8A8A), fontSize = 9.sp, fontFamily = MareaSerif, letterSpacing = 1.sp)
                        Spacer(Modifier.weight(1f))
                        Text(if (entry.pinned) "★ 置顶" else "", color = Color(0xFF8A8A8A), fontSize = 9.sp, fontFamily = MareaSerif)
                    }
                }
            }
        }
    }
}
