package com.marea.android.features.chat

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.theme.MareaSerif
import kotlin.math.abs

private val MemCream = Color(0xFFFFFFFF)
private val MemInk = Color(0xFF1C1C1C)
private val MemMuted = Color(0xFF969696)
private val MemLine = Color(0xFFE8E8E8)

@Composable
fun MareaMemoryScreen(onBack: () -> Unit = {}) {
    val pager = rememberPagerState(pageCount = { 3 })

    Column(Modifier.fillMaxSize().background(MemCream)) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().height(210.dp),
            contentPadding = PaddingValues(horizontal = 62.dp),
            pageSpacing = 10.dp
        ) { index ->
            val pageOffset = (pager.currentPage - index) + pager.currentPageOffsetFraction
            val scale = 1f - (abs(pageOffset) * 0.16f).coerceIn(0f, 0.16f)
            Surface(
                Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = 0.55f + (1f - abs(pageOffset).coerceIn(0f, 1f)) * 0.45f
                },
                shape = RoundedCornerShape(22.dp),
                color = when (index) {
                    0 -> Color(0xFFF2F2F2)
                    1 -> Color(0xFFEAEAEA)
                    else -> Color(0xFFF4F4F4)
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "OUR MOMENTS",
                        fontSize = 10.sp,
                        letterSpacing = 2.4.sp,
                        color = Color(0xFF8A8A8A)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = MemLine)

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("MEMO", fontSize = 9.sp, letterSpacing = 1.8.sp, color = MemMuted)
                Spacer(Modifier.height(6.dp))
                Text("0", fontSize = 40.sp, fontFamily = MareaSerif, color = MemInk)
                Spacer(Modifier.height(10.dp))
                Text("THIS WEEK  0", fontSize = 9.sp, letterSpacing = 1.4.sp, color = MemMuted)
            }
            Canvas(Modifier.size(76.dp)) {
                val stroke = 7.dp.toPx()
                val inset = stroke / 2f
                drawArc(
                    color = Color(0xFFD8D8D8),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFFB8B8B8),
                    startAngle = -90f,
                    sweepAngle = 8f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }

        HorizontalDivider(color = MemLine)
        Spacer(Modifier.height(16.dp))
        Text(
            "Recent Memories",
            Modifier.padding(horizontal = 22.dp),
            fontSize = 17.sp,
            fontFamily = MareaSerif,
            fontStyle = FontStyle.Italic,
            color = MemInk
        )
        Spacer(Modifier.height(10.dp))

        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
            listOf(
                "\u5173\u7CFB" to "",
                "\u5173\u952E" to "",
                "\u751F\u6D3B" to ""
            ).forEach { (label, date) ->
                Row(
                    Modifier.fillMaxWidth().height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, fontSize = 14.sp, fontFamily = MareaSerif, color = Color(0xFF7A7A7A))
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (date.isBlank()) "\u2014" else date,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = MemMuted
                    )
                }
                HorizontalDivider(color = MemLine)
            }
            Spacer(Modifier.height(26.dp))
            Text(
                "\u8FD8\u6CA1\u6709\u8BB0\u5FC6\u3002\u804A\u5929\u91CC\u91CD\u8981\u7684\u4E1C\u897F\u4F1A\u5148\u6536\u5728\u8FD9\u91CC\u3002",
                fontSize = 12.sp,
                lineHeight = 20.sp,
                color = Color(0xFFB0B0B0)
            )
        }
    }
}
