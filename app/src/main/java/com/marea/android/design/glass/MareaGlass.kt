package com.marea.android.design.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * 全局液态玻璃底：极淡的冷灰渐变 + 几团柔光，
 * 让透明玻璃卡片有东西可透。
 */
@Composable
fun MareaGlassWallpaper(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFFF3F5F8), Color(0xFFEDF0F4), Color(0xFFF7F7F9))
            )
        )
        drawCircle(
            color = Color(0x40C9D8E8),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.05f, size.height * 0.08f)
        )
        drawCircle(
            color = Color(0x33B9C9DA),
            radius = size.width * 0.65f,
            center = Offset(size.width * 1.02f, size.height * 0.38f)
        )
        drawCircle(
            color = Color(0x2ED8D4CC),
            radius = size.width * 0.75f,
            center = Offset(size.width * 0.25f, size.height * 0.95f)
        )
        drawCircle(
            color = Color(0x26FFFFFF),
            radius = size.width * 0.5f,
            center = Offset(size.width * 0.7f, size.height * 0.68f)
        )
    }
}

/** 液态玻璃卡片：外阴影 + 圆角裁切 + 半透明白 + 上亮下暗高光 + 渐变白边。 */
fun Modifier.mareaGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    tint: Float = 0.56f
): Modifier = this
    .shadow(
        10.dp,
        shape,
        clip = false,
        ambientColor = Color(0x1F3A4250),
        spotColor = Color(0x163A4250)
    )
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = tint),
                Color.White.copy(alpha = (tint * 0.66f).coerceAtLeast(0.2f))
            )
        )
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.30f))
        ),
        shape
    )
