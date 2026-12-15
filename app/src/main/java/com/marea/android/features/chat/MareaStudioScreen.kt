package com.marea.android.features.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.theme.MareaSerif

private val StudioInk = Color(0xFF1A1A1A)
private val StudioMuted = Color(0xFF8C8C8C)
private val StudioLine = Color(0xFFE8E8E8)

@Composable
fun MareaStudioScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(MareaChatStyleStore.source) }
    var note by remember { mutableStateOf("") }
    val parsed = runCatching { MareaChatStyleParser.parse(text) }.getOrNull()

    Column(
        Modifier.fillMaxSize().background(Color.White).imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("‹  返回", color = StudioInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("美化 · 聊天样式", color = StudioInk, fontFamily = MareaSerif, fontSize = 17.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                MareaChatStyleStore.save(context, text)
                note = "已保存，回聊天页就生效"
            }) { Text("保存", color = StudioInk, fontSize = 15.sp) }
        }
        Text("预览", color = StudioMuted, fontSize = 11.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        if (parsed != null) {
            Column(Modifier.fillMaxWidth()) {
                PreviewBubble("好啊，那我先看一会儿书。", parsed.assistant, false)
                Spacer(Modifier.height(8.dp))
                PreviewBubble("我能不能裸考", parsed.user, true)
                Spacer(Modifier.height(8.dp))
                PreviewBubble("你想得美。", parsed.assistant, false)
            }
        } else {
            Text("样式写错了，预览不了", color = Color(0xFFB0492F), fontSize = 12.sp)
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = StudioLine)
        Spacer(Modifier.height(10.dp))
        Text("样式源码", color = StudioMuted, fontSize = 11.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF6F5F2)) {
            BasicTextField(
                value = text,
                onValueChange = { text = it; note = "" },
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                textStyle = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, color = Color(0xFF33322F), fontFamily = FontFamily.Monospace),
                minLines = 16
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(note, color = StudioMuted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(
                "恢复默认",
                Modifier.clickable {
                    text = MareaChatStyleParser.defaultSource
                    note = "已恢复默认，记得保存"
                }.padding(8.dp),
                color = StudioMuted,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "可用选择器：.bubble-user / .bubble-assistant / .meta\n" +
                "可用属性：background, color, radius, padding, font-size, line-height, max-width, shadow；" +
                ".meta 里还有 name-size, name-color, time-size, time-color, line-color, avatar-size, avatar-radius, show-avatar",
            color = StudioMuted,
            fontSize = 10.sp,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun PreviewBubble(text: String, style: ChatBubbleStyle, alignEnd: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            Modifier.widthIn(max = 260.dp),
            shape = RoundedCornerShape(style.radius.dp),
            color = style.background,
            shadowElevation = style.shadow.dp
        ) {
            Text(
                text,
                Modifier.padding(horizontal = style.paddingH.dp, vertical = style.paddingV.dp),
                fontSize = style.fontSize.sp,
                lineHeight = style.lineHeight.sp,
                color = style.text,
                fontFamily = MareaSerif
            )
        }
    }
}
