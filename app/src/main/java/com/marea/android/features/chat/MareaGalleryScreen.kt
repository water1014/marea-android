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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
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
/** 仿系统相册的缩略图块；选择模式下右上角带勾选圈。 */
@Composable
private fun GaThumb(
    context: Context,
    uri: String?,
    modifier: Modifier,
    selecting: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit = {}
) {
    val bitmap = galleryBitmap(context, uri)
    Box(modifier.clip(RoundedCornerShape(3.dp)).background(Color(0xFFF1F1F1)).clickable(onClick = onClick)) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (selecting) {
            Box(
                Modifier.align(Alignment.BottomEnd).padding(5.dp).size(20.dp).clip(CircleShape)
                    .background(if (selected) GaInk else Color(0x33FFFFFF))
                    .border(1.5.dp, if (selected) GaInk else Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) Text("✓", color = Color.White, fontSize = 11.sp)
            }
        }
    }
}
private fun yearOf(at: Long) = SimpleDateFormat("yyyy", Locale.getDefault()).format(Date(at))
private fun monthKey(at: Long) = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date(at))
private fun dayKey(at: Long) = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(at))
private fun parseKey(pattern: String, key: String): Date =
    runCatching { SimpleDateFormat(pattern, Locale.getDefault()).parse(key) }.getOrNull() ?: Date()
