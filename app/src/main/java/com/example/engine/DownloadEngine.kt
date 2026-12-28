package com.example.engine

import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import com.example.core.DownloadRecord
import com.example.core.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DownloadEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onPersist: suspend (DownloadRecord) -> Unit,
    private val onSpeedTick: (id: String, speedBytesPerSec: Long) -> Unit,
    private val onBytesCommitted: (Long) -> Unit
) {
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val downloadDir: File
        get() = File(context.filesDir, "vela_downloads").apply { if (!exists()) mkdirs() }

    fun start(
        url: String,
        contentDisposition: String? = null,
        mimeType: String? = null,
        existingId: String? = null
    ): String {
        val id = existingId ?: "dl_${UUID.randomUUID().toString().take(10)}"
        val guessed = sanitizeName(
            URLUtil.guessFileName(url, contentDisposition, mimeType)
        )
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: resolveMime(guessed)
        val file = File(downloadDir, "${id}_$guessed")
        val initialBytes = if (existingId != null && file.exists()) file.length() else 0L

        val initialRecord = DownloadRecord(
            id = id,
            url = url,
            fileName = guessed,
            localPath = file.absolutePath,
            mimeType = resolvedMime,
            totalBytes = -1L,
            downloadedBytes = initialBytes,
            status = DownloadStatus.RUNNING.code,
            createdAt = System.currentTimeMillis()
        )

        activeJobs[id]?.cancel()
        val job = scope.launch(Dispatchers.IO) {
            onPersist(initialRecord)
            var downloaded = initialBytes
            var total = -1L
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 20_000
                    instanceFollowRedirects = true
                    if (downloaded > 0L) setRequestProperty("Range", "bytes=$downloaded-")
                }
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_OK && downloaded > 0L) {
                    downloaded = 0L
                } else if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                    onPersist(initialRecord.copy(status = DownloadStatus.FAILED.code, downloadedBytes = downloaded))
                    return@launch
                }

                val contentLen = conn.contentLengthLong
                total = when {
                    code == HttpURLConnection.HTTP_PARTIAL && contentLen > 0L -> downloaded + contentLen
                    contentLen > 0L -> contentLen
                    else -> -1L
                }

                val raf = RandomAccessFile(file, "rw")
                raf.use { out ->
                    if (downloaded > 0L) out.seek(downloaded) else out.setLength(0L)
                    conn.inputStream.use { input ->
                        val buffer = ByteArray(16 * 1024)
                        var lastTickAt = System.currentTimeMillis()
                        var bytesSinceTick = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read
                            bytesSinceTick += read
                            val now = System.currentTimeMillis()
                            if (now - lastTickAt >= 350L) {
                                val elapsed = (now - lastTickAt).coerceAtLeast(1L)
                                val speed = (bytesSinceTick * 1000L) / elapsed
                                onSpeedTick(id, speed)
                                onPersist(
                                    initialRecord.copy(
                                        totalBytes = total,
                                        downloadedBytes = downloaded,
                                        status = DownloadStatus.RUNNING.code
                                    )
                                )
                                bytesSinceTick = 0L
                                lastTickAt = now
                            }
                        }
                    }
                }
                onSpeedTick(id, 0L)
                onBytesCommitted(downloaded - initialBytes)
                onPersist(
                    initialRecord.copy(
                        totalBytes = if (total > 0L) total else downloaded,
                        downloadedBytes = downloaded,
                        status = DownloadStatus.COMPLETED.code
                    )
                )
            } catch (_: CancellationException) {
                onSpeedTick(id, 0L)
            } catch (_: Throwable) {
                onSpeedTick(id, 0L)
                onPersist(
                    initialRecord.copy(
                        totalBytes = total,
                        downloadedBytes = downloaded,
                        status = DownloadStatus.FAILED.code
                    )
                )
            } finally {
                conn?.disconnect()
                activeJobs.remove(id)
            }
        }
        activeJobs[id] = job
        return id
    }

    fun pause(record: DownloadRecord) {
        activeJobs.remove(record.id)?.cancel()
        scope.launch(Dispatchers.IO) {
            onSpeedTick(record.id, 0L)
            onPersist(record.copy(status = DownloadStatus.PAUSED.code))
        }
    }

    fun cancel(record: DownloadRecord) {
        activeJobs.remove(record.id)?.cancel()
        scope.launch(Dispatchers.IO) {
            runCatching { File(record.localPath).delete() }
            onSpeedTick(record.id, 0L)
            onPersist(record.copy(status = DownloadStatus.CANCELED.code, downloadedBytes = 0L))
        }
    }

    fun resume(record: DownloadRecord) {
        start(url = record.url, mimeType = record.mimeType, existingId = record.id)
    }

    fun removeFile(localPath: String) {
        runCatching { File(localPath).delete() }
    }

    fun openFile(record: DownloadRecord): Boolean {
        val file = File(record.localPath)
        if (!file.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, resolveMime(record.fileName).ifBlank { record.mimeType })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareFile(record: DownloadRecord): Boolean {
        val file = File(record.localPath)
        if (!file.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = resolveMime(record.fileName).ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, record.fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    companion object {
        fun sanitizeName(raw: String?): String {
            val fallback = "download"
            if (raw.isNullOrBlank()) return fallback
            val stripped = raw.substringAfterLast('/').substringAfterLast('\\')
                .replace(Regex("[\\r\\n:*?\"<>|]"), "_")
                .replace("..", "_")
                .trim(' ', '.')
            if (stripped.isBlank()) return fallback
            if (stripped.length <= 70) return stripped
            val ext = stripped.substringAfterLast('.', "")
            return if (ext.isNotEmpty() && ext.length <= 10) {
                val base = stripped.substringBeforeLast('.').take(70 - ext.length - 1)
                "$base.$ext"
            } else {
                stripped.take(70)
            }
        }

        fun resolveMime(fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (ext == "apk") return "application/vnd.android.package-archive"
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }

        fun formatBytes(bytes: Long): String {
            if (bytes < 0L) return "—"
            return when {
                bytes < 1024L -> "$bytes B"
                bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
                bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
                else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
            }
        }
    }
}
