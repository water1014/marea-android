package com.marea.android.features.chat

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.glass.MareaAppTones
import com.marea.android.design.glass.MareaAppMaterials
import com.marea.android.design.glass.mareaAppMaterial
import com.marea.android.design.glass.mareaAppBgUri
import com.marea.android.design.glass.mareaAppTone
import com.marea.android.design.glass.mareaGlass

private val ApInk = Color(0xFF1A1A1A)
private val ApMuted = Color(0xFF8C8C8C)

/** App 设置 → 外观与主题：改的是整个 app（所有页面的玻璃底图/色调），不是聊天气泡。 */
@Composable
fun AppAppearanceSection() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("marea_app", Context.MODE_PRIVATE)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            prefs.edit().putString("bg_uri", uri.toString()).apply()
            mareaAppBgUri = uri.toString()
        }
    }

    Column(Modifier.fillMaxWidth()) {
        ApLabel("GLOBAL BACKGROUND")
        Spacer(Modifier.height(8.dp))
        ApCard {
            ApRow(
                title = "全 app 背景图",
                detail = if (mareaAppBgUri.isNullOrBlank()) "未设置，用色调渐变" else "已设置，所有页面共用",
                action = if (mareaAppBgUri.isNullOrBlank()) "选择图片" else null,
                onClick = { picker.launch(arrayOf("image/*")) }
            )
            if (!mareaAppBgUri.isNullOrBlank()) {
                ApDivider()
                ApRow(
                    title = "恢复默认背景",
                    detail = "去掉背景图，回到色调渐变",
                    action = "恢复",
                    onClick = {
                        prefs.edit().remove("bg_uri").apply()
                        mareaAppBgUri = null
                    }
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        ApLabel("GLOBAL TONE")
        Spacer(Modifier.height(8.dp))
        ApCard {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)) {
                Text("整体色调", color = ApInk, fontSize = 15.sp, fontFamily = FontFamily.Serif)
                Spacer(Modifier.height(3.dp))
                Text("玻璃卡片背后的底色，全 app 生效", color = ApMuted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MareaAppTones.forEachIndexed { index, name ->
                        val selected = mareaAppTone == index
                        Box(
                            Modifier.weight(1f).height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) ApInk else Color(0xFFF2F2F2))
                                .clickable {
                                    mareaAppTone = index
                                    prefs.edit().putInt("tone", index).apply()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                name,
                                color = if (selected) Color.White else ApInk,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        ApLabel("MATERIAL")
        Spacer(Modifier.height(8.dp))
        ApCard {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)) {
                Text("卡片材质", color = ApInk, fontSize = 15.sp, fontFamily = FontFamily.Serif)
                Spacer(Modifier.height(3.dp))
                Text("作用于全 app 的玻璃卡片；实体白卡是不透明的纯白卡片", color = ApMuted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MareaAppMaterials.forEachIndexed { index, name ->
                        val selected = mareaAppMaterial == index
                        Box(
                            Modifier.weight(1f).height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) ApInk else Color(0xFFF2F2F2))
                                .clickable {
                                    mareaAppMaterial = index
                                    prefs.edit().putInt("material", index).apply()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                name,
                                color = if (selected) Color.White else ApInk,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "这里改的是整个 app 的外观（所有页面的底部玻璃与背景）。聊天气泡、头像、字号的样式在聊天设置 → 外观与美化里改。",
            color = ApMuted,
            fontSize = 11.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ApLabel(text: String) {
    Text(
        text,
        color = ApMuted,
        fontSize = 10.sp,
        letterSpacing = 1.6.sp,
        fontFamily = FontFamily.Serif,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun ApCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(18.dp)),
        content = content
    )
}

@Composable
private fun ApDivider() {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp)
            .background(Color(0xFFF0F0F0))
    )
}

@Composable
private fun ApRow(
    title: String,
    detail: String,
    action: String? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = ApInk, fontSize = 15.sp, fontFamily = FontFamily.Serif)
            Spacer(Modifier.height(3.dp))
            Text(detail, color = ApMuted, fontSize = 11.sp)
        }
        if (action != null) Text(action, color = ApMuted, fontSize = 13.sp)
        else Text("›", color = Color(0xFFBDBDBD), fontSize = 22.sp)
    }
}
