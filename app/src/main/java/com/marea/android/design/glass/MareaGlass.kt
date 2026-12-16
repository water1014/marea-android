package com.marea.android.design.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asImageBitmap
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
/** 全 app 的外观设置（在 app 设置的「外观与主题」里改，影响所有页面）。 */
var mareaAppBgUri by mutableStateOf<String?>(null)
var mareaAppTone by mutableStateOf(0)
var mareaAppMaterial by mutableStateOf(0)
val MareaAppMaterials = listOf("液态玻璃", "磨砂", "清透", "实体白卡")
val MareaAppTones = listOf("雾白", "淡蓝", "淡粉", "淡灰")
private val ToneTriples = listOf(
    Triple(0xFFF3F5F8, 0xFFEDF0F4, 0xFFF7F7F9),
    Triple(0xFFEAF2FB, 0xFFE2ECF7, 0xFFF2F6FB),
    Triple(0xFFFBF0F3, 0xFFF7E9EE, 0xFFFCF5F6),
    Triple(0xFFF2F2F2, 0xFFE8E8E8, 0xFFF6F6F6)
)

/**
 * 全局液态玻璃底：极淡的冷灰渐变 + 几团柔光。
 * 这一层会被 layerBackdrop 录进 GraphicsLayer，供所有玻璃卡片做真实折射/模糊。
 */
@Composable
fun MareaGlassWallpaper(modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bgUri = mareaAppBgUri
    val bitmap = if (bgUri.isNullOrBlank()) null else androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, bgUri) {
        value = with(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(android.net.Uri.parse(bgUri))?.use { android.graphics.BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }.value
    val tone = ToneTriples.getOrElse(mareaAppTone) { ToneTriples[0] }
    if (bitmap != null) {
        androidx.compose.foundation.Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop
        )
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.30f))
        )
        return
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(Color(tone.first), Color(tone.second), Color(tone.third))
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
    if (mareaAppMaterial == 3) {
        return this
            .shadow(4.dp, shape, clip = false, ambientColor = Color(0x143A4250), spotColor = Color(0x103A4250))
            .clip(shape)
            .background(Color.White)
            .border(1.dp, Color(0xFFF0F0F0), shape)
    }
    if (backdrop != null) {
        return this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                when (mareaAppMaterial) {
                    1 -> blur(8f.dp.toPx())
                    2 -> {
                        blur(2f.dp.toPx())
                        lens(6f.dp.toPx(), 12f.dp.toPx())
                    }
                    else -> {
                        vibrancy()
                        blur(2f.dp.toPx())
                        lens(10f.dp.toPx(), 22f.dp.toPx())
                    }
                }
            },
            onDrawSurface = {
                val alpha = when (mareaAppMaterial) {
                    1 -> 0.32f
                    2 -> 0.08f
                    else -> (tint * 0.36f).coerceIn(0f, 1f)
                }
                drawRect(Color.White.copy(alpha = alpha))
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