package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class MareaRelease(val version: String, val date: String, val notes: List<String>)

object MareaChangelog {
    val releases: List<MareaRelease> = listOf(
        MareaRelease(
            "0.2.0", "2026-12-16", listOf(
                "流式输出：回复逐字上屏，思考链同步展开",
                "聊天气泡样式支持自定义（聊天管理 → 聊天样式）",
                "聊天页重做：方形头像、斜体衬线名字、时间戳虚线、可折叠思考链",
                "聊天顶栏与输入栏改渐变磨砂，壁纸铺满整屏",
                "模型与 API：服务商预设、拉取模型、测试连接（地址不通会自动试并改好）",
                "OpenCode Go 默认地址 /zen/go/v1，请求头已内置，不用自己填",
                "生成参数：温度、max_tokens、上下文条数、超时",
                "记忆页（左右滑动卡册，黑白配色）",
                "设置页改卡片分组列表；侧栏纯英文 + 中文小注",
                "固定 debug 签名，可直接覆盖安装",
                "底部悬浮 dock 已移除（有侧栏，不需要底栏）"
            )
        ),
        MareaRelease(
            "0.1.0", "2026-12-15", listOf(
                "初版：聊天、侧栏、设置与基础页面骨架"
            )
        )
    )

    fun latest(): MareaRelease = releases.first()
    fun of(version: String): MareaRelease = releases.firstOrNull { it.version == version } ?: latest()
}

fun mareaVersionName(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0" }
        .getOrDefault("0.0.0")

private val ClInk = Color(0xFF1A1A1A)
private val ClMuted = Color(0xFF8C8C8C)
private val ClBg = Color(0xFFFFFFFF)
private val ClCard = Color(0xFFFFFFFF)

@Composable
fun MareaChangelogScreen(onBack: () -> Unit = {}) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val current = mareaVersionName(context)
    Column(
        Modifier.fillMaxSize().background(ClBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("‹  返回", color = ClInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("更新说明", color = ClInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }
        Spacer(Modifier.height(6.dp))
        MareaChangelog.releases.forEach { release ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = ClCard,
                shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF0F0F0))
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "v" + release.version,
                            color = ClInk,
                            fontFamily = FontFamily.Serif,
                            fontSize = 16.sp
                        )
                        if (release.version == current) {
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFF0F0F0)) {
                                Text(
                                    "当前",
                                    color = Color(0xFF6E6C66),
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text(release.date, color = ClMuted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    release.notes.forEach { note ->
                        Row(Modifier.padding(bottom = 6.dp)) {
                            Box(
                                Modifier.padding(top = 7.dp).size(4.dp).clip(CircleShape)
                                    .background(Color(0xFFB6B4AE))
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(note, color = Color(0xFF3A3A36), fontSize = 13.sp, lineHeight = 20.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}
