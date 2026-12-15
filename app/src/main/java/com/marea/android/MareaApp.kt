package com.marea.android

import androidx.activity.compose.BackHandler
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
                MareaDrawer(navigation.currentDestination) { destination ->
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
