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
            Spacer(Modifier.height(30.dp))
            Text(
                "WHERE THE TIDE RETURNS",
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
                color = MareaColors.SecondaryText,
                fontFamily = FontFamily.Serif
            )
            Box(Modifier.fillMaxWidth().height(154.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(60.dp).clip(CircleShape).background(Color(0xFFE8E7E2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "M",
                            fontFamily = FontFamily.Serif,
                            fontSize = 27.sp,
                            color = MareaColors.PrimaryText
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(
                        "MAREA",
                        fontFamily = FontFamily.Serif,
                        fontSize = 17.sp,
                        letterSpacing = 2.5.sp
                    )
                    Text(
                        "LET IDEAS FLOW",
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = MareaColors.SecondaryText
                    )
                }
            }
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
private fun DrawerItem(
    destination: MareaDestination,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column {
        Row(
            Modifier.fillMaxWidth().height(52.dp).clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                destination.title,
                modifier = Modifier.weight(1f),
                fontFamily = FontFamily.Serif,
                fontSize = 18.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = MareaColors.PrimaryText
            )
            if (selected) Text("•", color = MareaColors.Accent, fontSize = 16.sp)
        }
        HorizontalDivider(color = MareaColors.Divider, thickness = 0.7.dp)
    }
}
