package com.marea.android.features.chat

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.runtime.*
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.core.preview.MareaLivePreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF1A1A1A)
private val Muted = Color(0xFF8C8C8C)
private val Hairline = Color(0xFFE8E8E8)

@Composable
fun ChatManagementScreen(onBack: () -> Unit = {}, onOpenChatStyle: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE) }
    var wallpaper by remember { mutableStateOf(prefs.getString("chat_wallpaper_uri", null)) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf("") }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        if (uri != null) {
            val raw = prefs.getString("messages", "[]") ?: "[]"
            val transcript = runCatching {
                val array = org.json.JSONArray(raw)
                buildString {
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        append(if (item.optBoolean("fromUser")) "我" else "对话对象")
                        append("\n")
                        append(item.optString("text"))
                        append("\n\n")
                    }
                }
            }.getOrDefault("")
            val result = runCatching { (context.contentResolver.openOutputStream(uri) ?: error("无法创建文件")).use { it.write(transcript.toByteArray(Charsets.UTF_8)) } }
            exportStatus = if (result.isSuccess) "聊天记录已导出" else "导出失败，请重试"
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            runCatching { context.contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            wallpaper = it.toString()
            prefs.edit().putString("chat_wallpaper_uri", it.toString()).apply()
        }
    }
    val messageCount = remember { runCatching { org.json.JSONArray(prefs.getString("messages", "[]") ?: "[]").length() }.getOrDefault(0) }

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) { Text("‹  返回", color = Ink, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            Text("聊天管理", color = Ink, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Spacer(Modifier.height(18.dp))
            Text("外观", color = Muted, fontSize = 12.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("聊天壁纸", color = Ink, fontSize = 16.sp, fontFamily = FontFamily.Serif)
                    Text(if (wallpaper.isNullOrBlank()) "使用纯白背景" else "已设置自选壁纸", color = Muted, fontSize = 12.sp)
                }
                TextButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text("更换", color = Ink) }
            }
            if (!wallpaper.isNullOrBlank()) {
                HorizontalDivider(color = Hairline)
                Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("恢复默认背景", Modifier.weight(1f), color = Ink, fontSize = 14.sp)
                    TextButton(onClick = {
                        wallpaper = null
                        prefs.edit().remove("chat_wallpaper_uri").apply()
                    }) { Text("恢复", color = Muted) }
                }
            }
            HorizontalDivider(color = Hairline)
            Spacer(Modifier.height(24.dp))
            Text("外观", color = Muted, fontSize = 12.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().height(58.dp).clickable(onClick = onOpenChatStyle),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("聊天样式", color = Ink, fontSize = 16.sp, fontFamily = FontFamily.Serif)
                    Text("气泡、头像、字号、虚线", color = Muted, fontSize = 12.sp)
                }
                Text("›", color = Muted, fontSize = 22.sp)
            }
            HorizontalDivider(color = Hairline)
            Spacer(Modifier.height(24.dp))
            Text("对话", color = Muted, fontSize = 12.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("消息记录", color = Ink, fontSize = 16.sp, fontFamily = FontFamily.Serif)
                    Text("$messageCount 条消息保存在本机", color = Muted, fontSize = 12.sp)
                }
                TextButton(onClick = { showClearConfirm = true }, enabled = messageCount > 0) { Text("清空", color = Color(0xFF777777)) }
            }
            HorizontalDivider(color = Hairline)
        }
    }
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空聊天记录？", color = Ink, fontFamily = FontFamily.Serif) },
            text = { Text("此操作会删除本机保存的全部聊天消息，无法恢复。", color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    prefs.edit().putString("messages", "[]").apply()
                    showClearConfirm = false
                    onBack()
                }) { Text("清空记录", color = Ink) }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("取消", color = Muted) } },
            containerColor = Color.White
        )
    }
}

