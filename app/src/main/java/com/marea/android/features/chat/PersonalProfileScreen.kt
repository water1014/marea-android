package com.marea.android.features.chat

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.marea.android.core.preview.MareaLivePreview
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
    val design = MareaLivePreview.tokens
    val avatar = produceState<android.graphics.Bitmap?>(null, avatarUri) {
        value = if (avatarUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(avatarUri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }

    Column(
        Modifier.fillMaxSize().background(design.background).imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = design.horizontalPadding.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = design.ink, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("个人资料", color = design.ink, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onSave(editedName, editedPartner, editedAnniversary) }, contentPadding = PaddingValues(0.dp)) {
                Text("保存", color = design.ink, fontSize = 15.sp)
            }
        }
        Spacer(Modifier.height(design.profilePageTopGap.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(design.profilePageAvatarSize.dp).clip(CircleShape).background(design.line).clickable(onClick = onChooseAvatar),
                contentAlignment = Alignment.Center
            ) {
                if (avatar.value != null) {
                    Image(avatar.value!!.asImageBitmap(), contentDescription = "个人头像", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text(editedName.trim().firstOrNull()?.uppercase() ?: "M", color = design.muted, fontFamily = FontFamily.Serif, fontSize = (design.profilePageAvatarSize * 0.375f).sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onChooseAvatar) { Text("更换头像", color = design.muted, fontSize = 14.sp) }
        }
        Spacer(Modifier.height(30.dp))
        HorizontalDivider(color = design.line)
        OutlinedTextField(
            value = editedName, onValueChange = { editedName = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("我的昵称") },
            singleLine = true, colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = design.muted, unfocusedBorderColor = design.line,
                focusedLabelColor = design.muted, cursorColor = design.ink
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