private fun monthTitle(key: String): String = SimpleDateFormat("yyyy 年 M 月", Locale.getDefault()).format(parseKey("yyyy-MM", key))
private fun dayTitle(key: String): String {
    val date = parseKey("yyyy-MM-dd", key)
    val week = SimpleDateFormat("EEEE", Locale.CHINESE).format(date)
    return SimpleDateFormat("M 月 d 日", Locale.getDefault()).format(date) + " · " + week
}
private sealed class GalleryScope {
    data class Year(val year: String) : GalleryScope()
    data class Month(val key: String) : GalleryScope()
    data class Day(val key: String) : GalleryScope()
    data class AlbumScope(val albumId: String) : GalleryScope()
}
private data class ViewerRequest(val scope: GalleryScope, val startPhotoId: String)
private fun photosFor(scope: GalleryScope): List<Pair<String, GalleryPhoto>> {
    val all = MareaGalleryStore.allPhotos().sortedByDescending { it.second.at }
    return when (scope) {
        is GalleryScope.Year -> all.filter { yearOf(it.second.at) == scope.year }
        is GalleryScope.Month -> all.filter { monthKey(it.second.at) == scope.key }
        is GalleryScope.Day -> all.filter { dayKey(it.second.at) == scope.key }
        is GalleryScope.AlbumScope -> all.filter { it.first == scope.albumId }
    }
}
/** 相册：仿系统相册（年/月/日分段 + 相簿 + 左右滑查看 + 批量选择移动/删除）。 */
@Composable
fun MareaGalleryScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MareaGalleryStore.load(context) }
    var tab by remember { mutableStateOf(1) } // 0 年 1 月 2 日 3 相簿
    var openAlbum by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var showNewAlbum by remember { mutableStateOf(false) }
    var showAlbumEditor by remember { mutableStateOf<GalleryAlbum?>(null) }
    var menuFor by remember { mutableStateOf<GalleryAlbum?>(null) }
    var viewer by remember { mutableStateOf<ViewerRequest?>(null) }
    var selecting by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<Pair<String, String>>() }
    var showMoveDialog by remember { mutableStateOf(false) }
    val albums = MareaGalleryStore.albums
    val allPhotos = MareaGalleryStore.allPhotos().sortedByDescending { it.second.at }
    val q = query.trim()
    val filtered = allPhotos.filter { q.isBlank() || it.second.caption.contains(q, true) || albums.firstOrNull { a -> a.id == it.first }?.name?.contains(q, true) == true }
    val albumPhotos = openAlbum?.let { id -> allPhotos.filter { it.first == id } } ?: emptyList()
    val addPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        val target = openAlbum ?: return@rememberLauncherForActivityResult
        if (uris.isNotEmpty()) {
            uris.forEach { uri -> runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
            MareaGalleryStore.addPhotos(context, target, uris.map { it.toString() })
        }
    }
    fun toggleSelect(albumId: String, photoId: String) {
        val key = albumId to photoId
        if (selected.contains(key)) selected.remove(key) else selected.add(key)
    }
    fun exitSelection() {
        selecting = false
        selected.clear()
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                when {
                    selecting -> exitSelection()
                    openAlbum != null -> openAlbum = null
                    else -> onBack()
                }
            }, contentPadding = PaddingValues(0.dp)) { Text(if (selecting) "取消" else "‹  返回", color = GaInk, fontSize = 15.sp) }
            Spacer(Modifier.weight(1f))
            if (openAlbum != null) {
                TextButton(onClick = { addPhotoPicker.launch(arrayOf("image/*")) }) { Text("添加", color = GaInk, fontSize = 14.sp) }
            }
            if (tab == 3 && openAlbum == null) {
                TextButton(onClick = { showNewAlbum = true }) { Text("新建相簿", color = GaInk, fontSize = 14.sp) }
            }
            if (allPhotos.isNotEmpty()) {
                TextButton(onClick = { if (selecting) exitSelection() else selecting = true }) {
                    Text(if (selecting) "完成" else "选择", color = GaInk, fontSize = 14.sp)
                }
            }
        }
        Box(Modifier.weight(1f)) {
            when {
                openAlbum != null -> AlbumDetailContent(
                    context = context,
                    album = albums.firstOrNull { it.id == openAlbum },
                    photos = albumPhotos,
                    selecting = selecting,
                    selected = selected,
                    onToggle = { photoId -> toggleSelect(openAlbum ?: MareaGalleryStore.DEFAULT_ALBUM, photoId) },
                    onOpen = { photo -> viewer = ViewerRequest(GalleryScope.AlbumScope(openAlbum ?: MareaGalleryStore.DEFAULT_ALBUM), photo.id) }
                )
                tab == 3 -> AlbumListContent(
                    context = context,
                    albums = albums,
                    onOpenAlbum = { openAlbum = it },
                    onMenu = { menuFor = it }
                )
                else -> PhotoTimelineContent(
                    context = context,
                    tab = tab,
                    photos = filtered,
                    totalCount = allPhotos.size,
                    query = query,
                    onQuery = { query = it },
                    selecting = selecting,
                    selected = selected,
                    onToggle = { albumId, photoId -> toggleSelect(albumId, photoId) },
                    onOpen = { scope, photoId -> viewer = ViewerRequest(scope, photoId) }
                )
            }
            if (selecting && selected.isNotEmpty()) {
                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .background(Color(0xE6FFFFFF))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("已选 ${selected.size} 项", color = GaInk, fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showMoveDialog = true }) { Text("移入相簿", color = GaInk, fontSize = 13.sp) }
                    TextButton(onClick = {
                        MareaGalleryStore.removePhotos(context, selected.toList())
                        exitSelection()
                    }) { Text("删除", color = Color(0xFFB3392B), fontSize = 13.sp) }
                }
            }
        }
        if (!selecting) {
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("年", "月", "日", "相簿").forEachIndexed { index, name ->
                    val active = tab == index && openAlbum == null
                    Column(
                        Modifier.clip(RoundedCornerShape(10.dp))
                            .clickable { tab = index; openAlbum = null }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(name, color = if (active) GaInk else GaMuted, fontSize = 14.sp)
                        Spacer(Modifier.height(3.dp))
                        Box(Modifier.size(4.dp).clip(CircleShape).background(if (active) GaInk else Color.Transparent))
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
                TextButton(onClick = { showAlbumEditor = album; menuFor = null }) { Text("改名与小记", color = GaInk) }
            },
            dismissButton = {
                Row {
                    if (album.id != MareaGalleryStore.DEFAULT_ALBUM) {
                        TextButton(onClick = { MareaGalleryStore.deleteAlbum(context, album.id); menuFor = null }) {
                            Text("删除相簿", color = Color(0xFFB3392B))
                        }
                    }
                    TextButton(onClick = { menuFor = null }) { Text("取消", color = GaMuted) }
                }
            },
            containerColor = Color.White
        )
    }
    if (showMoveDialog) {
        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("移到哪个相簿", color = GaInk, fontFamily = FontFamily.Serif) },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    albums.forEach { album ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                MareaGalleryStore.movePhotos(context, selected.toList(), album.id)
                                showMoveDialog = false
                                exitSelection()
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(album.name, color = GaInk, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text("${album.photos.size} 张", color = GaMuted, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMoveDialog = false }) { Text("取消", color = GaMuted) } },
            containerColor = Color.White
        )
    }
    viewer?.let { request ->
        GalleryViewerPager(
            context = context,
            initialScope = request.scope,
            startPhotoId = request.startPhotoId,
            onDismiss = { viewer = null }
        )
    }
}
@Composable
private fun PhotoTimelineContent(
    context: Context,
    tab: Int,
    photos: List<Pair<String, GalleryPhoto>>,
    totalCount: Int,
    query: String,
    onQuery: (String) -> Unit,
    selecting: Boolean,
    selected: List<Pair<String, String>>,
    onToggle: (String, String) -> Unit,
    onOpen: (GalleryScope, String) -> Unit
) {
    val title = when (tab) { 0 -> "年"; 1 -> "月"; else -> "日" }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 30.dp)) {
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("照片", color = GaInk, fontSize = 30.sp, fontFamily = FontFamily.Serif)
                    Spacer(Modifier.width(8.dp))
                    Text(title, color = GaMuted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 5.dp))
                    Spacer(Modifier.weight(1f))
                    Text("$totalCount 张", color = GaMuted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 5.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    query, onQuery, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("搜索小记或相簿", fontSize = 13.sp) },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        if (photos.isEmpty()) {
            item {
                Text(
                    if (totalCount == 0) "还没有照片。去「相簿」里打开未分类或新建一个相簿，再从右上角添加。"
                    else "没有符合条件的照片。",
                    color = GaMuted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 30.dp)
                )
            }
            return@LazyColumn
        }
        when (tab) {
            0 -> {
                val years = photos.groupBy { yearOf(it.second.at) }.toSortedMap(compareByDescending { it })
                years.forEach { (year, list) ->
                    item {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
                            Text(year, color = GaInk, fontSize = 26.sp, fontFamily = FontFamily.Serif)
                            Spacer(Modifier.width(8.dp))
                            Text("${list.size} 张", color = GaMuted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 5.dp))
                        }
                    }
                    chunkedRows(list, 3) { row ->
                        item {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 1.dp)) {
                                row.forEach { item ->
                                    val isSel = selected.contains(item.first to item.second.id)
                                    GaThumb(context, item.second.uri, Modifier.weight(1f).aspectRatio(1f).padding(1.dp), selecting, isSel) {
                                        if (selecting) onToggle(item.first, item.second.id) else onOpen(GalleryScope.Year(year), item.second.id)
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            1 -> {
                val months = photos.groupBy { monthKey(it.second.at) }.toSortedMap(compareByDescending { it })
                months.forEach { (key, list) ->
                    item {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(monthTitle(key), color = GaInk, fontSize = 17.sp, fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f))
                            Text("${list.size} 张", color = GaFaint, fontSize = 11.sp)
                        }
                    }
                    chunkedRows(list, 3) { row ->
                        item {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 1.dp)) {
                                row.forEach { item ->
                                    val isSel = selected.contains(item.first to item.second.id)
                                    GaThumb(context, item.second.uri, Modifier.weight(1f).aspectRatio(1f).padding(1.dp), selecting, isSel) {
                                        if (selecting) onToggle(item.first, item.second.id) else onOpen(GalleryScope.Month(key), item.second.id)
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            else -> {
                val days = photos.groupBy { dayKey(it.second.at) }.toSortedMap(compareByDescending { it })
                days.forEach { (key, list) ->
                    item {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(dayTitle(key), color = GaInk, fontSize = 16.sp, fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f))
                            Text("${list.size} 张", color = GaFaint, fontSize = 11.sp)
                        }
                    }
                    chunkedRows(list, 3) { row ->
                        item {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 1.dp)) {
                                row.forEach { item ->
                                    val isSel = selected.contains(item.first to item.second.id)
                                    GaThumb(context, item.second.uri, Modifier.weight(1f).aspectRatio(1f).padding(1.dp), selecting, isSel) {
                                        if (selecting) onToggle(item.first, item.second.id) else onOpen(GalleryScope.Day(key), item.second.id)
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
private fun <T> androidx.compose.foundation.lazy.LazyListScope.chunkedRows(list: List<T>, size: Int, rowItem: (List<T>) -> Unit) {
    list.chunked(size).forEach { row -> rowItem(row) }
}
@Composable
private fun AlbumListContent(
    context: Context,
    albums: List<GalleryAlbum>,
    onOpenAlbum: (String) -> Unit,
    onMenu: (GalleryAlbum) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("相簿", color = GaInk, fontSize = 30.sp, fontFamily = FontFamily.Serif)
                Spacer(Modifier.width(8.dp))
                Text("${albums.size} 个", color = GaMuted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 5.dp))
            }
            Spacer(Modifier.height(10.dp))
        }
        items(albums, key = { it.id }) { album ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpenAlbum(album.id) }.padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val cover = album.coverUri ?: album.photos.lastOrNull()?.uri
                GaThumb(context, cover, Modifier.size(64.dp)) { onOpenAlbum(album.id) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(album.name, color = GaInk, fontSize = 16.sp, fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "${album.photos.size} 张" + if (album.note.isNotBlank()) " · " + album.note else "",
                        color = GaMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = { onMenu(album) }, contentPadding = PaddingValues(0.dp)) { Text("⋯", color = GaMuted, fontSize = 16.sp) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF2F2F2)))
        }
    }
}
@Composable
private fun AlbumDetailContent(
    context: Context,
    album: GalleryAlbum?,
    photos: List<Pair<String, GalleryPhoto>>,
    selecting: Boolean,
    selected: List<Pair<String, String>>,
    onToggle: (String) -> Unit,
    onOpen: (GalleryPhoto) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(album?.name ?: "相簿", color = GaInk, fontSize = 24.sp, fontFamily = FontFamily.Serif)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${photos.size} 张" + if (!album?.note.isNullOrBlank()) " · " + album?.note else "",
                    color = GaMuted, fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        if (photos.isEmpty()) {
            item {
                Text("还没有照片。点右上角「添加」，可一次多选。", color = GaMuted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 30.dp))
            }
        } else {
            chunkedRows(photos, 3) { row ->
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 1.dp)) {
                        row.forEach { item ->
                            val isSel = selected.contains(item.first to item.second.id)
                            GaThumb(context, item.second.uri, Modifier.weight(1f).aspectRatio(1f).padding(1.dp), selecting, isSel) {
                                if (selecting) onToggle(item.second.id) else onOpen(item.second)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
@Composable
private fun AlbumEditorDialog(initial: GalleryAlbum?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新建相簿" else "相簿信息", color = GaInk, fontFamily = FontFamily.Serif) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("相簿名字") }, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), placeholder = { Text("留一句小记") }, shape = RoundedCornerShape(12.dp))
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(name.trim(), note.trim()) }) { Text("保存", color = GaInk) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = GaMuted) } },
        containerColor = Color.White
    )
}
/** 仿系统相册的大图查看：左右滑、页码、小记、设为封面、分享、删除。 */
@Composable
private fun GalleryViewerPager(
    context: Context,
    initialScope: GalleryScope,
    startPhotoId: String,
    onDismiss: () -> Unit
) {
    val photos = photosFor(initialScope)
    val startIndex = photos.indexOfFirst { it.second.id == startPhotoId }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = startIndex) { photos.size }
    val scope = rememberCoroutineScope()
    var showChrome by remember { mutableStateOf(true) }
    LaunchedEffect(photos.size) {
        if (photos.isEmpty()) onDismiss()
        else if (pagerState.currentPage >= photos.size) scope.launch { pagerState.scrollToPage(photos.size - 1) }
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                val item = photos.getOrNull(page)
                if (item != null) {
                    val bitmap = galleryBitmap(context, item.second.uri)
                    Box(Modifier.fillMaxSize().clickable { showChrome = !showChrome }, contentAlignment = Alignment.Center) {
                        if (bitmap != null) {
                            Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        }
                    }
                }
            }
            if (showChrome) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("‹ 返回", color = Color.White, fontSize = 14.sp) }
                    Spacer(Modifier.weight(1f))
                    Text("${pagerState.currentPage + 1} / ${photos.size}", color = Color.White, fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(56.dp))
                }
                val current = photos.getOrNull(pagerState.currentPage)
                if (current != null) {
                    val (albumId, photo) = current
                    var caption by remember(photo.id) { mutableStateOf(photo.caption) }
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .background(Color(0x99000000)).navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                caption, { caption = it },
                                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Color(0xFF222222)).padding(horizontal = 12.dp, vertical = 9.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                                decorationBox = { inner ->
                                    if (caption.isEmpty()) Text("给这张图写一句小记…", color = Color(0xFF777777), fontSize = 13.sp)
                                    inner()
                                }
                            )
                            TextButton(onClick = { MareaGalleryStore.setCaption(context, albumId, photo.id, caption.trim()) }) {
                                Text("保存", color = Color.White, fontSize = 13.sp)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { MareaGalleryStore.setCover(context, albumId, photo.id) }) { Text("设为封面", color = Color(0xFFCCCCCC), fontSize = 12.sp) }
                            TextButton(onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, photo.caption.ifBlank { "一张照片" })
                                    }
                                    context.startActivity(Intent.createChooser(intent, "分享"))
                                }
                            }) { Text("分享", color = Color(0xFFCCCCCC), fontSize = 12.sp) }
                            TextButton(onClick = { MareaGalleryStore.removePhoto(context, albumId, photo.id) }) {
                                Text("删除", color = Color(0xFFE0A0A0), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}