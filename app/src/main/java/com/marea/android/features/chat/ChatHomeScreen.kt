package com.marea.android.features.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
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

private data class ChatCharacter(
    val id: String,
    val name: String,
    val description: String
)

@Composable
fun ChatHomeScreen() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("marea_chat_local", Context.MODE_PRIVATE)
    }
    val characters = remember {
        mutableStateListOf<ChatCharacter>().apply {
            addAll(readCharacters(preferences.getString("characters", "[]") ?: "[]"))
        }
    }
    var showEditor by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var nameDraft by remember { mutableStateOf("") }
    var descriptionDraft by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<ChatCharacter?>(null) }

    fun persist() {
        val array = JSONArray()
        characters.forEach { character ->
            array.put(
                JSONObject()
                    .put("id", character.id)
                    .put("name", character.name)
                    .put("description", character.description)
            )
        }
        preferences.edit().putString("characters", array.toString()).apply()
    }

    fun openNewCharacter() {
        editingId = null
        nameDraft = ""
        descriptionDraft = ""
        showEditor = true
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF7F7F5)).padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("CONVERSATIONS", fontSize = 9.sp, letterSpacing = 2.sp, color = Color(0xFF888884))
                Spacer(Modifier.size(5.dp))
                Text("角色", fontSize = 29.sp, fontFamily = FontFamily.Serif, color = Color(0xFF242421))
            }
            TextButton(onClick = ::openNewCharacter) {
                Text("+ 添加角色", color = Color(0xFF343430), fontSize = 13.sp)
            }
        }
        Spacer(Modifier.size(16.dp))
        HorizontalDivider(color = Color(0xFFE4E3DF), thickness = 0.8.dp)
        if (characters.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(bottom = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = Color(0xFFECEBE7)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Text("♡", fontSize = 26.sp, color = Color(0xFF77756F))
                    }
                }
                Spacer(Modifier.size(15.dp))
                Text("这里还没有角色", fontSize = 16.sp, color = Color(0xFF343430))
                Spacer(Modifier.size(6.dp))
                Text("添加一个角色，开始整理你的对话空间。", fontSize = 12.sp, color = Color(0xFF85847F))
                Spacer(Modifier.size(14.dp))
                TextButton(onClick = ::openNewCharacter) {
                    Text("创建第一个角色", color = Color(0xFF343430))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(characters, key = { it.id }) { character ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = Color(0xFFECEBE7)
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        character.name.take(1),
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 19.sp,
                                        color = Color(0xFF55534E)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f).padding(start = 12.dp)
                            ) {
                                Text(character.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF292925))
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
                            TextButton(onClick = { pendingDelete = character }) {
                                Text("删除", color = Color(0xFF8A7772), fontSize = 12.sp)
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
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("角色名称") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = descriptionDraft,
                        onValueChange = { descriptionDraft = it },
                        label = { Text("简介 / 备注") },
                        minLines = 2,
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nameDraft.isNotBlank(),
                    onClick = {
                        val id = editingId
                        val updated = ChatCharacter(
                            id = id ?: UUID.randomUUID().toString(),
                            name = nameDraft.trim(),
                            description = descriptionDraft.trim()
                        )
                        val index = characters.indexOfFirst { it.id == id }
                        if (index >= 0) characters[index] = updated else characters.add(updated)
                        persist()
                        showEditor = false
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text("取消") }
            }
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
                    persist()
                    pendingDelete = null
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            }
        )
    }
}

private fun readCharacters(raw: String): List<ChatCharacter> {
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val name = item.optString("name").trim()
                if (name.isNotEmpty()) {
                    add(
                        ChatCharacter(
                            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = name,
                            description = item.optString("description")
                        )
                    )
                }
            }
        }
    }.getOrDefault(emptyList())
}
