package com.marea.android.core.navigation

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.tokens.MareaColors
import com.marea.android.design.glass.mareaGlass
import com.marea.android.design.tokens.MareaDimensions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MareaDrawer(
    selected: MareaDestination,
    leftAvatarUri: String?,
    rightAvatarUri: String?,
    leftName: String,
    rightName: String,
    daysTogether: String,
    onLeftAvatarClick: () -> Unit,
    onRightAvatarClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSelect: (MareaDestination) -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.fillMaxHeight().fillMaxWidth(MareaDimensions.DrawerWidthFraction),
        drawerContainerColor = Color.Transparent
    ) {
        Column(
            Modifier.fillMaxSize()
                .mareaGlass(
                    shape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
                    tint = 0.92f
                )
                .padding(start = MareaDimensions.DrawerHorizontalPadding, end = MareaDimensions.DrawerHorizontalPadding, top = 14.dp, bottom = 12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                CompanionProfile(
                    leftAvatarUri, rightAvatarUri, leftName, rightName, daysTogether,
                    onLeftAvatarClick, onRightAvatarClick, onProfileClick
                )
                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = MareaColors.Divider.copy(alpha = 0.75f), thickness = 0.7.dp)
                Spacer(Modifier.height(20.dp))
                NavigationSection(
                    "DAILY",
                    listOf(MareaDestination.CHAT, MareaDestination.MOMENTS, MareaDestination.DIARY, MareaDestination.CALENDAR),
                    selected, onSelect
                )
                Spacer(Modifier.height(22.dp))
                NavigationSection(
                    "KEEPSAKES",
                    listOf(MareaDestination.LIBRARY, MareaDestination.ARCHIVE, MareaDestination.STUDY, MareaDestination.GALLERY),
                    selected, onSelect
                )
                Spacer(Modifier.height(22.dp))
                NavigationSection(
                    "STUDIO",
                    listOf(MareaDestination.STUDIO, MareaDestination.CONSOLE),
                    selected, onSelect
                )
                Spacer(Modifier.height(12.dp))
            }
            HorizontalDivider(color = MareaColors.Divider.copy(alpha = 0.75f), thickness = 0.7.dp)
            Spacer(Modifier.height(10.dp))
            DrawerItem(MareaDestination.SETTINGS, selected == MareaDestination.SETTINGS) {
                onSelect(MareaDestination.SETTINGS)
            }
        }
    }
}

@Composable
private fun CompanionProfile(
    leftAvatarUri: String?,
    rightAvatarUri: String?,
    leftName: String,
    rightName: String,
    daysTogether: String,
    onLeftAvatarClick: () -> Unit,
    onRightAvatarClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(leftAvatarUri, Color(0xFFE6E6E6), onLeftAvatarClick)
            ProfileAvatar(rightAvatarUri, Color(0xFFDCDCDC), onRightAvatarClick)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onProfileClick)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(leftName, fontFamily = FontFamily.Serif, fontSize = 14.sp, color = MareaColors.PrimaryText, maxLines = 1)
            Text(rightName, fontFamily = FontFamily.Serif, fontSize = 14.sp, color = MareaColors.PrimaryText, maxLines = 1)
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f), color = MareaColors.Divider, thickness = 0.8.dp)
            Text("  ♡  ", fontSize = 13.sp, color = MareaColors.SecondaryText)
            HorizontalDivider(Modifier.weight(1f), color = MareaColors.Divider, thickness = 0.8.dp)
        }
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(daysTogether, fontFamily = FontFamily.Serif, fontSize = 32.sp, color = MareaColors.PrimaryText)
            Spacer(Modifier.width(7.dp))
            Column {
                Text("天", fontFamily = FontFamily.Serif, fontSize = 11.sp, color = MareaColors.SecondaryText)
                Text("DAYS", fontFamily = FontFamily.Serif, fontSize = 8.sp, letterSpacing = 1.6.sp, color = MareaColors.SectionLabel)
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "编辑资料",
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onProfileClick).padding(horizontal = 10.dp, vertical = 6.dp),
            fontSize = 10.sp,
            letterSpacing = 0.6.sp,
            color = MareaColors.SecondaryText
        )
    }
}

@Composable
private fun ProfileAvatar(uriString: String?, tint: Color, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap = produceState<android.graphics.Bitmap?>(initialValue = null, uriString) {
        value = if (uriString == null) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
                    BitmapFactory.decodeStream(it)
                }
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier.size(58.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color.White, tint, Color(0xFFFFFFFF))))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap.value != null) {
            Image(
                bitmap = bitmap.value!!.asImageBitmap(),
                contentDescription = "更换头像",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun NavigationSection(
    label: String,
    destinations: List<MareaDestination>,
    selected: MareaDestination,
    onSelect: (MareaDestination) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            label,
            modifier = Modifier.padding(start = 12.dp, bottom = 5.dp),
            fontSize = 11.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.Medium,
            color = MareaColors.SectionLabel,
            fontFamily = FontFamily.Serif
        )
        destinations.forEach { destination ->
            DrawerItem(destination, selected == destination) { onSelect(destination) }
        }
    }
}

@Composable
private fun DrawerItem(destination: MareaDestination, selected: Boolean, onClick: () -> Unit) {
    val itemShape = RoundedCornerShape(13.dp)
    Row(
        modifier = Modifier.fillMaxWidth()
            .height(46.dp)
            .clip(itemShape)
            .background(if (selected) Color(0xFFE8E8E8) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                destination.title.uppercase(),
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                letterSpacing = 1.1.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MareaColors.PrimaryText else Color(0xFF707070),
                maxLines = 1
            )
            Spacer(Modifier.width(8.dp))
            Text(
                destination.cnTitle,
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 0.3.sp,
                color = MareaColors.SectionLabel,
                maxLines = 1
            )
        }
        if (selected) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(MareaColors.Accent))
        }
    }
}

private fun MareaDestination.drawerTitle(): String = when (this) {
    MareaDestination.CHAT -> "聊天"
    MareaDestination.MOMENTS -> "动态"
    MareaDestination.DIARY -> "日记"
    MareaDestination.CALENDAR -> "日历"
    MareaDestination.LIBRARY -> "资料库"
    MareaDestination.ARCHIVE -> "记忆档案"
    MareaDestination.STUDY -> "学习"
    MareaDestination.GALLERY -> "相册"
    MareaDestination.STUDIO -> "美化"
    MareaDestination.CONSOLE -> "控制台"
    MareaDestination.SETTINGS -> "设置"
    else -> title
}
