package com.marea.android.features.chat

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
private val SettingsLine = Color(0xFFE8E8E8)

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

    Column(Modifier.fillMaxSize().background(Color.White).padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = SettingsInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(title, color = SettingsInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }

        when (destination) {
            MareaDestination.SETTINGS_APPEARANCE -> {
                SectionRow("聊天壁纸") { onNavigate(MareaDestination.CHAT_MANAGEMENT) }
            }
            MareaDestination.SETTINGS_CHAT -> {
                SectionRow("聊天管理") { onNavigate(MareaDestination.CHAT_MANAGEMENT) }
                HorizontalDivider(color = SettingsLine)
                SectionRow("聊天模型") { onNavigate(MareaDestination.CHAT_MODEL_SETTINGS) }
            }
            MareaDestination.SETTINGS_MEMORY -> {
                SectionRow("长期记忆") { onNavigate(MareaDestination.ARCHIVE) }
                HorizontalDivider(color = SettingsLine)
                SectionRow("世界书与资料库") { onNavigate(MareaDestination.LIBRARY) }
            }
            MareaDestination.SETTINGS_CONNECTIONS -> {
                SectionRow("模型与 API") { onNavigate(MareaDestination.CHAT_MODEL_SETTINGS) }
                HorizontalDivider(color = SettingsLine)
                SectionRow("MCP 与工具") { onNavigate(MareaDestination.CONSOLE) }
            }
            MareaDestination.SETTINGS_NOTIFICATIONS -> {
                SectionRow("系统通知权限") {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                    }
                }
                HorizontalDivider(color = SettingsLine)
                SectionRow("应用后台运行设置") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }
                }
            }
            MareaDestination.SETTINGS_PRIVACY -> {
                SectionRow("应用权限管理") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }
                }
            }
            MareaDestination.SETTINGS_STORAGE -> {
                SectionRow("缓存占用", detail = cacheSize, showArrow = false, enabled = false) {}
                HorizontalDivider(color = SettingsLine)
                SectionRow("清理缓存", detail = if (cacheCleared) "已清理" else "仅清理可重新生成的临时文件", action = "清理") {
                    runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
                    cacheSize = readableSize(context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() })
                    cacheCleared = true
                }
            }
            MareaDestination.SETTINGS_ABOUT -> {
                SectionRow("更新说明", detail = "v" + versionName) { onNavigate(MareaDestination.CHANGELOG) }
                HorizontalDivider(color = SettingsLine)
                SectionRow("MAREA", detail = "版本 $versionName", showArrow = false) {}
            }
            else -> Unit
        }
    }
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
        Modifier.fillMaxWidth().heightIn(min = 60.dp).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(title, color = SettingsInk, fontSize = 16.sp, fontFamily = FontFamily.Serif)
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(detail, color = SettingsMuted, fontSize = 12.sp)
            }
        }
        if (action != null) Text(action, color = SettingsMuted, fontSize = 13.sp)
        else if (showArrow) Text("›", color = SettingsMuted, fontSize = 22.sp)
    }
}

private fun readableSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb)
    return String.format(Locale.getDefault(), "%.1f MB", kb / 1024.0)
}
