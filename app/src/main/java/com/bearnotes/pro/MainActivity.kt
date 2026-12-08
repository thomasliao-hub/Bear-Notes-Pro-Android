package com.bearnotes.pro

import android.os.Bundle
import android.util.Log
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.bearnotes.pro.data.AppDatabase
import com.bearnotes.pro.data.Note
import com.bearnotes.pro.data.NotesRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val Canvas = Color(0xFFF7F5F1)
private val SurfaceWarm = Color(0xFFFFFEFC)
private val Ink = Color(0xFF292724)
private val Muted = Color(0xFF8B867F)
private val BearRed = Color(0xFFD85A58)

class MainActivity : ComponentActivity() {
    private lateinit var repository: NotesRepository
    private var activeNote by mutableStateOf<Note?>(null)
    private var notes by mutableStateOf<List<Note>>(emptyList())
    private var uiError by mutableStateOf<String?>(null)
    private var previousCrash by mutableStateOf<String?>(null)

    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try { filesDir.resolve("last-crash.txt").writeText(Log.getStackTraceString(error)) } catch (_: Throwable) { }
            previous?.uncaughtException(thread, error)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installCrashRecorder()
        super.onCreate(savedInstanceState)
        previousCrash = runCatching { filesDir.resolve("last-crash.txt").takeIf { it.exists() }?.readText() }.getOrNull()
        repository = NotesRepository(AppDatabase.get(this).noteDao())
        lifecycleScope.launch {
            repository.activeNotes().collectLatest { notes = it }
        }
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = BearRed, background = Canvas, surface = SurfaceWarm,
                onBackground = Ink, onSurface = Ink, secondary = Muted
            )) {
                BearApp(
                    notes = notes,
                    activeNote = activeNote,
                    onOpen = { id -> lifecycleScope.launch {
                        runCatching { repository.get(id) }.onSuccess { note ->
                            if (note == null) uiError = "这条笔记已不存在，请返回列表刷新。" else activeNote = note
                        }.onFailure { error -> uiError = Log.getStackTraceString(error) }
                    } },
                    onCreate = { lifecycleScope.launch {
                        runCatching { repository.create() }.mapCatching { repository.get(it) }
                            .onSuccess { note -> if (note == null) uiError = "笔记创建后未能读取，请重试。" else activeNote = note }
                            .onFailure { error -> uiError = Log.getStackTraceString(error) }
                    } },
                    onClose = { activeNote = null },
                    onSave = { title, body -> activeNote?.let { n -> lifecycleScope.launch { repository.save(n, title, body); activeNote = repository.get(n.id) } } },
                    onTrash = { activeNote?.let { n -> lifecycleScope.launch { repository.trash(n.id); activeNote = null } } },
                    errorText = uiError,
                    onDismissError = { uiError = null },
                    crashText = previousCrash,
                    onDismissCrash = { previousCrash = null; runCatching { filesDir.resolve("last-crash.txt").delete() } },
                    onCopyCrash = { text ->
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Bear Notes crash log", text))
                    }
                )
            }
        }
    }
}

@Composable
private fun BearApp(
    notes: List<Note>, activeNote: Note?, onOpen: (String) -> Unit,
    onCreate: () -> Unit, onClose: () -> Unit, onSave: (String, String) -> Unit, onTrash: () -> Unit,
    errorText: String?, onDismissError: () -> Unit, crashText: String?, onDismissCrash: () -> Unit, onCopyCrash: (String) -> Unit
) {
    BackHandler(enabled = activeNote != null) { onClose() }
    AnimatedContent(targetState = activeNote, label = "screen-transition") { note ->
        if (note == null) NotesHome(notes, onOpen, onCreate)
        else NoteEditor(note, onClose, onSave, onTrash)
    }
    val diagnostic = errorText ?: crashText
    if (diagnostic != null) {
        AlertDialog(
            onDismissRequest = { if (errorText != null) onDismissError() else onDismissCrash() },
            title = { Text(if (errorText != null) "操作失败（诊断信息）" else "检测到上次异常退出") },
            text = { Text(diagnostic.take(6000), maxLines = 18, overflow = TextOverflow.Ellipsis) },
            confirmButton = {
                TextButton(onClick = { onCopyCrash(diagnostic); if (errorText != null) onDismissError() else onDismissCrash() }) { Text("复制诊断信息") }
            },
            dismissButton = { TextButton(onClick = { if (errorText != null) onDismissError() else onDismissCrash() }) { Text("关闭") } }
        )
    }
}

