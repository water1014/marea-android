package com.marea.android.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import com.marea.android.core.navigation.MareaDestination
import com.marea.android.features.chat.ChatHomeScreen

@Composable
fun MareaPageHost(destination: MareaDestination, onChatBack: () -> Unit = {}) {
    val stateHolder = rememberSaveableStateHolder()
    stateHolder.SaveableStateProvider(destination.name) {
        when (destination) {
            MareaDestination.CHAT -> ChatHomeScreen(onBack = onChatBack)
            else -> Box(Modifier.fillMaxSize())
        }
    }
}
