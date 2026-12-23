package com.marea.android.features.chat
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.text.selection.SelectionContainer
private val AttInk = Color(0xFF1A1A1A)
private val AttMuted = Color(0xFF8C8C8C)
private val AttLine = Color(0xFFEFEFEF)
private val AttSoft = Color(0xFFF4F4F4)
fun openMareaLink(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
@Composable
fun MareaFileCard(att: ChatFileAttachment, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
            .border(1.dp, AttLine, RoundedCornerShape(16.dp)).clickable(onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().height(76.dp).background(AttSoft), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = Color(0xFF9C9C9C), modifier = Modifier.size(36.dp))
        }
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFFF1F1F1)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = Color(0xFF5A5A5A), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(att.name, color = AttInk, fontSize = 13.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(MareaChatArtifacts.extLabel(att.name) + " · " + MareaChatArtifacts.humanSize(att.size), color = AttMuted, fontSize = 10.sp)
            }
            Text("↗", color = AttMuted, fontSize = 15.sp)
        }
    }
}
@Composable
fun MareaLinkCard(link: ChatLink, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val host = remember(link.url) { runCatching { Uri.parse(link.url).host ?: link.url }.getOrDefault(link.url).removePrefix("www.") }
    Row(
        modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF4F4F4)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Link, contentDescription = null, tint = Color(0xFF6A6A6A), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(link.title.ifBlank { host }, color = AttInk, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(host, color = AttMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
/** 文件预览：svg/html 用 WebView 真渲染，文本类直接读出来，其他给文件信息。 */
@Composable
fun MareaAttachmentViewer(att: ChatFileAttachment, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val content = remember(att.path) { MareaChatArtifacts.readableText(att.path, att.name, att.mime, 200_000) }
    val isWeb = MareaChatArtifacts.isWebMime(att.mime, att.name)
    val isText = MareaChatArtifacts.isTextMime(att.mime)
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss, contentPadding = PaddingValues(6.dp)) { Text("‹ 返回", color = AttInk, fontSize = 14.sp) }
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)) {
                    Text(att.name, color = AttInk, fontSize = 14.sp, fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(MareaChatArtifacts.extLabel(att.name) + " · " + MareaChatArtifacts.humanSize(att.size) + " · 已存到 Download/MAREA", color = AttMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(AttLine))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    isWeb && content.isNotBlank() -> AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                                setBackgroundColor(android.graphics.Color.WHITE)
                                settings.javaScriptEnabled = att.name.endsWith(".html", true) || att.mime.contains("html")
                                settings.domStorageEnabled = true
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                            }
                        },
                        update = { web ->
                            if (web.tag != att.path) {
                                web.tag = att.path
                                if (att.name.endsWith(".svg", true) || att.mime.contains("svg")) {
                                    val html = "<html><body style='margin:0;background:#fff;display:flex;align-items:center;justify-content:center;height:100vh'>" + content + "</body></html>"
                                    web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
                                } else {
                                    web.loadDataWithBaseURL(null, content, "text/html", "utf-8", null)
                                }
                            }
                        }
                    )
                    isText || content.isNotBlank() -> SelectionContainer {
                        Text(
                            content.ifBlank { "（空文件）" },
                            color = AttInk,
                            fontSize = 12.5.sp,
                            lineHeight = 20.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)
                        )
                    }
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("这个文件不能直接预览，已在 Download/MAREA 里。", color = AttMuted, fontSize = 13.sp)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    runCatching {
                        val body = content.take(60000).ifBlank { att.path }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, att.name)
                            putExtra(Intent.EXTRA_TEXT, body)
                        }
                        context.startActivity(Intent.createChooser(intent, "分享文件"))
                    }
                }) { Text("分享", color = AttInk, fontSize = 13.sp) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("关闭", color = AttInk, fontSize = 13.sp) }
            }
        }
    }
}