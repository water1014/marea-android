package com.marea.android.core.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MareaNavigationState {
    var currentDestination by mutableStateOf(MareaDestination.CHAT)
        private set

    fun navigateTo(destination: MareaDestination) {
        currentDestination = destination
    }
}
