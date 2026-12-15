package com.marea.android

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable
import com.marea.android.core.navigation.MareaDestination
import com.marea.android.core.navigation.MareaDrawer
import com.marea.android.core.navigation.MareaNavigationState
import com.marea.android.core.ui.MareaPageHost
import com.marea.android.design.theme.MareaTheme
import com.marea.android.design.tokens.MareaColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MareaApp() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("marea_profile", android.content.Context.MODE_PRIVATE) }
    var leftAvatar by rememberSaveable { mutableStateOf(preferences.getString("left_avatar", null)) }
    var rightAvatar by rememberSaveable { mutableStateOf(preferences.getString("right_avatar", null)) }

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
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            navigation.goBack()
        }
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
                    onLeftAvatarClick = { leftAvatarPicker.launch(arrayOf("image/*")) },
                    onRightAvatarClick = { rightAvatarPicker.launch(arrayOf("image/*")) }
                ) { destination ->
                    navigation.navigateTo(destination)
                    scope.launch { drawerState.close() }
                }
            }
        ) {
            Scaffold(
                containerColor = MareaColors.Background,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                navigation.currentDestination.title.uppercase(),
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
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    MareaPageHost(navigation.currentDestination)
                }
            }
        }
    }
}
