package com.marea.android.features.chat

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class GalleryPhoto(
    val id: String,
    val uri: String,
    val caption: String = "",
    val at: Long = System.currentTimeMillis()
)

data class GalleryAlbum(
    val id: String,
    val name: String,
    val note: String = "",
    val coverUri: String? = null,
    val photos: List<GalleryPhoto> = emptyList(),
    val at: Long = System.currentTimeMillis()
)

/** 相册：本机存储，支持建相册、批量加图、文字小记、封面、删除。 */
object MareaGalleryStore {
    private const val PREFS = "marea_gallery"
    private const val KEY = "albums"
    const val DEFAULT_ALBUM = "default"
    val albums = mutableStateListOf<GalleryAlbum>()
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val parsed = runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val photosJson = item.optJSONArray("photos") ?: JSONArray()
                    val photos = buildList {
                        for (j in 0 until photosJson.length()) {
                            val p = photosJson.getJSONObject(j)
                            add(
                                GalleryPhoto(
                                    id = p.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    uri = p.optString("uri"),
                                    caption = p.optString("caption"),
                                    at = p.optLong("at", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                    add(
                        GalleryAlbum(
                            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = item.optString("name").ifBlank { "未命名" },
                            note = item.optString("note"),
                            coverUri = item.optString("coverUri").takeIf { it.isNotBlank() },
                            photos = photos,
                            at = item.optLong("at", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        albums.clear()
        albums.addAll(parsed)
        if (albums.none { it.id == DEFAULT_ALBUM }) {
            albums.add(0, GalleryAlbum(id = DEFAULT_ALBUM, name = "未分类", note = "还没有归进相册的图"))
            persist(context)
        }
    }

    private fun persist(context: Context) {
        val array = JSONArray()
        albums.forEach { album ->
            val photos = JSONArray()
            album.photos.forEach { p ->
                photos.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("uri", p.uri)
                        .put("caption", p.caption)
                        .put("at", p.at)
                )
            }
            array.put(
                JSONObject()
                    .put("id", album.id)
                    .put("name", album.name)
                    .put("note", album.note)
                    .put("coverUri", album.coverUri ?: "")
                    .put("at", album.at)
                    .put("photos", photos)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    private fun replace(context: Context, album: GalleryAlbum) {
        val index = albums.indexOfFirst { it.id == album.id }
        if (index >= 0) albums[index] = album else albums.add(album)
        persist(context)
    }

    fun createAlbum(context: Context, name: String, note: String) {
        load(context)
        replace(
            context,
            GalleryAlbum(id = UUID.randomUUID().toString(), name = name.ifBlank { "新相册" }, note = note)
        )
    }

    fun editAlbum(context: Context, id: String, name: String, note: String) {
        albums.firstOrNull { it.id == id }?.let { replace(context, it.copy(name = name.ifBlank { it.name }, note = note)) }
    }

    fun deleteAlbum(context: Context, id: String) {
        val target = albums.firstOrNull { it.id == id } ?: return
        if (id != DEFAULT_ALBUM) {
            val fallback = albums.firstOrNull { it.id == DEFAULT_ALBUM }
            if (fallback != null && target.photos.isNotEmpty()) {
                replace(context, fallback.copy(photos = fallback.photos + target.photos))
            }
        }
        albums.removeAll { it.id == id }
        persist(context)
    }

    fun addPhotos(context: Context, id: String, uris: List<String>) {
        val album = albums.firstOrNull { it.id == id } ?: return
        val now = System.currentTimeMillis()
        val newPhotos = uris.map { GalleryPhoto(id = UUID.randomUUID().toString(), uri = it, at = now) }
        replace(context, album.copy(photos = album.photos + newPhotos))
    }

    fun setCaption(context: Context, id: String, photoId: String, caption: String) {
        val album = albums.firstOrNull { it.id == id } ?: return
        replace(context, album.copy(photos = album.photos.map { if (it.id == photoId) it.copy(caption = caption) else it }))
    }

    fun setCover(context: Context, id: String, photoId: String) {
        val album = albums.firstOrNull { it.id == id } ?: return
        val photo = album.photos.firstOrNull { it.id == photoId } ?: return
        replace(context, album.copy(coverUri = photo.uri))
    }

    fun removePhoto(context: Context, id: String, photoId: String) {
        val album = albums.firstOrNull { it.id == id } ?: return
        replace(context, album.copy(photos = album.photos.filterNot { it.id == photoId }))
    }

    fun allPhotos(): List<Pair<String, GalleryPhoto>> = albums.flatMap { album -> album.photos.map { album.id to it } }

    /** 批量把照片移到另一个相簿（按 (albumId, photoId) 定位）。 */
    fun movePhotos(context: Context, items: List<Pair<String, String>>, toAlbumId: String) {
        if (items.isEmpty()) return
        val target = albums.firstOrNull { it.id == toAlbumId } ?: return
        val moving = mutableListOf<GalleryPhoto>()
        items.forEach { (albumId, photoId) ->
            if (albumId == toAlbumId) return@forEach
            val album = albums.firstOrNull { it.id == albumId } ?: return@forEach
            val photo = album.photos.firstOrNull { it.id == photoId } ?: return@forEach
            moving.add(photo)
            replace(context, album.copy(photos = album.photos.filterNot { it.id == photoId }))
        }
        if (moving.isNotEmpty()) {
            val fresh = albums.firstOrNull { it.id == toAlbumId } ?: target
            replace(context, fresh.copy(photos = fresh.photos + moving))
        }
    }

    /** 批量删除照片。 */
    fun removePhotos(context: Context, items: List<Pair<String, String>>) {
        if (items.isEmpty()) return
        val byAlbum = items.groupBy({ it.first }, { it.second })
        byAlbum.forEach { (albumId, photoIds) ->
            val album = albums.firstOrNull { it.id == albumId } ?: return@forEach
            replace(context, album.copy(photos = album.photos.filterNot { it.id in photoIds }))
        }
    }
}