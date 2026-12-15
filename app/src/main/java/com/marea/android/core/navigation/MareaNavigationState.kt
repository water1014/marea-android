package com.marea.android.core.navigation

import androidx.compose.runtime.mutableStateListOf

class MareaNavigationState {
    private val backStack = mutableStateListOf(MareaDestination.CHAT)

    val currentDestination: MareaDestination
        get() = backStack.last()

    val canGoBack: Boolean
        get() = backStack.size > 1

    fun navigateTo(destination: MareaDestination) {
        if (currentDestination != destination) {
            backStack.add(destination)
        }
    }

    fun goBack(): Boolean {
        if (!canGoBack) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }
}
