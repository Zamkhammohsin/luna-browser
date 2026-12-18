package io.zam.luna.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import io.zam.luna.browser.GeckoRuntimeManager
import io.zam.luna.data.db.CredentialDao
import io.zam.luna.data.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

private val DocBg = Color(0xFF0E0E12)
private val DocSurface = Color(0xFF141418)
private val DocBorder = Color.White.copy(alpha = 0.13f)

@Composable
fun DocumentViewerScreen(
    uri: Uri,
    explicitMimeType: String?,
    settings: Settings,
    credentialDao: CredentialDao,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var docTitle by remember(uri) { mutableStateOf("Document") }
    var docExt by remember(uri) { mutableStateOf("") }
    var docMime by remember(uri) { mutableStateOf("application/octet-stream") }
    var stagedFile by remember(uri) { mutableStateOf<File?>(null) }
    var viewerUrl by remember(uri) { mutableStateOf<String?>(null) }
    var errorText by remember(uri) { mutableStateOf<String?>(null) }
    var snackMessage by remember { mutableStateOf<String?>(null) }

    val session = remember(uri) {
        val runtime = GeckoRuntimeManager.getOrCreate(context, settings, credentialDao)
        GeckoSession().apply {
            open(runtime)
        }
    }

    var localServer by remember(uri) { mutableStateOf<ServerSocket?>(null) }

    DisposableEffect(uri) {
        onDispose {
            runCatching { localServer?.close() }
            runCatching { session.close() }
        }
    }

    LaunchedEffect(uri, explicitMimeType) {
        errorText = null
        viewerUrl = null
        val prepared = withContext(Dispatchers.IO) {
            runCatching {
                val resolved = resolveDocMeta(context, uri, explicitMimeType)
                val cacheDir = File(context.cacheDir, "doc_viewer").apply { mkdirs() }
                val safeFileName = resolved.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val target = File(cacheDir, safeFileName)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                } ?: error("Unable to open document stream")

                val server = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
                Triple(resolved, target, server)
            }
        }

        prepared.onFailure { err ->
            errorText = err.message ?: "Failed to open document"
        }.onSuccess { (meta, file, server) ->
            docTitle = meta.fileName
            docExt = meta.ext
            docMime = meta.mimeType
            stagedFile = file
            localServer = server

            scope.launch(Dispatchers.IO) {
                while (isActive && !server.isClosed) {
                    val client = runCatching { server.accept() }.getOrNull() ?: break
                    launch(Dispatchers.IO) {
                        handleLocalDocRequest(context, client, file, meta)
                    }
                }
            }

            val port = server.localPort
            val targetUrl = if (meta.ext == "pdf") {
                "http://127.0.0.1:$port/document.pdf"
            } else {
                "http://127.0.0.1:$port/viewer.html?type=${meta.ext}"
            }
            viewerUrl = targetUrl
            session.loadUri(targetUrl)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (settings.amoledMode) Color.Black else DocBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            // Minimal smoked obsidian top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(DocSurface)
                    .border(BorderStroke(1.dp, DocBorder), RoundedCornerShape(18.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = docTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (docExt.isNotBlank()) {
                        Text(
                            text = docExt.uppercase() + " • Offline Viewer",
                            color = Color.White.copy(alpha = 0.56f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    enabled = stagedFile != null,
                    onClick = {
                        val file = stagedFile ?: return@IconButton
                        scope.launch(Dispatchers.IO) {
                            val saved = saveCopyToDownloads(context, file, docMime)
                            withContext(Dispatchers.Main) {
                                snackMessage = if (saved) "Saved to Downloads" else "Could not save copy"
                            }
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = "Save to Downloads",
                        tint = Color.White.copy(alpha = if (stagedFile != null) 0.9f else 0.35f)
                    )
                }

                IconButton(
                    enabled = stagedFile != null,
                    onClick = {
                        val file = stagedFile ?: return@IconButton
                        shareDocument(context, file, docMime)
                    }
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Share",
                        tint = Color.White.copy(alpha = if (stagedFile != null) 0.9f else 0.35f)
                    )
                }

                Row(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(BorderStroke(1.dp, DocBorder), RoundedCornerShape(12.dp))
                        .clickable(enabled = stagedFile != null) {
                            val file = stagedFile ?: return@clickable
                            openInExternalApp(context, file, docMime) {
                                snackMessage = "No external app found for ${docExt.uppercase()}"
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open in external app",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        "Open in…",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Document viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    errorText != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(DocSurface)
                                    .border(BorderStroke(1.dp, DocBorder), RoundedCornerShape(20.dp))
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "Unable to open document",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    errorText.orEmpty(),
                                    color = Color.White.copy(alpha = 0.68f),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                    viewerUrl == null -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color(0xFFA99BFF))
                        }
                    }
                    else -> {
                        AndroidView(
                            factory = { ctx ->
                                GeckoView(ctx).apply {
                                    setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
                                    setSession(session)
                                }
                            },
                            update = { view ->
                                if (view.session != session) {
                                    view.setSession(session)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        snackMessage?.let { msg ->
            LaunchedEffect(msg) {
                kotlinx.coroutines.delay(2200)
                snackMessage = null
            }
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                containerColor = DocSurface,
                contentColor = Color.White
            ) {
                Text(msg)
            }
        }
    }
}

private data class DocMeta(
    val fileName: String,
    val ext: String,
    val mimeType: String
)

private fun resolveDocMeta(context: Context, uri: Uri, explicitMime: String?): DocMeta {
    var displayName: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = c.getString(idx)
            }
        }
    }
    if (displayName.isNullOrBlank()) {
        displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "document"
    }

    val detectedMime = explicitMime?.takeIf { it.isNotBlank() && it != "*/*" }
        ?: context.contentResolver.getType(uri)
        ?: ""

    val extFromName = displayName!!.substringAfterLast('.', "").lowercase()
    val ext = when {
        extFromName in setOf("pdf", "docx", "xlsx", "pptx") -> extFromName
        detectedMime == "application/pdf" -> "pdf"
        detectedMime.contains("wordprocessingml") -> "docx"
        detectedMime.contains("spreadsheetml") -> "xlsx"
        detectedMime.contains("presentationml") -> "pptx"
        else -> extFromName.ifBlank { "pdf" }
    }

    val finalName = if (displayName!!.contains('.')) displayName!! else "$displayName.$ext"
    val mime = when (ext) {
        "pdf" -> "application/pdf"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        else -> detectedMime.ifBlank { "application/octet-stream" }
    }
    return DocMeta(finalName, ext, mime)
}

private fun handleLocalDocRequest(
    context: Context,
    socket: Socket,
    file: File,
    meta: DocMeta
) {
    socket.use { s ->
        val reader = BufferedReader(InputStreamReader(s.getInputStream()))
        val requestLine = reader.readLine() ?: return
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isEmpty()) break
        }
        val rawPath = requestLine.split(" ").getOrNull(1)?.substringBefore("?") ?: "/"
        val out = BufferedOutputStream(s.getOutputStream())

        when (rawPath) {
            "/viewer.html" -> sendAsset(context, out, "doc_viewer/viewer.html", "text/html; charset=utf-8")
            "/mammoth.browser.min.js" -> sendAsset(context, out, "doc_viewer/mammoth.browser.min.js", "application/javascript; charset=utf-8")
            "/xlsx.full.min.js" -> sendAsset(context, out, "doc_viewer/xlsx.full.min.js", "application/javascript; charset=utf-8")
            "/jszip.min.js" -> sendAsset(context, out, "doc_viewer/jszip.min.js", "application/javascript; charset=utf-8")
            "/document", "/document.pdf" -> {
                val contentType = if (rawPath == "/document.pdf") "application/pdf" else "application/octet-stream"
                val headers = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: $contentType\r\n")
                    append("Content-Length: ${file.length()}\r\n")
                    if (rawPath == "/document.pdf") {
                        append("Content-Disposition: inline; filename=\"${meta.fileName}\"\r\n")
                    }
                    append("Cache-Control: no-store\r\n")
                    append("Connection: close\r\n\r\n")
                }
                out.write(headers.toByteArray(Charsets.UTF_8))
                FileInputStream(file).use { fis -> fis.copyTo(out) }
                out.flush()
            }
            else -> {
                val body = "Not Found".toByteArray(Charsets.UTF_8)
                val headers = "HTTP/1.1 404 Not Found\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                out.write(headers.toByteArray(Charsets.UTF_8))
                out.write(body)
                out.flush()
            }
        }
    }
}

private fun sendAsset(
    context: Context,
    out: BufferedOutputStream,
    assetPath: String,
    contentType: String
) {
    val bytes = context.assets.open(assetPath).use { it.readBytes() }
    val headers = buildString {
        append("HTTP/1.1 200 OK\r\n")
        append("Content-Type: $contentType\r\n")
        append("Content-Length: ${bytes.size}\r\n")
        append("Cache-Control: no-store\r\n")
        append("Connection: close\r\n\r\n")
    }
    out.write(headers.toByteArray(Charsets.UTF_8))
    out.write(bytes)
    out.flush()
}

private fun shareDocument(context: Context, file: File, mimeType: String) {
    val providerUri = FileProvider.getUriForFile(context, "io.zam.luna.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, providerUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
}

private fun openInExternalApp(
    context: Context,
    file: File,
    mimeType: String,
    onNoApp: () -> Unit
) {
    val providerUri = FileProvider.getUriForFile(context, "io.zam.luna.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(providerUri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Open in…"))
    }.onFailure {
        onNoApp()
    }
}

@Suppress("DEPRECATION")
private fun saveCopyToDownloads(context: Context, file: File, mimeType: String): Boolean = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, file.name)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(destUri)?.use { out ->
            FileInputStream(file).use { inp -> inp.copyTo(out) }
        } ?: return false
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(destUri, values, null, null)
    } else {
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        downloads.mkdirs()
        file.copyTo(File(downloads, file.name), overwrite = true)
    }
    true
}.getOrDefault(false)
