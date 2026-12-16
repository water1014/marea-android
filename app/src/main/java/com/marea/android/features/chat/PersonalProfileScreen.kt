package com.marea.android.features.chat

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marea.android.design.glass.mareaGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ProfileInk = Color(0xFF1A1A1A)
private val ProfileMuted = Color(0xFF8C8C8C)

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

    Column(
        Modifier.fillMaxSize().imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("‹  返回", color = ProfileInk, fontSize = 15.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("个人资料", color = ProfileInk, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }

        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(22.dp)).padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(Color(0xFFF0F0F0)).clickable(onClick = onChooseAvatar),
                contentAlignment = Alignment.Center
            ) {
                if (avatar.value != null) {
                    Image(avatar.value!!.asImageBitmap(), contentDescription = "个人头像", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text(
                        editedName.trim().firstOrNull()?.uppercase() ?: "M",
                        color = ProfileMuted,
                        fontFamily = FontFamily.Serif,
                        fontSize = 32.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                editedName.ifBlank { "你的名字" },
                color = ProfileInk,
                fontFamily = FontFamily.Serif,
                fontSize = 18.sp
            )
            Spacer(Modifier.height(4.dp))
            Text("PERSONAL PROFILE", color = ProfileMuted, fontSize = 9.sp, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onChooseAvatar) { Text("更换头像", color = ProfileMuted, fontSize = 13.sp) }
        }

        Spacer(Modifier.height(20.dp))
        Text("BASIC INFO", color = ProfileMuted, fontSize = 10.sp, letterSpacing = 1.8.sp, modifier = Modifier.padding(start = 6.dp))
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().mareaGlass(RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 14.dp)) {
            ProfileField("我的昵称", editedName) { editedName = it }
            Spacer(Modifier.height(12.dp))
            ProfileField("对方昵称", editedPartner) { editedPartner = it }
            Spacer(Modifier.height(12.dp))
            ProfileField("纪念日（YYYY-MM-DD）", editedAnniversary) { editedAnniversary = it }
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { onSave(editedName, editedPartner, editedAnniversary) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ProfileInk, contentColor = Color.White)
        ) { Text("保存", fontSize = 15.sp) }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ProfileField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFF9A9A9A),
            unfocusedBorderColor = Color(0xFFECECEC),
            focusedLabelColor = ProfileMuted,
            unfocusedLabelColor = ProfileMuted,
            cursorColor = ProfileInk
        )
    )
}