@Composable
fun ChatModelSettingsScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var config by remember { mutableStateOf(MareaApi.load(context)) }
    var models by remember { mutableStateOf<List<String>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var systemPrompt by remember { mutableStateOf(MareaApi.systemPrompt(context)) }
    var saved by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(Color.White).imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = Ink, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("聊天模型", color = Ink, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }
        Text(
            "当前：" + config.provider.label + " · " + config.model.ifBlank { "未选模型" },
            color = Muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Text("服务商", color = Muted, fontSize = 12.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MareaProvider.values().forEach { provider ->
                val active = config.provider == provider
                Surface(
                    modifier = Modifier.clickable {
                        val url = when {
                            provider == config.provider -> config.baseUrl
                            provider == MareaProvider.CUSTOM -> ""
                            else -> provider.defaultUrl
                        }
                        val builtIn = if (provider == MareaProvider.OPENCODE && config.headersJson.isBlank())
                            "{\"HTTP-Referer\":\"https://water1014.github.io/phone/\",\"X-Title\":\"XIAOWO\"}"
                        else config.headersJson
                        config = config.copy(provider = provider, baseUrl = url, headersJson = builtIn)
                        saved = false
                        models = emptyList()
                        status = ""
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) Ink else Color(0xFFF3F3F1)
                ) {
                    Text(
                        provider.label,
                        Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        fontSize = 13.sp,
                        color = if (active) Color.White else Ink,
                        fontFamily = FontFamily.Serif
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            config.baseUrl,
            { config = config.copy(baseUrl = it); saved = false },
            Modifier.fillMaxWidth(),
            label = { Text("API 地址") },
            placeholder = { Text("https://api.example.com/v1") },
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                config.model,
                { config = config.copy(model = it); saved = false },
                Modifier.weight(1f),
                label = { Text("模型") },
                placeholder = { Text("deepseek-chat") },
                singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            TextButton(
                enabled = busy.isBlank() && config.baseUrl.isNotBlank(),
                onClick = {
                    busy = "models"
                    status = ""
                    scope.launch {
                        try {
                            models = MareaApi.listModels(config)
                            status = if (models.isEmpty()) "没拉到模型" else "拉到 " + models.size + " 个"
                        } catch (error: Exception) {
                            status = error.message ?: "拉取失败"
                        } finally {
                            busy = ""
                        }
                    }
                }
            ) { Text(if (busy == "models") "拉取中…" else "拉取", color = Ink) }
        }
        if (models.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            models.take(40).forEach { id ->
                Text(
                    (if (id == config.model) "● " else "○ ") + id,
                    Modifier.fillMaxWidth()
                        .clickable { config = config.copy(model = id); saved = false }
                        .padding(vertical = 6.dp),
                    fontSize = 13.sp,
                    color = if (id == config.model) Ink else Muted,
                    fontFamily = FontFamily.Serif
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            config.apiKey,
            { config = config.copy(apiKey = it); saved = false },
            Modifier.fillMaxWidth(),
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "显示 Key",
                        tint = Muted
                    )
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                enabled = busy.isBlank() && config.isReady,
                onClick = {
                    busy = "test"
                    status = ""
                    scope.launch {
                        try {
                            val probe = MareaApi.test(config)
                            if (probe.workingBaseUrl != null) {
                                config = config.copy(baseUrl = probe.workingBaseUrl)
                                saved = false
                            }
                            status = probe.message
                        } catch (error: Exception) {
                            status = error.message ?: "测试失败"
                        } finally {
                            busy = ""
                        }
                    }
                }
            ) { Text(if (busy == "test") "测试中…" else "测试连接", color = Ink) }
            Spacer(Modifier.width(10.dp))
            Text(status, color = Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))
        Spacer(Modifier.height(14.dp))
        Text("生成参数", color = Muted, fontSize = 11.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                config.temperature.toString(),
                { config = config.copy(temperature = it.toFloatOrNull() ?: config.temperature); saved = false },
                Modifier.weight(1f),
                label = { Text("温度") },
                singleLine = true
            )
            OutlinedTextField(
                if (config.maxTokens == 0) "" else config.maxTokens.toString(),
                { config = config.copy(maxTokens = it.toIntOrNull() ?: 0); saved = false },
                Modifier.weight(1f),
                label = { Text("max_tokens") },
                singleLine = true
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                config.contextLimit.toString(),
                { config = config.copy(contextLimit = it.toIntOrNull() ?: config.contextLimit); saved = false },
                Modifier.weight(1f),
                label = { Text("上下文条数") },
                singleLine = true
            )
            OutlinedTextField(
                config.timeoutSec.toString(),
                { config = config.copy(timeoutSec = it.toIntOrNull() ?: config.timeoutSec); saved = false },
                Modifier.weight(1f),
                label = { Text("超时（秒）") },
                singleLine = true
            )
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            systemPrompt,
            { systemPrompt = it; saved = false },
            Modifier.fillMaxWidth(),
            label = { Text("角色设定（system prompt）") },
            placeholder = { Text("你是谁、怎么说话、什么不能做。这段每次都会先发给模型。") },
            minLines = 4,
            maxLines = 10
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                MareaApi.save(context, config)
                MareaApi.saveSystemPrompt(context, systemPrompt.trim())
                saved = true
            },
            enabled = config.baseUrl.isNotBlank() && config.model.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text(if (saved) "已保存" else "保存设置") }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
fun SettingsHomeScreen(
    onNavigate: (com.marea.android.core.navigation.MareaDestination) -> Unit = {},
    onOpenProfileEditor: () -> Unit = {},
    profileName: String = "Your name",
    profileAvatarUri: String? = null,
    onAvatarClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val design = MareaLivePreview.tokens
    val prefs = remember { context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE) }
    var modelName by remember { mutableStateOf(prefs.getString("model_name", null).orEmpty()) }
    LaunchedEffect(Unit) { modelName = prefs.getString("model_name", null).orEmpty() }

    Column(
        Modifier.fillMaxSize().background(design.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = design.horizontalPadding.dp)
    ) {
        Spacer(Modifier.height(20.dp))
        PersonalProfileHeader(
            name = profileName,
            avatarUri = profileAvatarUri,
            onAvatarClick = onAvatarClick,
            onEditClick = onOpenProfileEditor
        )
        Spacer(Modifier.height(design.profileSectionGap.dp))
        HorizontalDivider(color = design.line, thickness = 1.dp)
        Spacer(Modifier.height(22.dp))

        SettingsGroupLabel("偏好")
        Spacer(Modifier.height(7.dp))
        SettingsRow("外观与主题", onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.SETTINGS_APPEARANCE) })
        SettingsRow("聊天设置", onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.SETTINGS_CHAT) })

        Spacer(Modifier.height(design.groupGap.dp))
        SettingsGroupLabel("智能与数据")
        Spacer(Modifier.height(7.dp))
        SettingsRow("记忆与数据", onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.SETTINGS_MEMORY) })
        SettingsRow("模型与 API", detail = modelName.ifBlank { "尚未配置" }, onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.CHAT_MODEL_SETTINGS) })
        SettingsRow("连接与工具", onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.SETTINGS_CONNECTIONS) })

        Spacer(Modifier.height(design.groupGap.dp))
        SettingsGroupLabel("应用")
        Spacer(Modifier.height(7.dp))
        SettingsRow("通知与后台", onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.SETTINGS_NOTIFICATIONS) })
        SettingsRow("隐私与安全", onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.SETTINGS_PRIVACY) })
        SettingsRow("存储与缓存", onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.SETTINGS_STORAGE) })
        SettingsRow("关于 MAREA", onClick = { onNavigate(com.marea.android.core.navigation.MareaDestination.SETTINGS_ABOUT) })
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SettingsGroupLabel(title: String) {
    val design = MareaLivePreview.tokens
    Text(
        title,
        color = design.muted,
        fontSize = 12.sp,
        letterSpacing = 1.2.sp,
        fontFamily = FontFamily.Serif
    )
}

