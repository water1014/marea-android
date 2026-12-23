package com.marea.android.features.chat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.marea.android.design.theme.MareaSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val MemInk = Color(0xFF1A1A1A)
private val MemMuted = Color(0xFF8C8C8C)

/** JS 桥：页面里点水珠 → openMemory(id)；页面启动/刷新时读 getMemories()/getBackground()。 */
private class MemoryJsBridge {
    @Volatile var memoriesJson: String = "[]"
    @Volatile var backgroundDataUrl: String = ""
    var openHandler: (String) -> Unit = {}
    @JavascriptInterface fun getMemories(): String = memoriesJson
    @JavascriptInterface fun getBackground(): String = backgroundDataUrl
    @JavascriptInterface fun openMemory(id: String) { openHandler(id) }
}

@Composable
fun MareaMemoryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var webReady by remember { mutableStateOf(false) }
    var detailEntry by remember { mutableStateOf<MareaMemoryEntry?>(null) }
    var editing by remember { mutableStateOf<MareaMemoryEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val bridge = remember {
        MemoryJsBridge().also { b ->
            b.openHandler = { id ->
                mainHandler.post {
                    MareaMemoryStore.entries.firstOrNull { it.id == id }?.let { detailEntry = it }
                }
            }
        }
    }

    // 首次进入：加载记忆库、把 rain.html / three.min.js 拷进私有目录、读背景图
    LaunchedEffect(Unit) {
        MareaMemoryStore.load(context)
        bridge.memoriesJson = buildMemoriesJson()
        withContext(Dispatchers.IO) {
            runCatching { ensureMemoryWebAssets(context) }
            val bg = runCatching { loadMemoryBgDataUrl(context) }.getOrDefault("")
            if (bg.isNotEmpty()) bridge.backgroundDataUrl = bg
        }
        webReady = true
    }

    // 记忆变化时把最新列表推给页面（水珠会重新排布）
    val snapshot = MareaMemoryStore.entries.joinToString("|") {
        it.id + ":" + it.pinned + ":" + it.title + ":" + it.category + ":" + it.body.take(24)
    }
    val memJson = remember(snapshot) { buildMemoriesJson() }
    LaunchedEffect(memJson) {
        bridge.memoriesJson = memJson
        webView?.evaluateJavascript("window.MAREA && window.MAREA.refreshMemories && window.MAREA.refreshMemories()", null)
    }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) {
                    runCatching { savePickedMemoryBg(context, uri) }.getOrNull().orEmpty()
                }
                if (data.isNotEmpty()) {
                    bridge.backgroundDataUrl = data
                    webView?.evaluateJavascript(
                        "window.MAREA && window.MAREA.refreshBackground && window.MAREA.refreshBackground()",
                        null
                    )
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { webView?.destroy() }
            webView = null
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF171A20))) {
        if (webReady) {
            AndroidView(
                factory = { ctx -> createMemoryWebView(ctx, bridge).also { webView = it } },
                modifier = Modifier.fillMaxSize(),
                update = { webView = it }
            )
        }

        // 顶部悬浮条
        Row(
            Modifier.align(Alignment.TopStart).statusBarsPadding().fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RainPill("‹ 返回") { onBack() }
            Spacer(Modifier.weight(1f))
            Text("记忆", color = Color.White, fontFamily = MareaSerif, fontSize = 17.sp)
            Spacer(Modifier.weight(1f))
            RainPill("换背景") { bgPicker.launch("image/*") }
            Spacer(Modifier.width(6.dp))
            RainPill("＋") {
                editing = null
                showEditor = true
            }
        }

        // 底部提示
        if (MareaMemoryStore.entries.isEmpty()) {
            Box(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 26.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "还没有记忆。点右上角 ＋ 写下第一条。\n写下之后，它会变成玻璃上的一颗水珠。",
                    color = Color(0xCCFFFFFF), fontSize = 12.sp, lineHeight = 19.sp,
                    textAlign = TextAlign.Center, fontFamily = MareaSerif
                )
            }
        } else {
            Box(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("轻点水珠，看那一颗记忆", color = Color(0x99FFFFFF), fontSize = 11.sp, fontFamily = MareaSerif)
            }
        }
    }

    // 点水珠后的记忆详情
    detailEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { detailEntry = null },
            title = {
                Text(entry.title.ifBlank { "（无标题）" }, color = MemInk, fontFamily = MareaSerif)
            },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        entry.category + " · " + SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(entry.at)) + if (entry.pinned) " · 置顶" else "",
                        color = MemMuted, fontSize = 10.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        entry.body.ifBlank { "（没有正文）" },
                        color = Color(0xFF333333), fontSize = 13.sp, lineHeight = 21.sp,
                        modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    editing = entry
                    detailEntry = null
                    showEditor = true
                }) { Text("编辑", color = MemInk) }
            },
            dismissButton = {
                TextButton(onClick = { detailEntry = null }) { Text("关闭", color = MemMuted) }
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
private fun RainPill(text: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x66000000))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, color = Color.White, fontSize = 13.sp, fontFamily = MareaSerif)
    }
}

