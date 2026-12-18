package io.zam.luna.browser

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import io.zam.luna.data.db.DownloadDao
import io.zam.luna.data.db.DownloadEntity
import io.zam.luna.data.db.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.mozilla.geckoview.WebResponse
import java.io.File

data class DownloadBannerEvent(
    val id: Long,
    val fileName: String,
    val status: DownloadStatus,
    val fileUri: String = ""
)

class LunaDownloadManager(
    private val context: Context,
    private val dao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sysDm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private var pollJob: Job? = null

    var bannerEvent by mutableStateOf<DownloadBannerEvent?>(null)
        private set

    fun dismissBanner() {
        bannerEvent = null
    }

    fun enqueueFromResponse(response: WebResponse) {
        val url = response.uri
        if (url.isBlank()) return
        val contentDisposition = response.headers["Content-Disposition"] ?: response.headers["content-disposition"]
        val mimeType = (response.headers["Content-Type"] ?: response.headers["content-type"] ?: "application/octet-stream")
            .substringBefore(";").trim().ifBlank { "application/octet-stream" }
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .ifBlank { "download_${System.currentTimeMillis()}" }
        enqueue(url = url, fileName = fileName, mimeType = mimeType)
    }

    fun enqueue(url: String, fileName: String, mimeType: String) {
        scope.launch {
            val resolvedMime = mimeType.ifBlank {
                val ext = fileName.substringAfterLast('.', "").lowercase()
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
            }
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("Luna Download")
                setMimeType(resolvedMime)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
            val dmId = runCatching { sysDm.enqueue(request) }.getOrDefault(-1L)
            val status = if (dmId >= 0) DownloadStatus.QUEUED else DownloadStatus.FAILED
            val rowId = dao.insert(
                DownloadEntity(
                    downloadManagerId = dmId,
                    fileName = fileName,
                    mimeType = resolvedMime,
                    url = url,
                    status = status.name
                )
            )
            bannerEvent = DownloadBannerEvent(rowId, fileName, status)
            if (dmId >= 0) startPolling()
        }
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (isActive) {
                val active = dao.getActiveOnce()
                if (active.isEmpty()) break
                active.forEach { entry ->
                    if (entry.downloadManagerId < 0) return@forEach
                    val query = DownloadManager.Query().setFilterById(entry.downloadManagerId)
                    sysDm.query(query)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                            val dlCol = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                            val totalCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                            val uriCol = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)

                            val dmStatus = if (statusCol >= 0) cursor.getInt(statusCol) else DownloadManager.STATUS_RUNNING
                            val dlBytes = if (dlCol >= 0) cursor.getLong(dlCol).coerceAtLeast(0L) else entry.downloadedBytes
                            val totalBytes = if (totalCol >= 0) cursor.getLong(totalCol).coerceAtLeast(0L) else entry.totalBytes
                            val localUri = if (uriCol >= 0) cursor.getString(uriCol).orEmpty() else entry.fileUri

                            val mappedStatus = when (dmStatus) {
                                DownloadManager.STATUS_PENDING -> DownloadStatus.QUEUED
                                DownloadManager.STATUS_RUNNING -> DownloadStatus.RUNNING
                                DownloadManager.STATUS_PAUSED -> DownloadStatus.PAUSED
                                DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.COMPLETED
                                else -> DownloadStatus.FAILED
                            }
                            dao.updateProgress(
                                id = entry.id,
                                downloaded = dlBytes,
                                total = totalBytes,
                                status = mappedStatus.name,
                                fileUri = localUri
                            )
                            if (mappedStatus == DownloadStatus.COMPLETED && entry.status != DownloadStatus.COMPLETED.name) {
                                bannerEvent = DownloadBannerEvent(entry.id, entry.fileName, DownloadStatus.COMPLETED, localUri)
                            }
                        }
                    }
                }
                delay(650L)
            }
        }
    }

    fun retry(item: DownloadEntity) {
        scope.launch {
            dao.deleteById(item.id)
            enqueue(item.url, item.fileName, item.mimeType)
        }
    }

    fun delete(item: DownloadEntity, deleteFileFromDisk: Boolean) {
        scope.launch {
            if (item.downloadManagerId >= 0) {
                runCatching { sysDm.remove(item.downloadManagerId) }
            }
            if (deleteFileFromDisk && item.fileUri.isNotBlank()) {
                runCatching {
                    val uri = Uri.parse(item.fileUri)
                    if (uri.scheme == "file") uri.path?.let { File(it).delete() }
                    else context.contentResolver.delete(uri, null, null)
                }
            }
            dao.deleteById(item.id)
        }
    }

    fun openDownload(item: DownloadEntity, onError: (String) -> Unit) {
        val uri = resolveShareableUri(item)
        if (uri == null) {
            onError("File not found on device")
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Open ${item.fileName}")) }
            .onFailure { onError("No app installed to open this file") }
    }

    fun shareDownload(item: DownloadEntity, onError: (String) -> Unit) {
        val uri = resolveShareableUri(item)
        if (uri == null) {
            onError("File not found on device")
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share ${item.fileName}")) }
            .onFailure { onError("Unable to share file") }
    }

    fun copyUrl(url: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Download URL", url))
    }

    private fun resolveShareableUri(item: DownloadEntity): Uri? {
        if (item.fileUri.isNotBlank()) {
            val parsed = Uri.parse(item.fileUri)
            if (parsed.scheme == "content") return parsed
            if (parsed.scheme == "file") {
                val f = parsed.path?.let(::File)
                if (f != null && f.exists()) {
                    return runCatching {
                        FileProvider.getUriForFile(context, "io.zam.luna.fileprovider", f)
                    }.getOrNull()
                }
            }
        }
        val fallbackFile = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            item.fileName
        )
        return if (fallbackFile.exists()) {
            runCatching {
                FileProvider.getUriForFile(context, "io.zam.luna.fileprovider", fallbackFile)
            }.getOrNull()
        } else null
    }
}
