package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private val CalendarInk = Color(0xFF1A1A1A)
private val CalendarMuted = Color(0xFF8C8C8C)

data class MareaCalendarEvent(
    val id: String,
    val title: String,
    val note: String,
    val type: String,
    val dayKey: String,
    val at: Long
)

object MareaCalendarStore {
    private const val PREFS = "marea_calendar"
    private const val KEY = "events"
    val events = mutableStateListOf<MareaCalendarEvent>()
    val types = listOf("日程", "提醒", "纪念日")
    private var loaded = false

    fun dayKey(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val parsed = runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    add(MareaCalendarEvent(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = item.optString("title"),
                        note = item.optString("note"),
                        type = item.optString("type").ifBlank { "日程" },
                        dayKey = item.optString("dayKey"),
                        at = item.optLong("at", System.currentTimeMillis())
                    ))
                }
            }
        }.getOrDefault(emptyList())
        events.clear()
        events.addAll(parsed.sortedWith(compareBy<MareaCalendarEvent> { it.dayKey }.thenBy { it.at }))
    }

    private fun persist(context: Context) {
        val array = JSONArray()
        events.forEach { event ->
            array.put(JSONObject()
                .put("id", event.id)
                .put("title", event.title)
                .put("note", event.note)
                .put("type", event.type)
                .put("dayKey", event.dayKey)
                .put("at", event.at))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun save(context: Context, event: MareaCalendarEvent) {
        load(context)
        val index = events.indexOfFirst { it.id == event.id }
        if (index >= 0) events[index] = event else events.add(event)
        val sorted = events.sortedWith(compareBy<MareaCalendarEvent> { it.dayKey }.thenBy { it.at })
        events.clear()
        events.addAll(sorted)
        persist(context)
    }

    fun remove(context: Context, id: String) {
        events.removeAll { it.id == id }
        persist(context)
    }
}

@Composable
fun MareaCalendarScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaCalendarStore.load(context) }
    val today = remember { Calendar.getInstance() }
    var year by remember { mutableStateOf(today.get(Calendar.YEAR)) }
    var month by remember { mutableStateOf(today.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableStateOf(today.get(Calendar.DAY_OF_MONTH)) }
    var editing by remember { mutableStateOf<MareaCalendarEvent?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val monthCalendar = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val firstOffset = (monthCalendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val daysInMonth = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = List(firstOffset) { 0 } + (1..daysInMonth).toList()
    val selectedKey = MareaCalendarStore.dayKey(year, month + 1, selectedDay)
    val dayEvents = MareaCalendarStore.events.filter { it.dayKey == selectedKey }
    val eventDays = MareaCalendarStore.events.map { it.dayKey }.toSet()
    val monthLabel = SimpleDateFormat("yyyy年 M月", Locale.getDefault()).format(monthCalendar.time)

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) { Text("‹  返回", color = CalendarInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            Text("日历", color = CalendarInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { editing = null; showEditor = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("＋ 新增", color = CalendarInk, fontSize = 14.sp)
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    val c = Calendar.getInstance().apply { set(year, month, 1); add(Calendar.MONTH, -1) }
                    year = c.get(Calendar.YEAR); month = c.get(Calendar.MONTH); selectedDay = 1
                }) { Text("‹", color = CalendarInk, fontSize = 22.sp) }
                Spacer(Modifier.weight(1f))
                Text(monthLabel, color = CalendarInk, fontFamily = FontFamily.Serif, fontSize = 19.sp)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    val c = Calendar.getInstance().apply { set(year, month, 1); add(Calendar.MONTH, 1) }
                    year = c.get(Calendar.YEAR); month = c.get(Calendar.MONTH); selectedDay = 1
                }) { Text("›", color = CalendarInk, fontSize = 22.sp) }
            }
            Row(Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                    Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = CalendarMuted, fontSize = 12.sp)
                    }
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).height(48.dp), contentAlignment = Alignment.Center) {
                            if (day > 0) {
                                val key = MareaCalendarStore.dayKey(year, month + 1, day)
                                val isSelected = selectedDay == day
                                val isToday = today.get(Calendar.YEAR) == year && today.get(Calendar.MONTH) == month && today.get(Calendar.DAY_OF_MONTH) == day
                                Column(
                                    Modifier.size(38.dp).clip(CircleShape)
                                        .background(if (isSelected) CalendarInk else Color.Transparent)
                                        .clickable { selectedDay = day },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(day.toString(), color = if (isSelected) Color.White else CalendarInk, fontSize = 13.sp)
                                    if (key in eventDays || isToday) {
                                        Box(Modifier.padding(top = 2.dp).size(3.dp).clip(CircleShape)
                                            .background(if (isSelected) Color.White else CalendarInk))
                                    }
                                }
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$monthLabel ${selectedDay}日", color = CalendarInk, fontFamily = FontFamily.Serif, fontSize = 17.sp)
                    Text("${dayEvents.size} 项安排", color = CalendarMuted, fontSize = 11.sp)
                }
                TextButton(onClick = { editing = null; showEditor = true }) { Text("添加事项", color = CalendarInk, fontSize = 12.sp) }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (dayEvents.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("这一天还没有安排", color = CalendarMuted, fontSize = 13.sp) }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(dayEvents, key = { it.id }) { event ->
                    Column(Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(16.dp))
                        .clickable { editing = event; showEditor = true }
                        .padding(horizontal = 14.dp, vertical = 13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(event.title, color = CalendarInk, fontSize = 14.sp, fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f))
                            Text(event.type, color = CalendarMuted, fontSize = 10.sp)
                        }
                        if (event.note.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(event.note, color = Color(0xFF555555), fontSize = 12.sp, lineHeight = 18.sp)
                        }
                    }
                }
            }
        }
    }
    if (showEditor) {
        CalendarEventDialog(
            initial = editing,
            initialDay = selectedKey,
            onDismiss = { showEditor = false },
            onSave = { title, note, type, key ->
                val base = editing
                MareaCalendarStore.save(context, MareaCalendarEvent(
                    id = base?.id ?: UUID.randomUUID().toString(), title = title, note = note,
                    type = type, dayKey = key, at = base?.at ?: System.currentTimeMillis()
                ))
                val parts = key.split("-")
                if (parts.size == 3) {
                    year = parts[0].toIntOrNull() ?: year
                    month = (parts[1].toIntOrNull() ?: (month + 1)) - 1
                    selectedDay = parts[2].toIntOrNull() ?: selectedDay
                }
                showEditor = false
            },
            onDelete = editing?.let { target -> { MareaCalendarStore.remove(context, target.id); showEditor = false } }
        )
    }
}

