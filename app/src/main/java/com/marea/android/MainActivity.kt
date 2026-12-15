package com.marea.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Paper = Color(0xFFF7F6F3)
private val Ink = Color(0xFF343431)
private val Muted = Color(0xFF92918B)
private val Line = Color(0xFFE9E7E1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MareaApp() }
    }
}

private enum class MareaPage(val label: String) {
    Chat("Chat"),
    Moments("Moments"),
    Radio("Radio"),
    Console("Console"),
    Gallery("Gallery"),
    Books("Books"),
    Studio("MAREA Studio"),
    Settings("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MareaApp() {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("marea_theme", android.content.Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf(MareaPage.Chat) }
    var drawerOpen by remember { mutableStateOf(true) }
    var styleSource by remember {
        mutableStateOf(preferences.getString("style_source", MareaStyleParser.defaultSource) ?: MareaStyleParser.defaultSource)
    }
    val styles = remember(styleSource) { MareaStyleParser.parse(styleSource) }

    LaunchedEffect(styleSource) {
        preferences.edit().putString("style_source", styleSource).apply()
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Open)

    LaunchedEffect(drawerOpen) {
        if (drawerOpen) drawerState.open() else drawerState.close()
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            background = Paper,
            surface = Paper,
            onBackground = Ink,
            onSurface = Ink,
            primary = Color(0xFF667C83)
        )
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            scrimColor = Color.Black.copy(alpha = 0.12f),
            drawerContent = {
                MareaDrawer(
                    selected = page,
                    onSelect = {
                        page = it
                        drawerOpen = false
                    }
                )
            }
        ) {
            Scaffold(
                containerColor = Paper,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                page.label.uppercase(),
                                fontSize = 11.sp,
                                letterSpacing = 2.sp,
                                color = Muted,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        navigationIcon = {
                            TextButton(onClick = { drawerOpen = true }) {
                                Text("☰", color = Ink, fontSize = 20.sp)
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Paper)
                    )
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when (page) {
                        MareaPage.Chat -> ChatPreview(styles)
                        MareaPage.Studio -> StudioPreview(
                            source = styleSource,
                            styles = styles,
                            onSourceChange = { styleSource = it },
                            onRestore = { styleSource = MareaStyleParser.defaultSource }
                        )
                        else -> PlaceholderPage(page.label)
                    }
                }
            }
        }
    }
}

@Composable
private fun MareaDrawer(selected: MareaPage, onSelect: (MareaPage) -> Unit) {
    ModalDrawerSheet(
        modifier = Modifier.fillMaxHeight().fillMaxWidth(0.84f),
        drawerContainerColor = Paper,
        drawerShape = RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(34.dp))
            Text(
                "RETURN TIDE",
                fontSize = 11.sp,
                letterSpacing = 2.4.sp,
                color = Muted,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Serif
            )
            Spacer(Modifier.height(24.dp))
            Box(Modifier.fillMaxWidth().height(142.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(68.dp).clip(CircleShape).background(Color(0xFFE8E7E2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("M", fontFamily = FontFamily.Serif, fontSize = 28.sp, color = Ink)
                    }
                    Spacer(Modifier.height(9.dp))
                    Text("MAREA", fontFamily = FontFamily.Serif, fontSize = 18.sp, letterSpacing = 3.sp)
                    Text("SHAPE YOUR WORLD", fontSize = 8.sp, letterSpacing = 2.sp, color = Muted)
                }
            }
            Spacer(Modifier.height(18.dp))
            listOf(
                MareaPage.Chat, MareaPage.Moments, MareaPage.Radio,
                MareaPage.Console, MareaPage.Gallery, MareaPage.Books, MareaPage.Studio
            ).forEach { item ->
                DrawerRow(item.label, selected == item, { onSelect(item) })
            }
            Spacer(Modifier.weight(1f))
            DrawerRow(MareaPage.Settings.label, selected == MareaPage.Settings, {
                onSelect(MareaPage.Settings)
            }, showPlus = true)
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun DrawerRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    showPlus: Boolean = false
) {
    Row(
        Modifier.fillMaxWidth().height(58.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            fontFamily = FontFamily.Serif,
            fontSize = 19.sp,
            color = if (selected) Ink else Ink.copy(alpha = 0.82f),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
        if (showPlus) Text("+", color = Muted, fontSize = 20.sp)
    }
    HorizontalDivider(color = Line, thickness = 0.7.dp)
}

@Composable
private fun ChatPreview(styles: MareaStyles) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
        Text("A quiet place to return to.", fontFamily = FontFamily.Serif, fontSize = 26.sp, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text("TODAY · 09:41", fontSize = 9.sp, letterSpacing = 2.sp, color = Muted)
        Spacer(Modifier.weight(1f))
        MessageCard("Good morning. I saved you a little piece of the sea.", false, styles)
        MessageCard("I think I needed that today.", true, styles)
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White)
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Write something...", Modifier.weight(1f), color = Muted, fontSize = 14.sp)
            Text("＋", color = Muted, fontSize = 21.sp)
        }
    }
}

@Composable
private fun MessageCard(text: String, isUser: Boolean, styles: MareaStyles) {
    val bubble = if (isUser) styles.userBubble else styles.assistantBubble
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            Modifier.widthIn(max = 285.dp).padding(vertical = 6.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = bubble.radius.dp,
                        topEnd = bubble.radius.dp,
                        bottomEnd = if (isUser) 5.dp else bubble.radius.dp,
                        bottomStart = if (isUser) bubble.radius.dp else 5.dp
                    )
                )
                .background(bubble.background)
                .padding(
                    horizontal = bubble.horizontalPadding.dp,
                    vertical = bubble.verticalPadding.dp
                )
        ) {
            Text(
                text,
                fontFamily = FontFamily.Serif,
                fontSize = 15.sp,
                color = bubble.foreground,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun StudioPreview(
    source: String,
    styles: MareaStyles,
    onSourceChange: (String) -> Unit,
    onRestore: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)
    ) {
        Text("THEME WORKSHOP", fontSize = 10.sp, letterSpacing = 2.sp, color = Muted)
        Spacer(Modifier.height(8.dp))
        Text("Make it yours.", fontFamily = FontFamily.Serif, fontSize = 28.sp)
        Spacer(Modifier.height(22.dp))
        Text("LIVE PREVIEW", fontSize = 9.sp, letterSpacing = 2.sp, color = Muted)
        Spacer(Modifier.height(10.dp))
        MessageCard("A little change can make a place feel like yours.", false, styles)
        MessageCard("And this one is yours to shape.", true, styles)
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("STYLE CODE", Modifier.weight(1f), fontSize = 10.sp, letterSpacing = 2.sp, color = Muted)
            TextButton(onClick = onRestore) { Text("RESTORE") }
        }
        Text(
            "Edit the rules below. The native preview updates as you type.",
            fontSize = 13.sp,
            color = Muted,
            lineHeight = 19.sp
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = source,
            onValueChange = onSourceChange,
            modifier = Modifier.fillMaxWidth().height(290.dp),
            textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = Ink
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF8DA0A5),
                unfocusedBorderColor = Line,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Supported now: background, color, border-radius and padding for .message-user and .message-assistant.",
            fontSize = 12.sp,
            color = Muted,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PlaceholderPage(name: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(name, fontFamily = FontFamily.Serif, fontSize = 28.sp, color = Muted)
    }
}
