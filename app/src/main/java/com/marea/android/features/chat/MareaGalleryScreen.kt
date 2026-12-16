package com.marea.android.features.chat

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val GaInk = Color(0xFF1A1A1A)
private val GaMuted = Color(0xFF8C8C8C)
private val GaFaint = Color(0xFFBDBDBD)

@Composable
private fun galleryBitmap(context: Context, uri: String?): Bitmap? {
    val state = produceState<Bitmap?>(null, uri) {
        value = if (uri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
    }
    return state.value
}

@Composable
private fun GaThumb(context: Context, uri: String?, modifier: Modifier, onClick: () -> Unit = {}) {
    val bitmap = galleryBitmap(context, uri)
    Box(
        modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFF1F1F1)).clickable(onClick = onClick)
    ) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
fun MareaGalleryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaGalleryStore.load(context) }
    var openAlbum by remember { mutableStateOf<String?>(null) }
    var openMonth by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var showAlbumEditor by remember { mutableStateOf<GalleryAlbum?>(null) }
    var showNewAlbum by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<GalleryAlbum?>(null) }
    var viewer by remember { mutableStateOf<Pair<String, GalleryPhoto>?>(null) }

    val albums = MareaGalleryStore.albums
    val totalPhotos = albums.sumOf { it.photos.size }
    val months = albums.flatMap { it.photos }
        .groupBy { SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date(it.at)) }
        .toSortedMap(compareByDescending { it })

    val addPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        val target = openAlbum ?: return@rememberLauncherForActivityResult
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
            MareaGalleryStore.addPhotos(context, target, uris.map { it.toString() })
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                when {
                    viewer != null -> viewer = null
                    openAlbum != null || openMonth != null -> { openAlbum = null; openMonth = null }
                    else -> onBack()
                }
            }, contentPadding = PaddingValues(0.dp)) { Text("‹  返回", color = GaInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            if (openAlbum != null) {
                TextButton(onClick = { addPhotoPicker.launch(arrayOf("image/*")) }) { Text("添加照片", color = GaInk, fontSize = 14.sp) }
            } else if (openMonth == null) {
                TextButton(onClick = { showNewAlbum = true }) { Text("＋ 新建相册", color = GaInk, fontSize = 14.sp) }
            }
        }

        if (openMonth == null && openAlbum == null) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 40.dp)) {
                item {
                    Text("Our Gallery", color = GaInk, fontSize = 32.sp, fontFamily = FontFamily.Serif)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Every photograph you hand me, kept close.",
                        color = GaMuted,
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("THE ARCHIVE", color = GaMuted, fontSize = 9.sp, letterSpacing = 1.8.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("$totalPhotos 张 · ${albums.size} 个相册", color = GaMuted, fontSize = 11.sp)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        query,
                        { query = it },
                        Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search the archive", fontSize = 13.sp) },
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (months.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                            Text("INDEX", color = GaFaint, fontSize = 9.sp, letterSpacing = 1.4.sp)
                            Spacer(Modifier.width(10.dp))
                            months.forEach { (month, photos) ->
                                Box(
                                    Modifier.padding(end = 8.dp).clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFF2F2F2)).clickable { openMonth = month }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        SimpleDateFormat("MMM yyyy", Locale.ENGLISH).format(
                                            SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(month) ?: Date()
                                        ) + " · " + photos.size,
                                        color = GaInk,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }

                val filtered = albums.filter { album ->
                    query.isBlank() || album.name.contains(query.trim(), true) ||
                        album.photos.any { it.caption.contains(query.trim(), true) }
                }
                items(filtered, key = { it.id }) { album ->
                    val index = albums.indexOfFirst { it.id == album.id } + 1
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp).clickable { openAlbum = album.id }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("%02d".format(index), color = GaFaint, fontSize = 10.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(album.name, color = GaInk, fontSize = 16.sp, fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${album.photos.size} 张", color = GaMuted, fontSize = 11.sp)
                            TextButton(onClick = { menuFor = album }, contentPadding = PaddingValues(0.dp)) { Text("⋯", color = GaMuted, fontSize = 16.sp) }
                        }
                        if (album.note.isNotBlank()) {
                            Text(album.note, color = GaMuted, fontSize = 11.sp, modifier = Modifier.padding(start = 22.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row {
                            val previews = album.photos.takeLast(3).reversed()
                            previews.forEach { photo ->
                                GaThumb(context, photo.uri, Modifier.size(72.dp).padding(end = 6.dp)) { openAlbum = album.id }
                            }
                            Box(
                                Modifier.size(66.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x66F1F1F1))
                                    .clickable { openAlbum = album.id },
                                contentAlignment = Alignment.Center
                            ) { Text("＋", color = GaFaint, fontSize = 20.sp) }
                        }
                    }
                }
            }
        } else {
            val month = openMonth
            val title: String
            val photos: List<Pair<String, GalleryPhoto>>
            if (month != null) {
                title = SimpleDateFormat("yyyy 年 M 月", Locale.getDefault()).format(
                    SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(month) ?: Date()
                )
                photos = MareaGalleryStore.allPhotos().filter {
                    SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date(it.second.at)) == month
                }
            } else {
                val album = albums.firstOrNull { it.id == openAlbum }
                title = album?.name ?: "相册"
                photos = album?.photos?.map { album.id to it } ?: emptyList()
            }
            val sorted = photos.sortedByDescending { it.second.at }
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                Text(title, color = GaInk, fontSize = 24.sp, fontFamily = FontFamily.Serif)
                Spacer(Modifier.height(4.dp))
                Text("${sorted.size} 张 · 点图看大图、写小记", color = GaMuted, fontSize = 11.sp)
                Spacer(Modifier.height(14.dp))
                if (sorted.isEmpty()) {
                    Text(
                        if (openAlbum != null) "还没有照片。点右上角「添加照片」。" else "这个月没有照片。",
                        color = GaMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 30.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        items(sorted, key = { it.second.id }) { item ->
                            GaThumb(context, item.second.uri, Modifier.fillMaxWidth().aspectRatio(1f)) { viewer = item }
                        }
                    }
                }
            }
        }
    }

    if (showNewAlbum) {
        AlbumEditorDialog(initial = null, onDismiss = { showNewAlbum = false }) { name, note ->
            MareaGalleryStore.createAlbum(context, name, note)
            showNewAlbum = false
        }
    }
    showAlbumEditor?.let { album ->
        AlbumEditorDialog(initial = album, onDismiss = { showAlbumEditor = null }) { name, note ->
            MareaGalleryStore.editAlbum(context, album.id, name, note)
            showAlbumEditor = null
        }
    }
    menuFor?.let { album ->
        AlertDialog(
            onDismissRequest = { menuFor = null },
            title = { Text(album.name, color = GaInk, fontFamily = FontFamily.Serif) },
            text = { Text("${album.photos.size} 张", color = GaMuted, fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    showAlbumEditor = album
                    menuFor = null
                }) { Text("改名与小记", color = GaInk) }
            },
            dismissButton = {
                Row {
                    if (album.id != MareaGalleryStore.DEFAULT_ALBUM) {
                        TextButton(onClick = {
                            MareaGalleryStore.deleteAlbum(context, album.id)
                            menuFor = null
                        }) { Text("删除相册", color = Color(0xFFB3392B)) }
                    }
                    TextButton(onClick = { menuFor = null }) { Text("取消", color = GaMuted) }
                }
            },
            containerColor = Color.White
        )
    }

    viewer?.let { (albumId, photo) ->
        GalleryViewer(
            context = context,
            albumId = albumId,
            photo = photo,
            onDismiss = { viewer = null },
            onDelete = {
                MareaGalleryStore.removePhoto(context, albumId, photo.id)
                viewer = null
            }
        )
    }
}

