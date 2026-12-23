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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

/**
 * 全屏编辑页：新增/编辑类的内容（记忆、动态、相簿、安排、资料、小纸条）走整页。
 * 顶栏：左「取消」/ 右动作（保存·发布·收好），下面是大标题 + 日期 + 一条墨线，再往下是内容。
 */
@Composable
fun MareaEditorPage(
    title: String,
    onCancel: () -> Unit,
    actionLabel: String,
    onAction: () -> Unit,
    onDelete: (() -> Unit)? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val dateLine = remember {
        val cal = java.util.Calendar.getInstance()
        val wd = arrayOf("星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六")
        String.format(
            "%04d.%02d.%02d", cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH)
        ) + " · " + wd[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1]
    }
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(Modifier.fillMaxSize().background(Color.White)) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding()
                    .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "取消", color = MareaDialogMuted, fontSize = 14.sp, fontFamily = FontFamily.Serif,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onCancel)
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    actionLabel, color = MareaDialogInk, fontSize = 14.sp, fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction)
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .navigationBarsPadding().padding(horizontal = 22.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                Text(
                    title, color = MareaDialogInk, fontSize = 26.sp, fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                Text(dateLine, color = MareaDialogFaint, fontSize = 11.sp, fontFamily = FontFamily.Serif, letterSpacing = 1.sp)
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.2.dp).background(MareaDialogInk))
                Spacer(Modifier.height(20.dp))
                content()
                if (footer != null) {
                    Spacer(Modifier.height(26.dp))
                    Text(footer, color = MareaDialogFaint, fontSize = 11.sp, fontFamily = FontFamily.Serif)
                }
                if (onDelete != null) {
                    Spacer(Modifier.height(28.dp))
                    Text(
                        "删除", color = MareaDialogDanger, fontSize = 13.sp, fontFamily = FontFamily.Serif,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onDelete)
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                    )
                }
                Spacer(Modifier.height(36.dp))
            }
        }
    }
}

/** 编辑页栏名：小字、拉开字距 */
@Composable
fun MareaEditorLabel(text: String) {
    Text(
        text, color = MareaDialogFaint, fontSize = 10.sp, fontFamily = FontFamily.Serif,
        letterSpacing = 1.5.sp, modifier = Modifier.padding(bottom = 6.dp)
    )
}

/** 编辑页里的书写栏：无框，底下一条细线，像纸页；label 是栏名 */
@Composable
fun MareaEditorField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minHeight: Dp = 46.dp,
    fontSize: TextUnit = 15.sp,
    lineHeight: TextUnit = 24.sp,
    label: String? = null
) {
    Column(modifier.fillMaxWidth()) {
        if (label != null) MareaEditorLabel(label)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            textStyle = TextStyle(color = MareaDialogInk, fontSize = fontSize, fontFamily = FontFamily.Serif, lineHeight = lineHeight),
            cursorBrush = SolidColor(MareaDialogInk),
            decorationBox = { inner ->
                Column(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = minHeight).padding(vertical = 6.dp),
                        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                    ) {
                        if (value.isEmpty()) {
                            Text(placeholder, color = MareaDialogFaint, fontSize = fontSize, fontFamily = FontFamily.Serif)
                        }
                        inner()
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(MareaDialogLine))
                }
            }
        )
    }
}
