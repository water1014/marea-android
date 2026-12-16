package com.marea.android.features.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Ink = Color(0xFF1A1A1A)
private val Muted = Color(0xFF8C8C8C)
private val GroupGray = Color(0xFF9A9A9A)
private val CardEdge = Color(0xFFF0F0F0)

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
            .padding(horizontal = 18.dp)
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
            fontSize = 11.sp,
            modifier = Modifier.padding(start = 6.dp, bottom = 14.dp)
        )

        ModelGroupLabel("CONNECTION")
        ModelCard {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MareaProvider.values().forEach { provider ->
                        val active = config.provider == provider
                        Surface(
                            modifier = Modifier.weight(1f).clickable {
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
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) Ink else Color(0xFFF2F2F2)
                        ) {
                            Box(Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    provider.label,
                                    fontSize = 12.sp,
                                    color = if (active) Color.White else Ink,
                                    fontFamily = FontFamily.Serif
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    config.baseUrl,
                    { config = config.copy(baseUrl = it); saved = false },
                    Modifier.fillMaxWidth(),
                    label = { Text("API 地址") },
                    placeholder = { Text("https://api.example.com/v1") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        config.model,
                        { config = config.copy(model = it); saved = false },
                        Modifier.weight(1f),
                        label = { Text("模型") },
                        placeholder = { Text("deepseek-chat") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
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
                    ) { Text(if (busy == "models") "拉取中…" else "拉取", color = Ink, fontSize = 13.sp) }
                }
                if (models.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFAFAFA)) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            models.take(40).forEach { id ->
                                val selected = id == config.model
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable { config = config.copy(model = id); saved = false }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        id,
                                        Modifier.weight(1f),
                                        fontSize = 13.sp,
                                        color = if (selected) Ink else Muted,
                                        fontFamily = FontFamily.Serif
                                    )
                                    if (selected) {
                                        Text("已选", fontSize = 10.sp, color = Ink)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    config.apiKey,
                    { config = config.copy(apiKey = it); saved = false },
                    Modifier.fillMaxWidth(),
                    label = { Text("API Key") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                    ) { Text(if (busy == "test") "测试中…" else "测试连接", color = Ink, fontSize = 13.sp) }
                    Spacer(Modifier.width(6.dp))
                    Text(status, color = Muted, fontSize = 11.sp)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        ModelGroupLabel("GENERATION")
        ModelCard {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        config.temperature.toString(),
                        { config = config.copy(temperature = it.toFloatOrNull() ?: config.temperature); saved = false },
                        Modifier.weight(1f),
                        label = { Text("温度") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        if (config.maxTokens == 0) "" else config.maxTokens.toString(),
                        { config = config.copy(maxTokens = it.toIntOrNull() ?: 0); saved = false },
                        Modifier.weight(1f),
                        label = { Text("max_tokens") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        config.contextLimit.toString(),
                        { config = config.copy(contextLimit = it.toIntOrNull() ?: config.contextLimit); saved = false },
                        Modifier.weight(1f),
                        label = { Text("上下文条数") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        config.timeoutSec.toString(),
                        { config = config.copy(timeoutSec = it.toIntOrNull() ?: config.timeoutSec); saved = false },
                        Modifier.weight(1f),
                        label = { Text("超时（秒）") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        ModelGroupLabel("PERSONA")
        ModelCard {
            Column(Modifier.padding(14.dp)) {
                OutlinedTextField(
                    systemPrompt,
                    { systemPrompt = it; saved = false },
                    Modifier.fillMaxWidth(),
                    label = { Text("角色设定（system prompt）") },
                    placeholder = { Text("你是谁、怎么说话、什么不能做。这段每次都会先发给模型。") },
                    minLines = 4,
                    maxLines = 10,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                MareaApi.save(context, config)
                MareaApi.saveSystemPrompt(context, systemPrompt.trim())
                saved = true
            },
            enabled = config.baseUrl.isNotBlank() && config.model.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text(if (saved) "已保存" else "保存设置", fontSize = 15.sp) }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ModelGroupLabel(title: String) {
    Text(
        title,
        color = GroupGray,
        fontSize = 10.sp,
        letterSpacing = 1.8.sp,
        fontFamily = FontFamily.Serif,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun ModelCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, CardEdge)
    ) {
        Column(content = content)
    }
}