@Composable
private fun AlbumEditorDialog(initial: GalleryAlbum?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新建相册" else "相册信息", color = GaInk, fontFamily = FontFamily.Serif) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    name,
                    { name = it },
                    Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("相册名字") },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    note,
                    { note = it },
                    Modifier.fillMaxWidth(),
                    placeholder = { Text("留一句相册的小记") },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(name.trim(), note.trim()) }) { Text("保存", color = GaInk) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = GaMuted) } },
        containerColor = Color.White
    )
}

@Composable
private fun GalleryViewer(
    context: Context,
    albumId: String,
    photo: GalleryPhoto,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val bitmap = galleryBitmap(context, photo.uri)
    var caption by remember(photo.id) { mutableStateOf(photo.caption) }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(Modifier.fillMaxSize().background(Color.Black)) {
            Box(Modifier.weight(1f).fillMaxWidth().clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                if (bitmap != null) {
                    Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        caption,
                        { caption = it },
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Color(0xFF222222)).padding(horizontal = 12.dp, vertical = 9.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                        decorationBox = { inner ->
                            if (caption.isEmpty()) Text("给这张图写一句小记…", color = Color(0xFF777777), fontSize = 13.sp)
                            inner()
                        }
                    )
                    TextButton(onClick = {
                        MareaGalleryStore.setCaption(context, albumId, photo.id, caption.trim())
                    }) { Text("保存", color = Color.White, fontSize = 13.sp) }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { MareaGalleryStore.setCover(context, albumId, photo.id) }) { Text("设为封面", color = Color(0xFFBBBBBB), fontSize = 12.sp) }
                    TextButton(onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, caption.ifBlank { "一张照片" })
                            }
                            context.startActivity(Intent.createChooser(intent, "分享"))
                        }
                    }) { Text("分享", color = Color(0xFFBBBBBB), fontSize = 12.sp) }
                    TextButton(onClick = onDelete) { Text("删除", color = Color(0xFFE0A0A0), fontSize = 12.sp) }
                    TextButton(onClick = onDismiss) { Text("关闭", color = Color.White, fontSize = 12.sp) }
                }
            }
        }
    }
}