private fun buildMemoriesJson(): String {
    val arr = JSONArray()
    MareaMemoryStore.entries.forEach { e ->
        arr.put(
            JSONObject()
                .put("id", e.id)
                .put("title", e.title)
                .put("pinned", e.pinned)
                .put("category", e.category)
        )
    }
    return arr.toString()
}

private fun ensureMemoryWebAssets(context: Context) {
    val dir = File(context.filesDir, "memory_web").apply { mkdirs() }
    listOf("rain.html", "three.min.js").forEach { name ->
        val target = File(dir, name)
        val bytes = context.assets.open("memory/$name").use { it.readBytes() }
        if (!target.exists() || target.length() != bytes.size.toLong()) {
            target.writeBytes(bytes)
        }
    }
}

private fun loadMemoryBgDataUrl(context: Context): String {
    val f = File(context.filesDir, "memory_web/bg.jpg")
    if (!f.exists() || f.length() == 0L) return ""
    return "data:image/jpeg;base64," + Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)
}

private fun savePickedMemoryBg(context: Context, uri: Uri): String {
    val dir = File(context.filesDir, "memory_web").apply { mkdirs() }
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return ""
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1400) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = runCatching { resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } }.getOrNull()
        ?: return ""
    val out = ByteArrayOutputStream()
    val ok = runCatching { bmp.compress(Bitmap.CompressFormat.JPEG, 86, out) }.getOrDefault(false)
    bmp.recycle()
    if (!ok) return ""
    val bytes = out.toByteArray()
    File(dir, "bg.jpg").writeBytes(bytes)
    return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
}

private fun createMemoryWebView(context: Context, bridge: MemoryJsBridge): WebView {
    val wv = WebView(context)
    wv.setBackgroundColor(android.graphics.Color.parseColor("#171A20"))
    with(wv.settings) {
        javaScriptEnabled = true
        domStorageEnabled = true
        allowFileAccess = true
        @Suppress("DEPRECATION")
        allowFileAccessFromFileURLs = true
        mediaPlaybackRequiresUserGesture = false
    }
    wv.webChromeClient = object : WebChromeClient() {
        override fun onConsoleMessage(m: ConsoleMessage?): Boolean {
            Log.d("MareaRain", (m?.message() ?: "") + " @" + (m?.lineNumber() ?: 0))
            return true
        }
    }
    wv.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            view?.evaluateJavascript("window.MAREA && window.MAREA.refreshAll && window.MAREA.refreshAll()", null)
        }
    }
    wv.addJavascriptInterface(bridge, "Android")
    wv.loadUrl("file://" + File(context.filesDir, "memory_web/rain.html").absolutePath)
    return wv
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
        title = { Text(if (initial == null) "新增记忆" else "编辑记忆", color = MemInk, fontFamily = MareaSerif) },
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