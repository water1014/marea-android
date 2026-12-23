package com.marea.android

import android.content.Context
import com.marea.android.design.glass.MareaGlassWallpaper
import com.marea.android.design.glass.mareaAppBgUri
import com.marea.android.design.glass.mareaAppTone
import com.marea.android.design.glass.mareaAppMaterial
import com.marea.android.design.glass.LocalMareaBackdrop
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.core.navigation.MareaDestination
import com.marea.android.core.navigation.cnTitle
import com.marea.android.core.preview.MareaLivePreview
import com.marea.android.features.chat.MareaChatStyleStore
import com.marea.android.features.chat.MareaChatOptions
import com.marea.android.features.chat.MareaMemoryStore
import com.marea.android.core.navigation.MareaDrawer
import com.marea.android.core.navigation.MareaNavigationState
import com.marea.android.core.ui.MareaPageHost
import com.marea.android.design.theme.MareaTheme
import com.marea.android.design.MareaDialogFrame
import com.marea.android.design.MareaDialogAction
import com.marea.android.design.MareaDialogInk
import com.marea.android.design.tokens.MareaColors
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MareaApp() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        MareaChatStyleStore.load(context)
        MareaChatOptions.load(context)
        MareaMemoryStore.load(context)
        val appStylePrefs = context.getSharedPreferences("marea_app", Context.MODE_PRIVATE)
        mareaAppBgUri = appStylePrefs.getString("bg_uri", null)
        mareaAppTone = appStylePrefs.getInt("tone", 0)
        mareaAppMaterial = appStylePrefs.getInt("material", 0)
        val isDebugBuild = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (isDebugBuild) {
            while (true) {
                MareaLivePreview.refresh()
                delay(2500)
            }
        }
    }
    val preferences = remember { context.getSharedPreferences("marea_profile", android.content.Context.MODE_PRIVATE) }
    var leftAvatar by rememberSaveable { mutableStateOf(preferences.getString("left_avatar", null)) }
    var rightAvatar by rememberSaveable { mutableStateOf(preferences.getString("right_avatar", null)) }
    var leftName by rememberSaveable { mutableStateOf(preferences.getString("left_name", "Your name") ?: "Your name") }
    var rightName by rememberSaveable { mutableStateOf(preferences.getString("right_name", "Their name") ?: "Their name") }
    var anniversary by rememberSaveable { mutableStateOf(preferences.getString("anniversary", "") ?: "") }

    val leftAvatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            runCatching { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            leftAvatar = it.toString()
            preferences.edit().putString("left_avatar", it.toString()).apply()
        }
    }
    val rightAvatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            runCatching { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            rightAvatar = it.toString()
            preferences.edit().putString("right_avatar", it.toString()).apply()
        }
    }

    val navigation = remember { MareaNavigationState() }
    val drawerState = androidx.compose.material3.rememberDrawerState(
        initialValue = androidx.compose.material3.DrawerValue.Closed
    )
    val scope = rememberCoroutineScope()
    BackHandler(enabled = drawerState.isOpen || navigation.canGoBack) {
        if (drawerState.isOpen) scope.launch { drawerState.close() } else navigation.goBack()
    }

    val daysTogether = remember(anniversary) {
        runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(anniversary), LocalDate.now())
                .coerceAtLeast(0).toString()
        }.getOrNull() ?: "—"
    }

    val appPrefs = remember { context.getSharedPreferences("marea_settings", android.content.Context.MODE_PRIVATE) }
    val versionName = remember { com.marea.android.features.chat.mareaVersionName(context) }
    var showWhatsNew by remember { mutableStateOf(appPrefs.getString("seen_version", "") != versionName) }
    if (showWhatsNew) {
        val release = com.marea.android.features.chat.MareaChangelog.of(versionName)
        MareaDialogFrame(
            "更新说明 · v" + versionName,
            {
                appPrefs.edit().putString("seen_version", versionName).apply()
                showWhatsNew = false
            },
            actions = {
                MareaDialogAction("知道了", MareaDialogInk) {
                    appPrefs.edit().putString("seen_version", versionName).apply()
                    showWhatsNew = false
                }
            }
        ) {
            Column {
                Text(release.date, fontSize = 12.sp, color = Color(0xFF8C8C8C))
                Spacer(Modifier.height(8.dp))
                release.notes.take(8).forEach { note ->
                    Text("· " + note, fontSize = 13.sp, lineHeight = 20.sp)
                }
            }
        }
    }
    MareaTheme {
      Box(Modifier.fillMaxSize()) {
        val glassBackdrop = rememberLayerBackdrop()
        Box(
            Modifier.fillMaxSize().layerBackdrop(glassBackdrop)
        ) {
            MareaGlassWallpaper()
        }
        CompositionLocalProvider(
            LocalMareaBackdrop provides glassBackdrop
        ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            scrimColor = MareaColors.DrawerScrim,
            drawerContent = {
                MareaDrawer(
                    selected = navigation.currentDestination,
                    leftAvatarUri = leftAvatar,
                    rightAvatarUri = rightAvatar,
                    leftName = leftName,
                    rightName = rightName,
                    daysTogether = daysTogether,
                    onLeftAvatarClick = { leftAvatarPicker.launch(arrayOf("image/*")) },
                    onRightAvatarClick = { rightAvatarPicker.launch(arrayOf("image/*")) },
                    onProfileClick = {
                        navigation.navigateTo(MareaDestination.SETTINGS_PROFILE)
                        scope.launch { drawerState.close() }
                    },
                    onSelect = { destination ->
                        navigation.navigateTo(destination)
                        scope.launch { drawerState.close() }
                    }
                )
            }
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    if (navigation.currentDestination !in setOf(MareaDestination.CHAT, MareaDestination.CHAT_MANAGEMENT, MareaDestination.CHAT_STYLE, MareaDestination.CHAT_MODEL_SETTINGS, MareaDestination.MOMENTS, MareaDestination.GALLERY, MareaDestination.ARCHIVE, MareaDestination.SETTINGS_APPEARANCE, MareaDestination.SETTINGS_CHAT, MareaDestination.SETTINGS_MEMORY, MareaDestination.SETTINGS_CONNECTIONS, MareaDestination.SETTINGS_NOTIFICATIONS, MareaDestination.SETTINGS_PRIVACY, MareaDestination.SETTINGS_STORAGE, MareaDestination.SETTINGS_ABOUT, MareaDestination.SETTINGS_PROFILE, MareaDestination.CHANGELOG)) {
                        CenterAlignedTopAppBar(
                            modifier = Modifier.background(
                                Brush.verticalGradient(
                                    listOf(Color.White, Color.White.copy(alpha = 0.9f), Color.White.copy(alpha = 0f))
                                )
                            ),
                            title = {
                                Text(
                                    navigation.currentDestination.title.uppercase(),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.2.sp,
                                    color = MareaColors.SecondaryText,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            navigationIcon = {
                                TextButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Text("☰", color = MareaColors.PrimaryText, fontSize = 20.sp)
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = Color.Transparent
                            )
                        )
                    }
                }
            ) { padding ->
                val edgeToEdge = navigation.currentDestination == MareaDestination.CHAT
                Box(if (edgeToEdge) Modifier.fillMaxSize() else Modifier.padding(padding)) {
                    MareaPageHost(
                        navigation.currentDestination,
                        onChatBack = { if (navigation.canGoBack) navigation.goBack() else scope.launch { drawerState.open() } },
                        onNavigate = { navigation.navigateTo(it) },
                        onOpenProfileEditor = { navigation.navigateTo(MareaDestination.SETTINGS_PROFILE) },
                        profileName = leftName,
                        profileAvatarUri = leftAvatar,
                        onAvatarClick = { leftAvatarPicker.launch(arrayOf("image/*")) },
                        profilePartnerName = rightName,
                        profileAnniversary = anniversary,
                        onSaveProfile = { newLeft, newRight, newAnniversary ->
                            leftName = newLeft.ifBlank { "Your name" }
                            rightName = newRight.ifBlank { "Their name" }
                            anniversary = newAnniversary.trim()
                            preferences.edit()
                                .putString("left_name", leftName)
                                .putString("right_name", rightName)
                                .putString("anniversary", anniversary)
                                .apply()
                            if (navigation.canGoBack) navigation.goBack() else navigation.navigateTo(MareaDestination.SETTINGS)
                        }
                    )
                }
            }
        }
        }

        }
    }
}