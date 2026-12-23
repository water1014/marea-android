package com.marea.android.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** 全站统一的纸页弹窗色板（黑白极简） */
val MareaDialogInk = Color(0xFF171717)
val MareaDialogMuted = Color(0xFF8A8A8A)
val MareaDialogFaint = Color(0xFFB3B3B3)
val MareaDialogLine = Color(0xFFE8E8E8)
val MareaDialogDanger = Color(0xFFB3392B)

/**
 * 全站统一弹窗外框：白纸卡片 + 1.3dp 黑描边 + 右上角「×」。
 * 所有对话框都走这一个框，不再用 Material 的 AlertDialog。
 */
@Composable
fun MareaDialogFrame(
    title: String,
    onDismiss: () -> Unit,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth().widthIn(max = 400.dp)
                    .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x22343A43), spotColor = Color(0x22343A43))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .border(1.3.dp, MareaDialogInk, RoundedCornerShape(22.dp))
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        color = MareaDialogInk,
                        fontFamily = FontFamily.Serif,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier.size(28.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) { Text("×", color = MareaDialogMuted, fontSize = 18.sp) }
                }
                Spacer(Modifier.height(14.dp))
                content()
                if (actions != null) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }
        }
    }
}

/** 弹窗里的输入框：细描边 + 白底，无 Material 下划线 */
@Composable
fun MareaDialogField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minHeight: Dp = 92.dp
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        textStyle = TextStyle(
            color = MareaDialogInk,
            fontSize = 14.sp,
            fontFamily = FontFamily.Serif,
            lineHeight = 21.sp
        ),
        cursorBrush = SolidColor(MareaDialogInk),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth()
                    .heightIn(min = if (singleLine) 44.dp else minHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFBFBFB))
                    .border(1.dp, MareaDialogLine, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = MareaDialogFaint, fontSize = 13.sp, fontFamily = FontFamily.Serif)
                }
                inner()
            }
        }
    )
}

/** 弹窗底部文字按钮 */
@Composable
fun MareaDialogAction(
    text: String,
    color: Color = MareaDialogInk,
    onClick: () -> Unit
) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = color, fontSize = 13.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium) }
}

/** 弹窗里的整行菜单项 */
@Composable
fun MareaDialogRow(text: String, color: Color = MareaDialogInk, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 13.dp)
    ) { Text(text, color = color, fontSize = 14.sp, fontFamily = FontFamily.Serif) }
}

/** 弹窗里的分类小胶囊（选中为黑底白字） */
@Composable
fun MareaDialogChip(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.height(32.dp).clip(RoundedCornerShape(10.dp))
            .background(if (active) MareaDialogInk else Color(0xFFF2F2F2))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (active) Color.White else MareaDialogInk,
            fontSize = 11.sp,
            fontFamily = FontFamily.Serif
        )
    }
}