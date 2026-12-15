package com.marea.android.core.navigation

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
        drawerContainerColor = MareaColors.Sidebar
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = MareaDimensions.DrawerHorizontalPadding)) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(18.dp))
                Text(
                    "WHERE THE TIDE RETURNS",
                    fontSize = 9.sp,
                    letterSpacing = 1.8.sp,
                    color = MareaColors.SecondaryText,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(22.dp))
                CompanionProfile(
                    leftAvatarUri, rightAvatarUri, leftName, rightName, daysTogether,
                    onLeftAvatarClick, onRightAvatarClick, onProfileClick
                )
                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = MareaColors.Divider, thickness = 0.7.dp)
                Spacer(Modifier.height(14.dp))
                NavigationSection(
                    "01 / DAILY LIFE",
                    listOf(MareaDestination.CHAT, MareaDestination.MOMENTS, MareaDestination.DIARY, MareaDestination.CALENDAR),
                    selected, onSelect
                )
                Spacer(Modifier.height(17.dp))
                NavigationSection(
                    "02 / COLLECTION",
                    listOf(MareaDestination.LIBRARY, MareaDestination.ARCHIVE, MareaDestination.STUDY, MareaDestination.GALLERY),
                    selected, onSelect
                )
                Spacer(Modifier.height(17.dp))
                NavigationSection(
                    "03 / CREATIVE SPACE",
                    listOf(MareaDestination.STUDIO, MareaDestination.CONSOLE),
                    selected, onSelect
                )
            }
            HorizontalDivider(color = MareaColors.Divider, thickness = 0.7.dp)
            DrawerItem(MareaDestination.SETTINGS, selected == MareaDestination.SETTINGS) {
                onSelect(MareaDestination.SETTINGS)
            }
            Spacer(Modifier.height(18.dp))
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
        Row(horizontalArrangement = Arrangement.spacedBy((-10).dp), verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(leftAvatarUri, Color(0xFFE7E2DF), onLeftAvatarClick)
            ProfileAvatar(rightAvatarUri, Color(0xFFD8DDE0), onRightAvatarClick)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(0.9f).clickable(onClick = onProfileClick),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(leftName, fontFamily = FontFamily.Serif, fontSize = 14.sp, color = MareaColors.PrimaryText, maxLines = 1)
            Text(rightName, fontFamily = FontFamily.Serif, fontSize = 14.sp, color = MareaColors.PrimaryText, maxLines = 1)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            HorizontalDivider(Modifier.width(38.dp), color = MareaColors.Divider, thickness = 0.8.dp)
            Text("  ♡  ", fontSize = 17.sp, color = MareaColors.SecondaryText)
            HorizontalDivider(Modifier.width(38.dp), color = MareaColors.Divider, thickness = 0.8.dp)
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(daysTogether, fontFamily = FontFamily.Serif, fontSize = 24.sp, color = MareaColors.PrimaryText)
            Spacer(Modifier.width(7.dp))
            Text("DAYS", fontFamily = FontFamily.Serif, fontSize = 10.sp, letterSpacing = 1.4.sp, color = MareaColors.SecondaryText)
        }
        Text(
            "EDIT PROFILE",
            modifier = Modifier.clickable(onClick = onProfileClick).padding(top = 3.dp),
            fontSize = 8.sp,
            letterSpacing = 1.1.sp,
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
        modifier = Modifier.size(68.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color.White, tint, Color(0xFFF4F2F0))))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap.value != null) {
            Image(
                bitmap = bitmap.value!!.asImageBitmap(),
                contentDescription = "Change avatar",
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
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            label,
            fontSize = 8.sp,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.SemiBold,
            color = MareaColors.SectionLabel,
            fontFamily = FontFamily.SansSerif
        )
        Spacer(Modifier.height(6.dp))
        destinations.forEach { destination ->
            DrawerItem(destination, selected == destination) { onSelect(destination) }
        }
    }
}

@Composable
private fun DrawerItem(destination: MareaDestination, selected: Boolean, onClick: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().height(43.dp).clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                destination.title,
                modifier = Modifier.weight(1f),
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                letterSpacing = 0.25.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MareaColors.PrimaryText
            )
            if (selected) Text("·", color = MareaColors.Accent, fontSize = 22.sp)
        }
        HorizontalDivider(color = MareaColors.Divider, thickness = 0.6.dp)
    }
}
