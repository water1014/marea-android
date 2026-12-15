package com.marea.android.features.chat

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PersonalProfileScreen(
    name: String,
    partnerName: String,
    anniversary: String,
    avatarUri: String?,
    onBack: () -> Unit,
    onChooseAvatar: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var editedName by remember(name) { mutableStateOf(name) }
    var editedPartner by remember(partnerName) { mutableStateOf(partnerName) }
    var editedAnniversary by remember(anniversary) { mutableStateOf(anniversary) }
    val context = LocalContext.current
    val avatar = produceState<android.graphics.Bitmap?>(null, avatarUri) {
        value = if (avatarUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(avatarUri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }

    Column(Modifier.fillMaxSize().background(Color.White).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = Color(0xFF1A1A1A), fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("个人资料", color = Color(0xFF1A1A1A), fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onSave(editedName, editedPartner, editedAnniversary) }, contentPadding = PaddingValues(0.dp)) {
                Text("保存", color = Color(0xFF1A1A1A), fontSize = 15.sp)
            }
        }
        Spacer(Modifier.height(34.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(112.dp).clip(CircleShape).background(Color(0xFFF0F0F0)).clickable(onClick = onChooseAvatar),
                contentAlignment = Alignment.Center
            ) {
                if (avatar.value != null) {
                    Image(avatar.value!!.asImageBitmap(), contentDescription = "个人头像", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text(editedName.trim().firstOrNull()?.uppercase() ?: "M", color = Color(0xFF777777), fontFamily = FontFamily.Serif, fontSize = 42.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onChooseAvatar) { Text("更换头像", color = Color(0xFF777777), fontSize = 14.sp) }
        }
        Spacer(Modifier.height(30.dp))
        HorizontalDivider(color = Color(0xFFE8E8E8))
        OutlinedTextField(
            value = editedName, onValueChange = { editedName = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("我的昵称") },
            singleLine = true, colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF999999), unfocusedBorderColor = Color(0xFFE5E5E5),
                focusedLabelColor = Color(0xFF777777), cursorColor = Color(0xFF333333)
            )
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = editedPartner, onValueChange = { editedPartner = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("对方昵称") },
            singleLine = true, colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF999999), unfocusedBorderColor = Color(0xFFE5E5E5),
                focusedLabelColor = Color(0xFF777777), cursorColor = Color(0xFF333333)
            )
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = editedAnniversary, onValueChange = { editedAnniversary = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("纪念日") },
            placeholder = { Text("YYYY-MM-DD") }, singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF999999), unfocusedBorderColor = Color(0xFFE5E5E5),
                focusedLabelColor = Color(0xFF777777), cursorColor = Color(0xFF333333)
            )
        )
    }
}
