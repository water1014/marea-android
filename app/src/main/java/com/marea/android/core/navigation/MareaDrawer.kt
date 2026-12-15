package com.marea.android.core.navigation

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
    onLeftAvatarClick: () -> Unit,
    onRightAvatarClick: () -> Unit,
    onSelect: (MareaDestination) -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.fillMaxHeight().fillMaxWidth(MareaDimensions.DrawerWidthFraction),
        drawerContainerColor = Color(0xF7FFFFFF)
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = MareaDimensions.DrawerHorizontalPadding)) {
            Spacer(Modifier.height(18.dp))
            Text(
                "WHERE THE TIDE RETURNS",
                fontSize = 9.sp,
                letterSpacing = 1.8.sp,
                color = MareaColors.SecondaryText,
                fontFamily = FontFamily.Cursive,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(22.dp))
            CompanionProfile(leftAvatarUri, rightAvatarUri, onLeftAvatarClick, onRightAvatarClick)
            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = MareaColors.Divider, thickness = 0.7.dp)
            Spacer(Modifier.height(10.dp))
            listOf(
                MareaDestination.CHAT,
                MareaDestination.MOMENTS,
                MareaDestination.RADIO,
                MareaDestination.CONSOLE,
                MareaDestination.GALLERY,
                MareaDestination.BOOKS,
                MareaDestination.STUDIO
            ).forEach { destination ->
                DrawerItem(destination, selected == destination) { onSelect(destination) }
            }
            Spacer(Modifier.weight(1f))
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
    onLeftAvatarClick: () -> Unit,
    onRightAvatarClick: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            horizontalArrangement = Arrangement.spacedBy((-10).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(leftAvatarUri, "S", Color(0xFFE7E2DF), onLeftAvatarClick)
            ProfileAvatar(rightAvatarUri, "A", Color(0xFFD8DDE0), onRightAvatarClick)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(0.76f),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Sia", fontFamily = FontFamily.Cursive, fontSize = 17.sp, color = MareaColors.PrimaryText)
            Text("Archer", fontFamily = FontFamily.Cursive, fontSize = 17.sp, color = MareaColors.PrimaryText)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            HorizontalDivider(Modifier.width(38.dp), color = MareaColors.Divider, thickness = 0.8.dp)
            Text("  ♡  ", fontSize = 17.sp, color = MareaColors.SecondaryText)
            HorizontalDivider(Modifier.width(38.dp), color = MareaColors.Divider, thickness = 0.8.dp)
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("218", fontFamily = FontFamily.Serif, fontSize = 29.sp, color = MareaColors.PrimaryText)
            Spacer(Modifier.width(7.dp))
            Text("DAYS", fontFamily = FontFamily.Serif, fontSize = 11.sp, letterSpacing = 1.4.sp, color = MareaColors.SecondaryText)
        }
    }
}

@Composable
private fun ProfileAvatar(uriString: String?, fallback: String, tint: Color, onClick: () -> Unit) {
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
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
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
        } else {
            Text(fallback, fontFamily = FontFamily.Cursive, fontSize = 30.sp, color = Color(0xFF777477))
        }
        Box(
            modifier = Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape)
                .background(Color(0xCCFFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Text("+", fontSize = 13.sp, color = Color(0xFF777477), lineHeight = 13.sp)
        }
    }
}

@Composable
private fun DrawerItem(
    destination: MareaDestination,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column {
        Row(
            Modifier.fillMaxWidth().height(50.dp).clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                destination.title,
                modifier = Modifier.weight(1f),
                fontFamily = FontFamily.Cursive,
                fontSize = 18.sp,
                letterSpacing = 0.35.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MareaColors.PrimaryText
            )
            if (selected) Text("·", color = MareaColors.Accent, fontSize = 22.sp)
        }
        HorizontalDivider(color = MareaColors.Divider, thickness = 0.6.dp)
    }
}
