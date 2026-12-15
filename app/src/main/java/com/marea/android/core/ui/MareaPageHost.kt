package com.marea.android.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.core.navigation.MareaDestination
import com.marea.android.design.tokens.MareaColors
import com.marea.android.features.chat.ChatHomeScreen

@Composable
fun MareaPageHost(destination: MareaDestination) {
    val stateHolder = rememberSaveableStateHolder()
    stateHolder.SaveableStateProvider(destination.name) {
        when (destination) {
            MareaDestination.CHAT -> ChatHomeScreen()
            else -> PageShell(destination)
        }
    }
}

@Composable
private fun PageShell(destination: MareaDestination) {
    Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp)) {
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                destination.title,
                fontFamily = FontFamily.Serif,
                fontSize = 31.sp,
                color = MareaColors.PrimaryText
            )
            Text(
                destination.subtitle,
                fontSize = 12.sp,
                color = MareaColors.SecondaryText
            )
            Text(
                when (destination) {
                    MareaDestination.CHAT -> "聊天列表与对话空间将在这里展开。"
                    MareaDestination.MOMENTS -> "角色动态、留言板与日常分享。"
                    MareaDestination.DIARY -> "个人日记、角色日记与共同记录。"
                    MareaDestination.CALENDAR -> "月历、纪念日、日程与事件提醒。"
                    MareaDestination.LIBRARY -> "音乐、电台、世界书、预设与资源导入。"
                    MareaDestination.ARCHIVE -> "长期记忆、关系记忆、共同经历与时间线。"
                    MareaDestination.STUDY -> "电子书、PDF、TXT、Markdown 与知识笔记。"
                    MareaDestination.GALLERY -> "聊天图片、生成图片、分类、收藏与下载。"
                    MareaDestination.STUDIO -> "CSS 装修、主题编辑、原生实时预览与主题管理。"
                    MareaDestination.CONSOLE -> "模型供应商、API、MCP、插件与诊断。"
                    MareaDestination.SETTINGS -> "外观、通知、云备份、隐私与权限。"
                },
                fontSize = 13.sp,
                color = MareaColors.SecondaryText
            )
        }
    }
}
