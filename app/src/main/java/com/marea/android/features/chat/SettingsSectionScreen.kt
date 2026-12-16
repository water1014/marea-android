package com.marea.android.features.chat

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.core.navigation.MareaDestination
import java.util.Locale

private val SettingsInk = Color(0xFF1A1A1A)
private val SettingsMuted = Color(0xFF8C8C8C)
private val SettingsLine = Color(0xFFEFEFEF)
private val SettingsBg = Color(0xFFFFFFFF)
private val SettingsCardBg = Color(0xFFFFFFFF)

@Composable
fun SettingsSectionScreen(
    destination: MareaDestination,
    onBack: () -> Unit,
    onNavigate: (MareaDestination) -> Unit
) {
    val context = LocalContext.current
    var cacheSize by remember { mutableStateOf(readableSize(context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() })) }
    var cacheCleared by remember { mutableStateOf(false) }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "—" }.getOrDefault("—")
    }
    val title = when (destination) {
        MareaDestination.SETTINGS_APPEARANCE -> "外观与主题"
        MareaDestination.SETTINGS_CHAT -> "聊天设置"
        MareaDestination.SETTINGS_MEMORY -> "记忆与数据"
        MareaDestination.SETTINGS_CONNECTIONS -> "连接与工具"
        MareaDestination.SETTINGS_NOTIFICATIONS -> "通知与后台"
        MareaDestination.SETTINGS_PRIVACY -> "隐私与安全"
        MareaDestination.SETTINGS_STORAGE -> "存储与缓存"
        MareaDestination.SETTINGS_ABOUT -> "关于 MAREA"
        else -> "设置"
    }
    Column(Modifier.fillMaxSize().background(SettingsBg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(58.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = SettingsInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(title, color = SettingsInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            SettingsCardBox {
                when (destination) {
                    MareaDestination.SETTINGS_APPEARANCE -> {
                        SectionRow("聊天壁纸") { onNavigate(MareaDestination.CHAT_MANAGEMENT) }
                    }
                    MareaDestination.SETTINGS_CHAT -> {
                        SectionRow("聊天管理") { onNavigate(MareaDestination.CHAT_MANAGEMENT) }
                        SettingsCardDivider()
                        SectionRow("聊天模型") { onNavigate(MareaDestination.CHAT_MODEL_SETTINGS) }
                    }
                    MareaDestination.SETTINGS_MEMORY -> {
                        SectionRow("长期记忆") { onNavigate(MareaDestination.ARCHIVE) }
                        SettingsCardDivider()
                        SectionRow("世界书与资料库") { onNavigate(MareaDestination.LIBRARY) }
                    }
                    MareaDestination.SETTINGS_CONNECTIONS -> {
                        SectionRow("模型与 API") { onNavigate(MareaDestination.CHAT_MODEL_SETTINGS) }
                        SettingsCardDivider()
                        SectionRow("MCP 与工具") { onNavigate(MareaDestination.CONSOLE) }
                    }
                    MareaDestination.SETTINGS_NOTIFICATIONS -> {
                        SectionRow("系统通知权限") {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                )
                            }
                        }
                        SettingsCardDivider()
                        SectionRow("应用后台运行设置") {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                                )
                            }
                        }
                    }
                    MareaDestination.SETTINGS_PRIVACY -> {
                        SectionRow("应用权限管理") {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                                )
                            }
                        }
                    }
                    MareaDestination.SETTINGS_STORAGE -> {
                        SectionRow("缓存占用", detail = cacheSize, showArrow = false, enabled = false) {}
                        SettingsCardDivider()
                        SectionRow("清理缓存", detail = if (cacheCleared) "已清理" else "仅清理可重新生成的临时文件", action = "清理") {
                            runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
                            cacheSize = readableSize(context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() })
                            cacheCleared = true
                        }
                    }
                    MareaDestination.SETTINGS_ABOUT -> {
                        SectionRow("更新说明", detail = "v" + versionName) { onNavigate(MareaDestination.CHANGELOG) }
                        SettingsCardDivider()
                        SectionRow("MAREA", detail = "版本 $versionName", showArrow = false) {}
                    }
                    else -> Unit
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsCardBox(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SettingsCardBg,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsCardDivider() {
    Box(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp).height(1.dp)
            .background(SettingsLine)
    )
}

@Composable
private fun SectionRow(
    title: String,
    detail: String? = null,
    action: String? = null,
    showArrow: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsInk, fontSize = 15.sp, fontFamily = FontFamily.Serif)
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(detail, color = SettingsMuted, fontSize = 11.sp)
            }
        }
        if (action != null) Text(action, color = SettingsMuted, fontSize = 13.sp)
        else if (showArrow) Text("›", color = Color(0xFFBDBDBD), fontSize = 22.sp)
    }
}

private fun readableSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb)
    return String.format(Locale.getDefault(), "%.1f MB", kb / 1024.0)
}