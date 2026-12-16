package com.marea.android.features.chat

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.core.navigation.MareaDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val StInk = Color(0xFF1A1A1A)
private val StMuted = Color(0xFF8C8C8C)
private val StBackground = Color(0xFFFFFFFF)
private val StCardBg = Color(0xFFFFFFFF)
private val StIconBg = Color(0xFFF0F0F0)
private val StIconTint = Color(0xFF45443F)
private val StChevron = Color(0xFFB6B4AE)
private val StGroup = Color(0xFF9A9892)

@Composable
fun SettingsHomeScreen(
    onNavigate: (MareaDestination) -> Unit = {},
    onOpenProfileEditor: () -> Unit = {},
    profileName: String = "Your name",
    profileAvatarUri: String? = null,
    onAvatarClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("marea_gpt_chat", Context.MODE_PRIVATE) }
    var modelName by remember { mutableStateOf(prefs.getString("model_name", "").orEmpty()) }
    LaunchedEffect(Unit) { modelName = prefs.getString("model_name", "").orEmpty() }

    Column(
        Modifier.fillMaxSize().background(StBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SettingsProfileCard(
            name = profileName,
            avatarUri = profileAvatarUri,
            onAvatarClick = onAvatarClick,
            onEditClick = onOpenProfileEditor
        )
        Spacer(Modifier.height(22.dp))

        SettingsGroupLabel("PREFERENCES")
        Spacer(Modifier.height(8.dp))
        SettingsCard {
            SettingsRow(Icons.Outlined.Palette, "外观与主题", null) { onNavigate(MareaDestination.SETTINGS_APPEARANCE) }
            SettingsDivider()
            SettingsRow(Icons.Outlined.ChatBubbleOutline, "聊天设置", null) { onNavigate(MareaDestination.SETTINGS_CHAT) }
        }

        Spacer(Modifier.height(20.dp))
        SettingsGroupLabel("INTELLIGENCE")
        Spacer(Modifier.height(8.dp))
        SettingsCard {
            SettingsRow(Icons.Outlined.Tune, "模型与 API", modelName.ifBlank { "尚未配置" }) {
                onNavigate(MareaDestination.CHAT_MODEL_SETTINGS)
            }
            SettingsDivider()
            SettingsRow(Icons.Outlined.DateRange, "记忆与数据", null) { onNavigate(MareaDestination.SETTINGS_MEMORY) }
            SettingsDivider()
            SettingsRow(Icons.Outlined.Share, "连接与工具", null) { onNavigate(MareaDestination.SETTINGS_CONNECTIONS) }
        }

        Spacer(Modifier.height(20.dp))
        SettingsGroupLabel("APPLICATION")
        Spacer(Modifier.height(8.dp))
        SettingsCard {
            SettingsRow(Icons.Outlined.Notifications, "通知与后台", null) { onNavigate(MareaDestination.SETTINGS_NOTIFICATIONS) }
            SettingsDivider()
            SettingsRow(Icons.Outlined.Lock, "隐私与安全", null) { onNavigate(MareaDestination.SETTINGS_PRIVACY) }
            SettingsDivider()
            SettingsRow(Icons.Outlined.Storage, "存储与缓存", null) { onNavigate(MareaDestination.SETTINGS_STORAGE) }
            SettingsDivider()
            SettingsRow(Icons.Outlined.NewReleases, "更新说明", "v" + com.marea.android.features.chat.mareaVersionName(context)) { onNavigate(MareaDestination.CHANGELOG) }
            SettingsDivider()
            SettingsRow(Icons.Outlined.Info, "关于 MAREA", null) { onNavigate(MareaDestination.SETTINGS_ABOUT) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsGroupLabel(title: String) {
    Text(
        title,
        color = StGroup,
        fontSize = 10.sp,
        letterSpacing = 1.8.sp,
        fontFamily = FontFamily.Serif,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = StCardBg,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        Modifier.fillMaxWidth().padding(start = 56.dp, end = 14.dp).height(1.dp)
            .background(Color(0xFFF0F0F0))
    )
}

@Composable
private fun SettingsProfileCard(
    name: String,
    avatarUri: String?,
    onAvatarClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val context = LocalContext.current
    val bitmap = produceState<android.graphics.Bitmap?>(initialValue = null, avatarUri) {
        value = if (avatarUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(avatarUri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = StCardBg,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onEditClick).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(50.dp).clip(CircleShape)
                    .background(StIconBg).clickable(onClick = onAvatarClick),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap.value != null) {
                    Image(
                        bitmap = bitmap.value!!.asImageBitmap(),
                        contentDescription = "个人头像",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        name.trim().firstOrNull()?.uppercase() ?: "M",
                        color = Color(0xFF8C8A84),
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = StInk, fontSize = 18.sp, fontFamily = FontFamily.Serif, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                Text("PERSONAL PROFILE", color = StGroup, fontSize = 9.sp, letterSpacing = 1.4.sp)
            }
            Icon(
                Icons.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = StChevron,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    detail: String? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(StIconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = StIconTint, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = StInk, fontSize = 15.sp, fontFamily = FontFamily.Serif)
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(detail, color = StMuted, fontSize = 11.sp)
            }
        }
        Icon(
            Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = StChevron,
            modifier = Modifier.size(18.dp)
        )
    }
}
