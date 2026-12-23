package com.marea.android.features.chat
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
data class ChatFileAttachment(
    val name: String,
    val path: String,
    val mime: String,
    val size: Long
)
data class ChatLink(val url: String, val title: String, val desc: String)
data class SearchHit(val title: String, val url: String, val snippet: String)
/** 让“他”自己上网查：不依赖外部 key，直接抓搜索结果页，给模型当上下文。 */
object MareaWebSearch {
    fun search(query: String, limit: Int = 5): List<SearchHit> {
        val q = URLEncoder.encode(query, "UTF-8")
        val fromBing = runCatching { parseBing(get("https://cn.bing.com/search?q=$q&setlang=zh-Hans"), limit) }.getOrDefault(emptyList())
        if (fromBing.isNotEmpty()) return fromBing
        val fromDdg = runCatching { parseDdg(get("https://html.duckduckgo.com/html/?q=$q"), limit) }.getOrDefault(emptyList())
        return fromDdg
    }
    private fun get(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 15000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
            setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.6")
            setRequestProperty("Accept-Encoding", "identity")
        }
        conn.inputStream.use { return it.bufferedReader(Charsets.UTF_8).readText() }
    }
    private fun stripTags(raw: String): String =
        raw.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ").trim()
    private fun parseBing(html: String, limit: Int): List<SearchHit> {
        val hits = mutableListOf<SearchHit>()
        Regex("<li class=\"b_algo\"[\\s\\S]*?</li>").findAll(html).forEach { match ->
            if (hits.size >= limit) return@forEach
            val block = match.value
            val href = Regex("href=\"(https?://[^\"]+)\"").find(block)?.groupValues?.get(1) ?: return@forEach
            val title = Regex("<h2[^>]*>([\\s\\S]*?)</h2>").find(block)?.groupValues?.get(1)?.let { stripTags(it) }.orEmpty()
            val snippet = Regex("<p[^>]*>([\\s\\S]*?)</p>").find(block)?.groupValues?.get(1)?.let { stripTags(it) }
                ?: Regex("<div class=\"b_caption\"[^>]*>([\\s\\S]*?)</div>").find(block)?.groupValues?.get(1)?.let { stripTags(it) }.orEmpty()
            if (title.isNotBlank()) hits.add(SearchHit(title, href, snippet.take(220)))
        }
        return hits
    }
    private fun parseDdg(html: String, limit: Int): List<SearchHit> {
        val titles = Regex("class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>([\\s\\S]*?)</a>").findAll(html).map {
            it.groupValues[1] to stripTags(it.groupValues[2])
        }.toList()
        val snippets = Regex("class=\"result__snippet\"[^>]*>([\\s\\S]*?)</a>").findAll(html).map { stripTags(it.groupValues[1]) }.toList()
        return titles.take(limit).mapIndexed { i, (url, title) ->
            SearchHit(title, url, snippets.getOrElse(i) { "" }.take(220))
        }.filter { it.title.isNotBlank() }
    }
    fun formatForPrompt(hits: List<SearchHit>): String = hits.mapIndexed { i, hit ->
        "${i + 1}. ${hit.title}\n   ${hit.url}\n   ${hit.snippet}"
    }.joinToString("\n")
}
/** 解析“他”的回复里的 [SEARCH]/[FILE]/[LINK]、把文件真的写出来。 */
object MareaChatArtifacts {
    private val fileRegex = Regex("\\[FILE\\s+name=\"([^\"]+)\"(?:\\s+mime=\"([^\"]*)\")?\\]\\s*([\\s\\S]*?)\\s*\\[/FILE\\]")
    private val linkRegex = Regex("\\[LINK\\s+url=\"([^\"]+)\"(?:\\s+title=\"([^\"]*)\")?(?:\\s+desc=\"([^\"]*)\")?\\s*\\]")
    private val searchRegex = Regex("\\[SEARCH\\]\\s*([\\s\\S]*?)\\s*\\[/SEARCH\\]")
    private val bareUrlRegex = Regex("https?://[^\\s\"'<>）)\\]]+")
    data class ParsedFile(val name: String, val mime: String, val content: String)
    data class Parsed(
        val text: String,
        val files: List<ParsedFile>,
        val links: List<ChatLink>,
        val searchQuery: String?
    )
    private fun attrsOf(raw: String): Map<String, String> =
        Regex("([A-Za-z_]+)\\s*=\\s*\"([^\"]*)\"").findAll(raw).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
    fun parse(raw: String): Parsed {
        var text = raw
        val files = mutableListOf<ParsedFile>()
        val fileBlock = Regex("\\[FILE\\b([^\\]]*)\\]([\\s\\S]*?)\\[/FILE\\]")
        text = fileBlock.replace(text) { m ->
            val attrs = attrsOf(m.groupValues[1])
            val name = attrs["name"]?.trim().orEmpty().ifBlank { "file.txt" }
            val mime = attrs["mime"]?.trim().orEmpty().ifBlank { mimeOf(name) }
            files.add(ParsedFile(sanitizeName(name), mime, m.groupValues[2].trim('\n', '\r')))
            ""
        }.trim()
        val links = mutableListOf<ChatLink>()
        val linkTag = Regex("\\[LINK\\b([\\s\\S]*?)\\]")
        text = linkTag.replace(text) { m ->
            val attrs = attrsOf(m.groupValues[1])
            val url = attrs["url"]?.trim().orEmpty()
            if (url.isNotBlank()) {
                links.add(ChatLink(url, attrs["title"]?.trim().orEmpty().ifBlank { hostOf(url) }, attrs["desc"]?.trim().orEmpty()))
            }
            ""
        }.trim()
        // 代码块（```html / ```svg / ```md ...）也自动变成真文件，不靠提示词
        val fenceSource = text
        text = Regex("```([A-Za-z0-9_+-]*)[ \\t]*\\r?\\n([\\s\\S]*?)```").replace(text) { m ->
            val code = m.groupValues[2].trim('\n', '\r')
            val ext = extForCodeBlock(m.groupValues[1], code)
            if (ext == null || code.isBlank()) return@replace m.value
            val beforeStart = maxOf(0, m.range.first - 200)
            val before = fenceSource.substring(beforeStart, maxOf(beforeStart, m.range.first))
            val guessed = Regex("[A-Za-z0-9_\\-\\u4e00-\\u9fa5]+\\." + ext).find(before)?.value
            val stamp = SimpleDateFormat("MMdd_HHmm", Locale.US).format(Date())
            val fileName = sanitizeName(guessed ?: ("文件_" + stamp + "." + ext))
            files.add(ParsedFile(fileName, mimeOf(fileName), code))
            ""
        }.trim()
        val searchQuery = searchRegex.find(text)?.groupValues?.get(1)?.trim()
        text = text.replace(searchRegex, "").trim()
        text = text.replace(Regex("\\[(?:LINK|FILE|SEARCH)\\b[^\\]]*$"), "").trim()
        bareUrlRegex.findAll(text).forEach { m ->
            val url = m.value.trimEnd('.', ',', '。', '，', ')', '）')
            if (links.none { it.url == url }) links.add(ChatLink(url, hostOf(url), ""))
        }
        text = text.replace(Regex("\\n{3,}"), "\n\n").trim()
        return Parsed(text, files, links, searchQuery?.takeIf { it.isNotBlank() })
    }
    /** 流式输出时先把标记隐藏掉，避免 [LINK]/[FILE] 原文闪在气泡里。 */
    fun stripForDisplay(raw: String): String {
        var t = raw
        t = t.replace(Regex("\\[FILE\\b[^\\]]*\\][\\s\\S]*?\\[/FILE\\]"), "")
        t = t.replace(Regex("\\[SEARCH\\][\\s\\S]*?\\[/SEARCH\\]"), "")
        t = t.replace(Regex("\\[LINK\\b[\\s\\S]*?\\]"), "")
        listOf("[LINK", "[FILE", "[SEARCH").forEach { tag ->
            val idx = t.indexOf(tag)
            if (idx >= 0) t = t.substring(0, idx)
        }
        return t.trimEnd()
    }
    private fun extForCodeBlock(lang: String, code: String): String? {
        val byLang = when (lang.lowercase()) {
            "html", "htm" -> "html"
            "svg" -> "svg"
            "md", "markdown" -> "md"
            "json" -> "json"
            "css" -> "css"
            "js", "javascript" -> "js"
            "python", "py" -> "py"
            "kotlin", "kt" -> "kt"
            "java" -> "java"
            "xml" -> "xml"
            "csv" -> "csv"
            "txt", "text", "plaintext" -> "txt"
            else -> null
        }
        if (byLang != null) return byLang
        val head = code.trimStart().take(200).lowercase()
        return when {
            head.startsWith("<!doctype") || head.contains("<html") || head.contains("<body") -> "html"
            head.startsWith("<svg") -> "svg"
            head.startsWith("{") || head.startsWith("[") -> "json"
            else -> null
        }
    }
    fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "md", "markdown" -> "text/markdown"
        "txt" -> "text/plain"
        "svg" -> "image/svg+xml"
        "html", "htm" -> "text/html"
        "json" -> "application/json"
        "csv" -> "text/csv"
        "xml" -> "text/xml"
        "js" -> "text/javascript"
        "kt", "java", "py", "css" -> "text/plain"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "pdf" -> "application/pdf"
        else -> "application/octet-stream"
    }
    fun sanitizeName(name: String): String = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80).ifBlank { "file.txt" }
    private fun hostOf(url: String): String = runCatching { URL(url).host.removePrefix("www.") }.getOrDefault(url)
    fun saveFiles(context: Context, files: List<ParsedFile>): List<ChatFileAttachment> {
        val dir = File(context.filesDir, "chat_files").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        return files.mapIndexed { index, file ->
            val safeName = sanitizeName(file.name)
            val local = File(dir, "${stamp}_${index}_$safeName")
            runCatching { local.writeText(file.content, Charsets.UTF_8) }
            exportToDownloads(context, safeName, file.mime, file.content)
            ChatFileAttachment(safeName, local.absolutePath, file.mime, local.length().takeIf { it > 0 } ?: file.content.toByteArray().size.toLong())
        }
    }
    /** 额外复制一份到公共下载目录 MAREA/，用户能从文件管理器拿到。 */
    /** 用户选的文件：复制进 App 目录（最多 8MB），文本类顺带导出到 Download/MAREA。 */
    /** 把用户选中的图片缩放压缩后拷进 App 私有目录，避免相册 URI 权限过期导致后面读不到图。 */
    fun saveUserImage(context: Context, uri: Uri): String? {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) } }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 1600) sample *= 2
        val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = runCatching {
            context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull() ?: return null
        val out = java.io.ByteArrayOutputStream()
        val ok = runCatching { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out) }.getOrDefault(false)
        bmp.recycle()
        if (!ok) return null
        val dir = File(context.filesDir, "chat_images").apply { mkdirs() }
        val file = File(dir, "img_" + System.currentTimeMillis() + "_" + (100 + (Math.random() * 900).toInt()) + ".jpg")
        val wrote = runCatching { file.writeBytes(out.toByteArray()); true }.getOrDefault(false)
        if (!wrote) return null
        return Uri.fromFile(file).toString()
    }
    fun importUserFile(context: Context, uri: Uri, name: String, mime: String): ChatFileAttachment? {
        val maxBytes = 8 * 1024 * 1024
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = java.io.ByteArrayOutputStream()
                val data = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(data)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) return null
                    buf.write(data, 0, read)
                }
                buf.toByteArray()
            }
        }.getOrNull() ?: return null
        val dir = File(context.filesDir, "chat_files").apply { mkdirs() }
        val safe = sanitizeName(name)
        val local = File(dir, System.currentTimeMillis().toString() + "_" + safe)
        runCatching { local.writeBytes(bytes) }
        if (isTextMime(mime)) runCatching { exportToDownloads(context, safe, mime, String(bytes, Charsets.UTF_8)) }
        return ChatFileAttachment(safe, local.absolutePath, mime, bytes.size.toLong())
    }
    private fun exportToDownloads(context: Context, name: String, mime: String, content: String) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MAREA")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MAREA").apply { mkdirs() }
                File(dir, name).writeText(content, Charsets.UTF_8)
            }
        }
    }
    fun readText(path: String, limit: Int = 200_000): String = runCatching {
        File(path).readText(Charsets.UTF_8).take(limit)
    }.getOrDefault("")
    /** 文档拆字：txt/md 直接读，docx 解 zip 里的 word/document.xml，老 .doc 尽力从二进制里捞。 */
    fun readableText(path: String, name: String, mime: String, limit: Int = 4000): String {
        val f = runCatching { File(path) }.getOrNull() ?: return ""
        if (!f.exists()) return ""
        val lower = name.lowercase(Locale.US)
        val isDoc = lower.endsWith(".doc") || lower.endsWith(".docx")
        if (isDoc) {
            docxText(f, limit)?.takeIf { it.isNotBlank() }?.let { return it }
            if (lower.endsWith(".doc")) docText(f, limit).takeIf { it.isNotBlank() }?.let { return it }
        }
        if (isTextMime(mime)) return readText(path, limit).trim()
        return ""
    }
    private fun unescapeXml(s: String): String = s
        .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
        .replace("&quot;", "\"").replace("&apos;", "'")
    private fun docxText(file: File, limit: Int): String? = runCatching {
        java.util.zip.ZipFile(file).use { zip ->
            val entry = zip.getEntry("word/document.xml") ?: return@use null
            val xml = zip.getInputStream(entry).bufferedReader().use { it.readText() }
            val out = StringBuilder()
            var i = 0
            while (i < xml.length && out.length < limit) {
                val a = xml.indexOf("<w:t>", i)
                val b = xml.indexOf("<w:t ", i)
                val t = listOf(a, b).filter { it >= 0 }.minOrNull() ?: break
                val gt = xml.indexOf('>', t)
                if (gt < 0) break
                val end = xml.indexOf("</w:t>", gt)
                if (end < 0) break
                out.append(unescapeXml(xml.substring(gt + 1, end)))
                val nextTag = xml.indexOf("<w:", end + 6)
                if (nextTag > 0) {
                    val chunk = xml.substring(end, nextTag)
                    if (chunk.contains("</w:p>")) out.append('\n')
                    else if (chunk.contains("<w:tab/>") || chunk.contains("<w:br/>")) out.append(' ')
                } else out.append('\n')
                i = end + 6
            }
            out.toString().trim().take(limit)
        }
    }.getOrNull()
    private fun docText(file: File, limit: Int): String = runCatching {
        val bytes = file.readBytes()
        if (bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            docxText(file, limit) ?: ""
        } else {
            val out = StringBuilder()
            val run = StringBuilder()
            var i = 0
            while (i + 1 < bytes.size && out.length < limit) {
                val c = ((bytes[i + 1].toInt() and 0xFF) shl 8) or (bytes[i].toInt() and 0xFF)
                val ok = c in 0x20..0x7E || c in 0x4E00..0x9FFF || c in 0x3000..0x303F || c in 0xFF00..0xFFEF || c == 0x000D || c == 0x000A
                if (ok) run.append(if (c == 0x000D || c == 0x000A) '\n' else c.toChar())
                else {
                    if (run.length >= 2) { out.append(run); out.append('\n') }
                    run.setLength(0)
                }
                i += 2
            }
            if (run.length >= 2) out.append(run)
            out.toString().trim().take(limit)
        }
    }.getOrDefault("")
    fun humanSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
    }
    fun extLabel(name: String): String = name.substringAfterLast('.', "").uppercase().ifBlank { "FILE" }
    fun isWebMime(mime: String, name: String): Boolean =
        mime.contains("svg") || mime.contains("html") || name.endsWith(".svg", true) || name.endsWith(".html", true)
    fun isTextMime(mime: String): Boolean =
        mime.startsWith("text/") || mime.contains("json") || mime.contains("xml") || mime.contains("javascript") || mime == "application/octet-stream"
}