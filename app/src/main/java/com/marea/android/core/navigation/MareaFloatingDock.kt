package com.marea.android.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class DockItem(val dest: MareaDestination, val label: String, val icon: ImageVector)

private val dockItems = listOf(
    DockItem(MareaDestination.CHAT, "CHAT", Icons.Outlined.Mood),
    DockItem(MareaDestination.ARCHIVE, "MEMORY", Icons.Outlined.DateRange),
    DockItem(MareaDestination.STUDIO, "STYLE", Icons.Outlined.Star),
    DockItem(MareaDestination.SETTINGS, "SETTINGS", Icons.Outlined.Settings)
)

@Composable
fun MareaFloatingDock(current: MareaDestination, onSelect: (MareaDestination) -> Unit) {
    Row(
        Modifier
            .shadow(12.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White.copy(alpha = 0.95f))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        dockItems.forEach { item ->
            val active = current == item.dest
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (active) Color(0xFFF0EEE9) else Color.Transparent)
                    .clickable { onSelect(item.dest) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    item.icon,
                    contentDescription = item.label,
                    tint = if (active) Color(0xFF22221F) else Color(0xFF9C9C98),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    item.label,
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    color = if (active) Color(0xFF22221F) else Color(0xFF9C9C98)
                )
            }
        }
    }
}
