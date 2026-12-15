package com.marea.android.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
        drawerContainerColor = MareaColors.Background
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = MareaDimensions.DrawerHorizontalPadding)) {
            Spacer(Modifier.height(34.dp))
            Text("RETURN TIDE", fontSize = 11.sp, letterSpacing = 2.4.sp,
                color = MareaColors.SecondaryText, fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Serif)
            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(68.dp).clip(CircleShape).background(Color(0xFFE8E7E2)),
                        contentAlignment = Alignment.Center) {
                        Text("M", fontFamily = FontFamily.Serif, fontSize = 28.sp,
                            color = MareaColors.PrimaryText)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("MAREA", fontFamily = FontFamily.Serif, fontSize = 18.sp, letterSpacing = 3.sp)
                    Text("SHAPE YOUR WORLD", fontSize = 8.sp, letterSpacing = 2.sp,
                        color = MareaColors.SecondaryText)
                }
            }
            listOf(
                MareaDestination.CHAT, MareaDestination.MOMENTS,
                MareaDestination.RADIO, MareaDestination.CONSOLE,
                MareaDestination.GALLERY, MareaDestination.BOOKS,
                MareaDestination.STUDIO
            ).forEach { destination ->
                DrawerItem(destination, selected == destination) { onSelect(destination) }
            }
            Spacer(Modifier.weight(1f))
            DrawerItem(MareaDestination.SETTINGS, selected == MareaDestination.SETTINGS) {
                onSelect(MareaDestination.SETTINGS)
            }
            Spacer(Modifier.height(22.dp))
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
            Modifier.fillMaxWidth().height(56.dp).clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(destination.title, modifier = Modifier.weight(1f),
                fontFamily = FontFamily.Serif, fontSize = 19.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MareaColors.PrimaryText)
            if (selected) Text("•", color = MareaColors.Accent, fontSize = 16.sp)
        }
        HorizontalDivider(color = MareaColors.Divider, thickness = 0.7.dp)
    }
}