@Composable
private fun CalendarEventDialog(
    initial: MareaCalendarEvent?,
    initialDay: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var note by remember(initial?.id) { mutableStateOf(initial?.note ?: "") }
    var type by remember(initial?.id) { mutableStateOf(initial?.type ?: "日程") }
    var day by remember(initial?.id) { mutableStateOf(initial?.dayKey ?: initialDay) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增事项" else "编辑事项", color = CalendarInk, fontFamily = FontFamily.Serif) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("事项名称") }, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(day, { day = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("日期 YYYY-MM-DD") }, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth().height(92.dp),
                    placeholder = { Text("备注") }, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MareaCalendarStore.types.forEach { value ->
                        val active = type == value
                        Box(Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (active) CalendarInk else Color(0xFFF2F2F2))
                            .clickable { type = value }, contentAlignment = Alignment.Center) {
                            Text(value, color = if (active) Color.White else CalendarInk, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val validDate = runCatching {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(day)?.let {
                        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it)
                    }
                }.getOrNull()
                if (title.isNotBlank() && validDate != null) onSave(title.trim(), note.trim(), type, validDate)
            }) { Text("保存", color = CalendarInk) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("删除", color = Color(0xFFB3392B)) }
                TextButton(onClick = onDismiss) { Text("取消", color = CalendarMuted) }
            }
        },
        containerColor = Color.White
    )
}