@Composable
private fun PersonalProfileHeader(
    name: String,
    avatarUri: String?,
    onAvatarClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val context = LocalContext.current
    val design = MareaLivePreview.tokens
    val bitmap = produceState<android.graphics.Bitmap?>(initialValue = null, avatarUri) {
        value = if (avatarUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(avatarUri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(design.profileAvatarSize.dp).clip(CircleShape)
                .background(design.line).clickable(onClick = onAvatarClick),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap.value != null) {
                Image(
                    bitmap = bitmap.value!!.asImageBitmap(),
                    contentDescription = "个人头像",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(name.trim().firstOrNull()?.uppercase() ?: "M", color = design.muted, fontFamily = FontFamily.Serif, fontSize = (design.profileAvatarSize * 0.4f).sp)
            }
        }
        Spacer(Modifier.width(20.dp))
        Row(
            Modifier.weight(1f).height(design.profileAvatarSize.dp).clickable(onClick = onEditClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(name, color = design.ink, fontSize = design.profileNameSize.sp, fontFamily = FontFamily.Serif, maxLines = 1)
                Spacer(Modifier.height(7.dp))
                Text("个人资料", color = design.muted, fontSize = 13.sp, letterSpacing = 0.3.sp)
            }
            Text("›", color = Color(0xFFAAAAAA), fontSize = 25.sp)
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    detail: String? = null,
    onClick: () -> Unit
) {
    val design = MareaLivePreview.tokens
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (detail.isNullOrBlank()) design.rowHeight.dp else (design.rowHeight + 8).dp)
            .clickable(onClick = onClick).padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(title, color = design.ink, fontSize = 16.sp, fontFamily = FontFamily.Serif)
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(detail, color = design.muted, fontSize = 12.sp)
            }
        }
        Text("›", color = design.muted, fontSize = 23.sp)
    }
}
