package com.marea.android.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import com.marea.android.core.navigation.MareaDestination
import com.marea.android.features.chat.ChatHomeScreen
import com.marea.android.features.chat.ChatManagementScreen
import com.marea.android.features.chat.ChatModelSettingsScreen
import com.marea.android.features.chat.SettingsHomeScreen

@Composable
fun MareaPageHost(destination: MareaDestination, onChatBack: () -> Unit = {}, onNavigate: (MareaDestination) -> Unit = {}, onOpenProfileEditor: () -> Unit = {}) {
    val stateHolder = rememberSaveableStateHolder()
    stateHolder.SaveableStateProvider(destination.name) {
        when (destination) {
            MareaDestination.CHAT -> ChatHomeScreen(onBack = onChatBack, onOpenChatManagement = { onNavigate(MareaDestination.CHAT_MANAGEMENT) }, onOpenSettings = { onNavigate(MareaDestination.SETTINGS) })
            MareaDestination.CHAT_MANAGEMENT -> ChatManagementScreen(onBack = onChatBack)
            MareaDestination.SETTINGS -> SettingsHomeScreen(onOpenChatModel = { onNavigate(MareaDestination.CHAT_MODEL_SETTINGS) }, onOpenProfileEditor = onOpenProfileEditor)
            MareaDestination.CHAT_MODEL_SETTINGS -> ChatModelSettingsScreen(onBack = onChatBack)
            else -> Box(Modifier.fillMaxSize())
        }
    }
}
