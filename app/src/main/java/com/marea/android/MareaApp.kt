package com.marea.android

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.marea.android.core.navigation.MareaDestination
import com.marea.android.core.navigation.MareaDrawer
import com.marea.android.core.navigation.MareaNavigationState
import com.marea.android.core.ui.MareaPageHost
import com.marea.android.design.theme.MareaTheme
import com.marea.android.design.tokens.MareaColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MareaApp() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("marea_profile", android.content.Context.MODE_PRIVATE) }
    var leftAvatar by rememberSaveable { mutableStateOf(preferences.getString("left_avatar", null)) }
    var rightAvatar by rememberSaveable { mutableStateOf(preferences.getString("right_avatar", null)) }
    var leftName by rememberSaveable { mutableStateOf(preferences.getString("left_name", "Your name") ?: "Your name") }
    var rightName by rememberSaveable { mutableStateOf(preferences.getString("right_name", "Their name") ?: "Their name") }
    var anniversary by rememberSaveable { mutableStateOf(preferences.getString("anniversary", "") ?: "") }
    var showProfileEditor by remember { mutableStateOf(false) }
    var draftLeft by remember { mutableStateOf(leftName) }
    var draftRight by remember { mutableStateOf(rightName) }
    var draftAnniversary by remember { mutableStateOf(anniversary) }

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

    MareaTheme {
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
                        draftLeft = leftName
                        draftRight = rightName
                        draftAnniversary = anniversary
                        showProfileEditor = true
                    },
                    onSelect = { destination ->
                        navigation.navigateTo(destination)
                        scope.launch { drawerState.close() }
                    }
                )
            }
        ) {
            Scaffold(
                containerColor = MareaColors.Background,
                topBar = {
                    if (navigation.currentDestination !in setOf(MareaDestination.CHAT, MareaDestination.CHAT_MANAGEMENT, MareaDestination.CHAT_MODEL_SETTINGS, MareaDestination.SETTINGS_APPEARANCE, MareaDestination.SETTINGS_CHAT, MareaDestination.SETTINGS_MEMORY, MareaDestination.SETTINGS_CONNECTIONS, MareaDestination.SETTINGS_NOTIFICATIONS, MareaDestination.SETTINGS_PRIVACY, MareaDestination.SETTINGS_STORAGE, MareaDestination.SETTINGS_ABOUT)) {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    navigation.currentDestination.title.uppercase(),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 11.sp,
                                    letterSpacing = 2.sp,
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
                Box(Modifier.padding(padding)) {
                    MareaPageHost(
                        navigation.currentDestination,
                        onChatBack = { if (navigation.canGoBack) navigation.goBack() else scope.launch { drawerState.open() } },
                        onNavigate = { navigation.navigateTo(it) },
                        onOpenProfileEditor = {
                            draftLeft = leftName
                            draftRight = rightName
                            draftAnniversary = anniversary
                            showProfileEditor = true
                        },
                        profileName = leftName,
                        profileAvatarUri = leftAvatar,
                        onAvatarClick = { leftAvatarPicker.launch(arrayOf("image/*")) }
                    )
                }
            }
        }

        if (showProfileEditor) {
            AlertDialog(
                onDismissRequest = { showProfileEditor = false },
                title = { Text("个人资料", fontFamily = FontFamily.Serif) },
                text = {
                    Column {
                        OutlinedTextField(draftLeft, { draftLeft = it }, label = { Text("我的昵称") }, singleLine = true)
                        OutlinedTextField(draftRight, { draftRight = it }, label = { Text("对方昵称") }, singleLine = true)
                        OutlinedTextField(
                            draftAnniversary,
                            { draftAnniversary = it },
                            label = { Text("纪念日 · YYYY-MM-DD") },
                            supportingText = { Text("例如 2025-06-18，留空则不显示天数") },
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        leftName = draftLeft.ifBlank { "Your name" }
                        rightName = draftRight.ifBlank { "Their name" }
                        anniversary = draftAnniversary.trim()
                        preferences.edit()
                            .putString("left_name", leftName)
                            .putString("right_name", rightName)
                            .putString("anniversary", anniversary)
                            .apply()
                        showProfileEditor = false
                    }) { Text("保存") }
                },
                dismissButton = {
                    TextButton(onClick = { showProfileEditor = false }) { Text("取消") }
                }
            )
        }
    }
}
