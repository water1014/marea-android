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
import com.marea.android.features.chat.SettingsSectionScreen
import com.marea.android.features.chat.MareaAppearanceScreen
import com.marea.android.features.chat.MareaAppearanceScreen
import com.marea.android.features.chat.MareaMemoryScreen
import com.marea.android.features.chat.MareaMemoryScreen
import com.marea.android.features.chat.MareaStudioScreen
import com.marea.android.features.chat.PersonalProfileScreen
import com.marea.android.features.chat.MareaMomentsScreen
import com.marea.android.features.chat.MareaGalleryScreen
import com.marea.android.features.chat.MareaDiaryScreen
import com.marea.android.features.chat.MareaCalendarScreen
import com.marea.android.features.chat.MareaLibraryScreen

@Composable
fun MareaPageHost(destination: MareaDestination, onChatBack: () -> Unit = {}, onNavigate: (MareaDestination) -> Unit = {}, onOpenProfileEditor: () -> Unit = {}, profileName: String = "Your name", profileAvatarUri: String? = null, onAvatarClick: () -> Unit = {}, profilePartnerName: String = "Their name", profileAnniversary: String = "", onSaveProfile: (String, String, String) -> Unit = { _, _, _ -> }) {
    val stateHolder = rememberSaveableStateHolder()
    stateHolder.SaveableStateProvider(destination.name) {
        when (destination) {
            MareaDestination.CHAT -> ChatHomeScreen(onBack = onChatBack, onOpenChatManagement = { onNavigate(MareaDestination.CHAT_MANAGEMENT) }, onOpenSettings = { onNavigate(MareaDestination.SETTINGS) })
            MareaDestination.CHAT_MANAGEMENT -> ChatManagementScreen(onBack = onChatBack, onOpenChatStyle = { onNavigate(MareaDestination.CHAT_STYLE) })
            MareaDestination.SETTINGS -> SettingsHomeScreen(onNavigate = onNavigate, onOpenProfileEditor = onOpenProfileEditor, profileName = profileName, profileAvatarUri = profileAvatarUri, onAvatarClick = onAvatarClick)
            MareaDestination.SETTINGS_PROFILE -> PersonalProfileScreen(name = profileName, partnerName = profilePartnerName, anniversary = profileAnniversary, avatarUri = profileAvatarUri, onBack = onChatBack, onChooseAvatar = onAvatarClick, onSave = onSaveProfile)
            MareaDestination.CHAT_MODEL_SETTINGS -> ChatModelSettingsScreen(onBack = onChatBack)
            MareaDestination.SETTINGS_APPEARANCE,
            MareaDestination.SETTINGS_CHAT,
            MareaDestination.SETTINGS_MEMORY,
            MareaDestination.SETTINGS_CONNECTIONS,
            MareaDestination.SETTINGS_NOTIFICATIONS,
            MareaDestination.SETTINGS_PRIVACY,
            MareaDestination.SETTINGS_STORAGE,
            MareaDestination.SETTINGS_ABOUT -> SettingsSectionScreen(destination, onBack = onChatBack, onNavigate = onNavigate)
            MareaDestination.STUDIO -> MareaAppearanceScreen()
            MareaDestination.CHAT_STYLE -> MareaStudioScreen(onBack = onChatBack)
            MareaDestination.ARCHIVE -> MareaMemoryScreen(onBack = onChatBack)
            MareaDestination.MOMENTS -> MareaMomentsScreen(onBack = onChatBack, onOpenGallery = { onNavigate(MareaDestination.GALLERY) })
            MareaDestination.DIARY -> MareaDiaryScreen(onBack = onChatBack)
            MareaDestination.CALENDAR -> MareaCalendarScreen(onBack = onChatBack)
            MareaDestination.LIBRARY -> MareaLibraryScreen(onBack = onChatBack)
            MareaDestination.GALLERY -> MareaGalleryScreen(onBack = onChatBack)
            MareaDestination.CHANGELOG -> com.marea.android.features.chat.MareaChangelogScreen(onBack = onChatBack)
            else -> Box(Modifier.fillMaxSize())
        }
    }
}
