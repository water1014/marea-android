package com.marea.android.features.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.theme.MareaSerif

@Composable
fun MareaAppearanceScreen() {
    Column(Modifier.fillMaxSize().background(Color.White).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(22.dp))
        Text("APP WIDE", fontSize = 9.sp, letterSpacing = 1.8.sp, color = Color(0xFF9A9A9A))
        Spacer(Modifier.height(14.dp))
        InfoRow("全局配色", "默认（黑白）")
        HorizontalDivider(color = Color(0xFFEDEDED))
        InfoRow("字体", "衬线 \u00B7 Noto Serif")
        HorizontalDivider(color = Color(0xFFEDEDED))
        InfoRow("深色模式", "尚未支持")
        Spacer(Modifier.height(22.dp))
        Text(
            "\u804A\u5929\u6C14\u6CE1\u3001\u5934\u50CF\u8FD9\u4E9B\u6539\u5728\u804A\u5929\u7684\u300C\u66F4\u591A\u300D\u91CC\u6539\u3002",
            fontSize = 12.sp,
            lineHeight = 20.sp,
            color = Color(0xFFB2B2B2)
        )
    }
}

@Composable
private fun InfoRow(title: String, detail: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Text(title, fontSize = 15.sp, fontFamily = MareaSerif, color = Color(0xFF1A1A1A))
        Spacer(Modifier.weight(1f))
        Text(detail, fontSize = 12.sp, color = Color(0xFF9A9A9A))
    }
}
