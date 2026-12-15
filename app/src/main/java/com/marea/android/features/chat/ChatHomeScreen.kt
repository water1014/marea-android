package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class ChatCharacter(val id: String, val name: String, val description: String)
private data class LocalMessage(val id: String, val text: String, val fromUser: Boolean)

@Composable
fun ChatHomeScreen() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("marea_chat_local", Context.MODE_PRIVATE) }
    val characters = remember {
        mutableStateListOf<ChatCharacter>().apply { addAll(readCharacters(preferences.getString("characters", "[]") ?: "[]")) }
    }
    var selectedCharacter by remember { mutableStateOf<ChatCharacter?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var nameDraft by remember { mutableStateOf("") }
    var descriptionDraft by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<ChatCharacter?>(null) }

    fun persistCharacters() {
        val array = JSONArray()
        characters.forEach { array.put(JSONObject().put("id", it.id).put("name", it.name).put("description", it.description)) }
        preferences.edit().putString("characters", array.toString()).apply()
    }
    fun openNewCharacter() {
        editingId = null
        nameDraft = ""
        descriptionDraft = ""
        showEditor = true
    }

    if (selectedCharacter != null) {
        LocalConversationScreen(selectedCharacter!!, preferences) { selectedCharacter = null }
    } else {
        Column(Modifier.fillMaxSize().background(Color.White).padding(horizontal = 22.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                TextButton(onClick = ::openNewCharacter) { Text("+", color = Color(0xFF343430), fontSize = 24.sp) }
            }
            if (characters.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(bottom = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        Modifier.size(66.dp).clickable(onClick = ::openNewCharacter),
                        shape = CircleShape,
                        color = Color(0xFF111111)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Text("♡", fontSize = 28.sp, color = Color.White)
                        }
                    }
                    Spacer(Modifier.size(14.dp))
                    TextButton(onClick = ::openNewCharacter) {
                        Text("添加角色", color = Color(0xFF111111), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(characters, key = { it.id }) { character ->
                        Surface(Modifier.fillMaxWidth().clickable { selectedCharacter = character }, shape = RoundedCornerShape(16.dp), color = Color.White) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                CharacterAvatar(character.name, 44)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(character.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF111111))
                                    if (character.description.isNotBlank()) {
                                        Spacer(Modifier.size(3.dp))
                                        Text(character.description, fontSize = 11.sp, color = Color(0xFF85847F), maxLines = 2)
                                    }
                                }
                                TextButton(onClick = {
                                    editingId = character.id
                                    nameDraft = character.name
                                    descriptionDraft = character.description
                                    showEditor = true
                                }) { Text("编辑", color = Color(0xFF5F5D57), fontSize = 12.sp) }
                                TextButton(onClick = { pendingDelete = character }) { Text("删除", color = Color(0xFF8A7772), fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editingId == null) "添加角色" else "编辑角色", fontFamily = FontFamily.Serif) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.OutlinedTextField(nameDraft, { nameDraft = it }, label = { Text("角色名称") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(descriptionDraft, { descriptionDraft = it }, label = { Text("简介 / 备注") }, minLines = 2, maxLines = 4)
                }
            },
            confirmButton = {
                TextButton(enabled = nameDraft.isNotBlank(), onClick = {
                    val id = editingId
                    val updated = ChatCharacter(id ?: UUID.randomUUID().toString(), nameDraft.trim(), descriptionDraft.trim())
                    val index = characters.indexOfFirst { it.id == id }
                    if (index >= 0) characters[index] = updated else characters.add(updated)
                    persistCharacters()
                    showEditor = false
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("取消") } }
        )
    }
    pendingDelete?.let { character ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除角色？") },
            text = { Text("“${character.name}”将从本机角色列表中移除。") },
            confirmButton = {
                TextButton(onClick = {
                    characters.removeAll { it.id == character.id }
                    persistCharacters()
                    pendingDelete = null
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun CharacterAvatar(name: String, diameter: Int) {
    Surface(Modifier.size(diameter.dp), shape = RoundedCornerShape(12.dp), color = Color(0xFF111111)) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            Text(name.take(1), fontFamily = FontFamily.Serif, fontSize = (diameter / 2.2f).sp, color = Color.White)
        }
    }
}

@Composable
private fun LocalConversationScreen(character: ChatCharacter, preferences: android.content.SharedPreferences, onBack: () -> Unit) {
    val context = LocalContext.current
    val storageKey = "messages_${character.id}"
    val messages = remember(character.id) {
        mutableStateListOf<LocalMessage>().apply { addAll(readMessages(preferences.getString(storageKey, "[]") ?: "[]")) }
    }
    var draft by remember(character.id) { mutableStateOf("") }
    var selectedMessage by remember { mutableStateOf<LocalMessage?>(null) }

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(
            Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹", fontSize = 28.sp, color = Color(0xFF343430)) }
            CharacterAvatar(character.name, 38)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(character.name, fontFamily = FontFamily.Serif, fontSize = 18.sp, color = Color(0xFF111111))
                if (character.description.isNotBlank()) Text(character.description, fontSize = 10.sp, color = Color(0xFF96948E), maxLines = 1)
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.Top
                ) {
                    if (!message.fromUser) {
                        CharacterAvatar(character.name, 36)
                        Spacer(Modifier.width(9.dp))
                    }
                    Surface(
                        modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { selectedMessage = message }),
                        shape = RoundedCornerShape( if (message.fromUser) 16.dp else 4.dp, 16.dp, 16.dp, 16.dp),
                        color = if (message.fromUser) Color(0xFF111111) else Color.White,
                        shadowElevation = 0.5.dp
                    ) {
                        Text(message.text, Modifier.padding(horizontal = 14.dp, vertical = 11.dp), fontSize = 14.sp, color = if (message.fromUser) Color.White else Color(0xFF111111))
                    }
                    if (message.fromUser) {
                        Spacer(Modifier.width(9.dp))
                        Surface(Modifier.size(36.dp), shape = RoundedCornerShape(12.dp), color = Color.White) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Text("我", fontSize = 13.sp, color = Color(0xFF111111))
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(Modifier.weight(1f), shape = RoundedCornerShape(18.dp), color = Color(0xFFF5F5F5)) {
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = Color(0xFF111111)),
                        decorationBox = { inner ->
                            if (draft.isEmpty()) Text("输入消息", fontSize = 14.sp, color = Color(0xFF777777))
                            inner()
                        },
                        maxLines = 4
                    )
                }
                TextButton(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        messages.add(LocalMessage(UUID.randomUUID().toString(), draft.trim(), true))
                        val array = JSONArray()
                        messages.forEach { array.put(JSONObject().put("id", it.id).put("text", it.text).put("fromUser", it.fromUser)) }
                        preferences.edit().putString(storageKey, array.toString()).apply()
                        draft = ""
                    }
                ) { Text("发送", color = Color(0xFF343430), fontWeight = FontWeight.Medium) }
            }
            Row(Modifier.fillMaxWidth().padding(start = 5.dp, top = 7.dp)) {
                Text("☻", fontSize = 21.sp, color = Color(0xFF111111), modifier = Modifier.clickable { draft += "😊" })
            }
        }
    }
    selectedMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { selectedMessage = null },
            title = { Text("消息操作", color = Color(0xFF111111), fontFamily = FontFamily.Serif) },
            confirmButton = {
                TextButton(onClick = {
                    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    manager.setPrimaryClip(android.content.ClipData.newPlainText("message", message.text))
                    selectedMessage = null
                }) { Text("复制", color = Color(0xFF111111)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        messages.removeAll { it.id == message.id }
                        val saved = JSONArray()
                        messages.forEach { saved.put(JSONObject().put("id", it.id).put("text", it.text).put("fromUser", it.fromUser)) }
                        preferences.edit().putString(storageKey, saved.toString()).apply()
                        selectedMessage = null
                    }) { Text("删除", color = Color(0xFF111111)) }
                    TextButton(onClick = { selectedMessage = null }) { Text("取消", color = Color(0xFF777777)) }
                }
            },
            containerColor = Color.White
        )
    }
}

private fun readCharacters(raw: String): List<ChatCharacter> = runCatching {
    val array = JSONArray(raw)
    buildList {
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val name = item.optString("name").trim()
            if (name.isNotEmpty()) add(ChatCharacter(item.optString("id").ifBlank { UUID.randomUUID().toString() }, name, item.optString("description")))
        }
    }
}.getOrDefault(emptyList())

private fun readMessages(raw: String): List<LocalMessage> = runCatching {
    val array = JSONArray(raw)
    buildList {
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val body = item.optString("text")
            if (body.isNotBlank()) add(LocalMessage(item.optString("id").ifBlank { UUID.randomUUID().toString() }, body, item.optBoolean("fromUser")))
        }
    }
}.getOrDefault(emptyList())
