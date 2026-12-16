package com.marea.android.features.chat

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class MomentComment(
    val id: String = UUID.randomUUID().toString(),
    val author: String,
    val text: String,
    val at: Long = System.currentTimeMillis()
)

data class Moment(
    val id: String,
    val author: String = "me", // me / partner
    val text: String,
    val imageUri: String?,
    val at: Long,
    val pinned: Boolean = false,
    val liked: Boolean = false,
    val likes: Int = 0,
    val comments: List<MomentComment> = emptyList()
)

/** 动态（说说）：本机存储，支持发布/图片/置顶/点赞/评论/删除。 */
object MareaMomentsStore {
    private const val PREFS = "marea_moments"
    private const val KEY = "items"
    val items = mutableStateListOf<Moment>()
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
                    val commentsJson = item.optJSONArray("comments") ?: JSONArray()
                    val comments = buildList {
                        for (j in 0 until commentsJson.length()) {
                            val c = commentsJson.getJSONObject(j)
                            add(
                                MomentComment(
                                    id = c.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    author = c.optString("author").ifBlank { "我" },
                                    text = c.optString("text"),
                                    at = c.optLong("at", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                    add(
                        Moment(
                            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                            author = item.optString("author").ifBlank { "me" },
                            text = item.optString("text"),
                            imageUri = item.optString("imageUri").takeIf { it.isNotBlank() },
                            at = item.optLong("at", System.currentTimeMillis()),
                            pinned = item.optBoolean("pinned", false),
                            liked = item.optBoolean("liked", false),
                            likes = item.optInt("likes", 0),
                            comments = comments
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        items.clear()
        items.addAll(parsed.sortedWith(compareByDescending<Moment> { it.pinned }.thenByDescending { it.at }))
    }

    private fun persist(context: Context) {
        val array = JSONArray()
        items.forEach { moment ->
            val comments = JSONArray()
            moment.comments.forEach { c ->
                comments.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("author", c.author)
                        .put("text", c.text)
                        .put("at", c.at)
                )
            }
            array.put(
                JSONObject()
                    .put("id", moment.id)
                    .put("author", moment.author)
                    .put("text", moment.text)
                    .put("imageUri", moment.imageUri ?: "")
                    .put("at", moment.at)
                    .put("pinned", moment.pinned)
                    .put("liked", moment.liked)
                    .put("likes", moment.likes)
                    .put("comments", comments)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    private fun resort() {
        val sorted = items.sortedWith(compareByDescending<Moment> { it.pinned }.thenByDescending { it.at })
        items.clear()
        items.addAll(sorted)
    }

    private fun replace(context: Context, moment: Moment) {
        val index = items.indexOfFirst { it.id == moment.id }
        if (index >= 0) items[index] = moment else items.add(moment)
        resort()
        persist(context)
    }

    fun publish(context: Context, text: String, imageUri: String?, author: String = "me") {
        load(context)
        replace(
            context,
            Moment(
                id = UUID.randomUUID().toString(),
                author = author,
                text = text,
                imageUri = imageUri,
                at = System.currentTimeMillis()
            )
        )
    }

    fun update(context: Context, id: String, text: String, imageUri: String?, author: String) {
        items.firstOrNull { it.id == id }?.let { moment ->
            replace(context, moment.copy(text = text, imageUri = imageUri, author = author))
        }
    }

    fun togglePin(context: Context, id: String) {
        items.firstOrNull { it.id == id }?.let { replace(context, it.copy(pinned = !it.pinned)) }
    }

    fun toggleLike(context: Context, id: String) {
        items.firstOrNull { it.id == id }?.let { moment ->
            val liked = !moment.liked
            replace(context, moment.copy(liked = liked, likes = (moment.likes + if (liked) 1 else -1).coerceAtLeast(0)))
        }
    }

    fun comment(context: Context, id: String, author: String, text: String) {
        items.firstOrNull { it.id == id }?.let { moment ->
            replace(context, moment.copy(comments = moment.comments + MomentComment(author = author, text = text)))
        }
    }

    fun removeComment(context: Context, id: String, commentId: String) {
        items.firstOrNull { it.id == id }?.let { moment ->
            replace(context, moment.copy(comments = moment.comments.filterNot { it.id == commentId }))
        }
    }

    fun remove(context: Context, id: String) {
        items.removeAll { it.id == id }
        persist(context)
    }
}