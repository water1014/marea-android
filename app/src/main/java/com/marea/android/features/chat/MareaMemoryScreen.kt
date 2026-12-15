package com.marea.android.features.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.theme.MareaSerif

private val MemInk = Color(0xFF1A1A1A)
private val MemMuted = Color(0xFF9A9892)
private val MemLine = Color(0xFFEDEBE5)

private data class MemCategory(val mark: String, val label: String, val count: Int)

@Composable
fun MareaMemoryScreen(onBack: () -> Unit = {}) {
    val pager = rememberPagerState(pageCount = { 3 })
    val categories = listOf(
        MemCategory("\u2661", "关系", 0),
        MemCategory("\u26A1", "关键", 0),
        MemCategory("\u2263", "剧情", 0),
        MemCategory("\u263E", "生活", 0),
        MemCategory("\u2726", "纪念日", 0)
    )

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "\u2039",
                Modifier.clickable(onClick = onBack).padding(end = 14.dp),
                fontSize = 26.sp,
                color = MemInk
            )
            Text("Memory", fontSize = 20.sp, fontFamily = MareaSerif, color = MemInk)
            Spacer(Modifier.weight(1f))
            Text("\uFF0B", fontSize = 20.sp, color = MemMuted)
        }

        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().height(188.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 54.dp),
            pageSpacing = 12.dp
        ) { page ->
            Surface(
                Modifier.fillMaxSize(),
                shape = RoundedCornerShape(24.dp),
                color = when (page) {
                    0 -> Color(0xFFF2F0EA)
                    1 -> Color(0xFFEDEFF1)
                    else -> Color(0xFFF3EDEE)
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "OUR MOMENTS",
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        color = Color(0xFF8E8C86)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(3) { index ->
                Box(
                    Modifier.padding(horizontal = 3.dp).size(if (index == pager.currentPage) 7.dp else 5.dp)
                        .background(
                            if (index == pager.currentPage) MemInk else Color(0xFFD7D5CF),
                            CircleShape
                        )
                )
            }
        }
        Spacer(Modifier.height(18.dp))

        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            StatCell("0", "TOTAL", Modifier.weight(1f))
            StatCell("0", "PINNED", Modifier.weight(1f))
            StatCell("0", "PENDING", Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MemLine)

        categories.forEach { item ->
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(Modifier.size(28.dp), shape = RoundedCornerShape(9.dp), color = Color(0xFFF5F4F0)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(item.mark, fontSize = 13.sp, color = MemMuted)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(item.label, fontSize = 15.sp, fontFamily = MareaSerif, color = MemInk)
                Spacer(Modifier.weight(1f))
                Text(item.count.toString(), fontSize = 14.sp, fontFamily = MareaSerif, color = MemMuted)
            }
            HorizontalDivider(color = MemLine, modifier = Modifier.padding(start = 58.dp))
        }

        Spacer(Modifier.height(46.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(Modifier.size(52.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFFF5F4F0)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("\u2014", color = Color(0xFFB8B6B0), fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("暂无记忆", fontSize = 15.sp, fontFamily = MareaSerif, color = MemMuted)
            Spacer(Modifier.height(8.dp))
            Text(
                "聊天中的重要内容会自动提取为记忆，你也可以手动添加",
                fontSize = 12.sp,
                lineHeight = 19.sp,
                color = Color(0xFFB5B3AD)
            )
        }
    }
}

@Composable
private fun StatCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(value, fontSize = 24.sp, fontFamily = MareaSerif, fontWeight = FontWeight.Medium, color = MemInk)
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 9.sp, letterSpacing = 1.6.sp, color = MemMuted)
    }
}
