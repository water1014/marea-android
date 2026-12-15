package com.marea.android.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.tokens.MareaColors
import com.marea.android.design.tokens.MareaDimensions

@Composable
fun MareaDrawer(
    selected: MareaDestination,
    onSelect: (MareaDestination) -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.fillMaxHeight().fillMaxWidth(MareaDimensions.DrawerWidthFraction),
        drawerContainerColor = Color(0xF7FFFFFF)
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = MareaDimensions.DrawerHorizontalPadding)) {
            Spacer(Modifier.height(28.dp))
            Text(
                "WHERE THE TIDE RETURNS",
                fontSize = 9.sp,
                letterSpacing = 1.8.sp,
                color = MareaColors.SecondaryText,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(22.dp))
            CompanionProfile()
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
private fun CompanionProfile() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFE7EEF0), Color(0xFFD5E0E2), Color(0xFFF0F1EE))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = "Companion avatar",
                tint = Color(0xFF82969B),
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                "COMPANION",
                fontSize = 9.sp,
                letterSpacing = 1.5.sp,
                color = MareaColors.SecondaryText,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Your person",
                fontSize = 22.sp,
                color = MareaColors.PrimaryText,
                fontFamily = FontFamily.Cursive
            )
            Spacer(Modifier.height(5.dp))
            Text(
                "TOGETHER FOR  —  DAYS",
                fontSize = 8.sp,
                letterSpacing = 0.8.sp,
                color = MareaColors.Accent,
                fontFamily = FontFamily.SansSerif
            )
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
                fontFamily = FontFamily.SansSerif,
                fontSize = 15.sp,
                letterSpacing = 0.2.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MareaColors.PrimaryText
            )
            if (selected) Text("·", color = MareaColors.Accent, fontSize = 22.sp)
        }
        HorizontalDivider(color = MareaColors.Divider, thickness = 0.6.dp)
    }
}
