package com.marea.android.design.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/** 全局 backdrop 源（由 MareaApp 提供，来自最底层的玻璃底图那一层）。 */
val LocalMareaBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * 全局液态玻璃底：极淡的冷灰渐变 + 几团柔光。
 * 这一层会被 layerBackdrop 录进 GraphicsLayer，供所有玻璃卡片做真实折射/模糊。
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

/**
 * 液态玻璃卡片（Kyant 的 Backdrop 库）：
 * vibrancy 提亮 + blur 模糊背后内容 + lens 边缘折射 + 自带高光与投影，
 * 再叠一层很薄的白色染色。
 * 没有 backdrop 时退回纯渐变卡片，保证不会崩。
 */
@Composable
fun Modifier.mareaGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    tint: Float = 0.56f
): Modifier {
    val backdrop = LocalMareaBackdrop.current
    if (backdrop != null) {
        return this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(2f.dp.toPx())
                lens(10f.dp.toPx(), 22f.dp.toPx())
            },
            onDrawSurface = {
                drawRect(Color.White.copy(alpha = (tint * 0.36f).coerceIn(0f, 1f)))
            }
        )
    }
    return this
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
}