@Composable
private fun NotesHome(notes: List<Note>, onOpen: (String) -> Unit, onCreate: () -> Unit) {
    var search by remember { mutableStateOf("") }
    val visible = remember(notes, search) { notes.filter { it.title.contains(search, true) || it.preview.contains(search, true) } }
    Box(Modifier.fillMaxSize().background(Canvas)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("BEAR NOTES PRO", color = BearRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("笔记", color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
                }
                IconButton(onClick = onCreate, modifier = Modifier.size(44.dp).clip(CircleShape).background(BearRed)) {
                    Icon(Icons.Outlined.Add, contentDescription = "新建笔记", tint = Color.White)
                }
            }
            Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFECE9E3)).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(9.dp))
                androidx.compose.material3.TextField(value = search, onValueChange = { search = it }, placeholder = { Text("搜索笔记", color = Muted) }, singleLine = true,
                    modifier = Modifier.weight(1f), colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent), textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 14.sp))
            }
            Row(Modifier.padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("最近编辑", fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("${visible.size} 篇", fontSize = 12.sp, color = Muted)
            }
            if (visible.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.EditNote, null, tint = Color(0xFFC9C2B8), modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(if (search.isBlank()) "开始记录你的灵感" else "没有找到相关笔记", color = Muted, fontSize = 14.sp)
                        if (search.isBlank()) Text("轻触右上角，写下第一篇笔记", color = Color(0xFFAAA39A), fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(visible, key = { it.id }) { note -> NoteRow(note) { onOpen(note.id) } }
                }
            }
        }
    }
}

@Composable
private fun NoteRow(note: Note, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(SurfaceWarm).clickable(onClick = onClick).padding(horizontal = 17.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(note.title.ifBlank { "无标题" }, fontSize = 15.sp, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (note.isPinned) { Spacer(Modifier.width(6.dp)); Icon(Icons.Outlined.PushPin, null, tint = BearRed, modifier = Modifier.size(13.dp)) }
            }
            if (note.preview.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(note.preview, color = Muted, fontSize = 12.sp, maxLines = 2, lineHeight = 18.sp, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(8.dp))
            Text(note.updatedAt.toRelativeLabel(), color = Color(0xFFAAA39A), fontSize = 10.sp)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = Color(0xFFC6BFB5), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun NoteEditor(note: Note, onClose: () -> Unit, onSave: (String, String) -> Unit, onTrash: () -> Unit) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var body by remember(note.id) { mutableStateOf(note.markdownCache) }
    val webViewRef = remember(note.id) { arrayOfNulls<WebView>(1) }
    Column(Modifier.fillMaxSize().background(SurfaceWarm).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onSave(title, body); onClose() }) {
                Icon(Icons.Outlined.ChevronLeft, null, tint = BearRed)
                Text("笔记", color = BearRed, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onSave(title, body) }) { Icon(Icons.Outlined.Check, "保存", tint = BearRed) }
            IconButton(onClick = onTrash) { Icon(Icons.Outlined.DeleteOutline, "移至废纸篓", tint = Muted) }
        }
        HorizontalDivider(color = Color(0xFFEDE9E3))
        androidx.compose.material3.TextField(value = title, onValueChange = { title = it }, placeholder = { Text("标题", color = Color(0xFFB4ADA3)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp), textStyle = androidx.compose.ui.text.TextStyle(fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink, letterSpacing = (-0.6).sp),
            colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
        AndroidView(factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = false
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript("window.setNoteContent(${body.toJsString()})", null)
                    }
                }
                addJavascriptInterface(object {
                    @JavascriptInterface fun onContentChanged(value: String) { body = value }
                }, "BearBridge")
                loadUrl("file:///android_asset/editor/index.html")
                webViewRef[0] = this
            }
        }, update = { view -> if (view.tag != note.id) { view.tag = note.id; view.evaluateJavascript("window.setNoteContent(${body.toJsString()})", null) } }, modifier = Modifier.fillMaxSize())
    }
    val latestTitle by rememberUpdatedState(title)
    val latestBody by rememberUpdatedState(body)
    val latestSave by rememberUpdatedState(onSave)
    DisposableEffect(note.id) {
        onDispose {
            latestSave(latestTitle, latestBody)
            webViewRef[0]?.let { view ->
                runCatching { view.stopLoading(); view.removeJavascriptInterface("BearBridge"); view.destroy() }
                webViewRef[0] = null
            }
        }
    }
}

private fun String.toJsString(): String = buildString {
    append('"'); forEach { c -> when (c) { '\\' -> append("\\\\"); '"' -> append("\\\""); '\n' -> append("\\n"); '\r' -> append("\\r"); '<' -> append("\\u003c"); else -> append(c) } }; append('"')
}
private fun Long.toRelativeLabel(): String {
    val mins = ((System.currentTimeMillis() - this).coerceAtLeast(0) / 60000)
    return when { mins < 1 -> "刚刚"; mins < 60 -> "${mins} 分钟前"; mins < 1440 -> "${mins / 60} 小时前"; else -> "${mins / 1440} 天前" }
}
