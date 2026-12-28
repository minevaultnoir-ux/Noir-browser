package com.example.browser

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.example.MainActivity
import com.example.R
import com.example.data.BrowserRepository
import com.example.data.DownloadEntity
import com.example.data.UrlUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight resumable HTTP/HTTPS & blob downloader.
 * Handles redirects (up to 8 hops), login cookies per space profile, Range pause/resume
 * across network drops or app restarts, progress/speed notifications, and FileProvider APK install.
 */
class ResumableDownloader(
    private val context: Context,
    private val repository: BrowserRepository,
    private val onToast: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pauseFlags = ConcurrentHashMap<Long, AtomicBoolean>()
    private val cancelFlags = ConcurrentHashMap<Long, AtomicBoolean>()

    private fun downloadsDir(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: File(context.filesDir, "downloads")
        if (!base.exists()) base.mkdirs()
        return base
    }

    private fun uniqueFile(desiredName: String): File {
        val clean = SafeWebViewFactory.sanitizeDownloadName(desiredName)
        var target = File(downloadsDir(), clean)
        if (!target.exists()) return target
        val stem = clean.substringBeforeLast('.', clean)
        val ext = clean.substringAfterLast('.', "")
        var idx = 1
        while (target.exists() && idx < 500) {
            val candidate = if (ext.isNotEmpty() && clean.contains('.')) "${stem}_($idx).$ext" else "${stem}_($idx)"
            target = File(downloadsDir(), candidate)
            idx++
        }
        return target
    }

    fun startDownload(
        url: String,
        fileName: String,
        mimeType: String,
        userAgent: String?,
        spaceId: String,
        isPrivate: Boolean
    ) {
        val cleanUrl = UrlUtils.stripControlChars(url).trim()
        if (!UrlUtils.isSafeHttpUrl(cleanUrl)) {
            onToast(context.getString(R.string.download_failed))
            return
        }
        val destFile = uniqueFile(fileName)
        scope.launch {
            val recordId = repository.recordDownload(
                fileName = destFile.name,
                url = cleanUrl,
                downloadId = -1L,
                mimeType = mimeType,
                status = DownloadEntity.STATUS_RUNNING,
                totalBytes = -1L,
                downloadedBytes = 0L,
                localPath = destFile.absolutePath,
                spaceId = spaceId
            )
            launchTransfer(recordId, cleanUrl, destFile, mimeType, userAgent, spaceId, isPrivate, "")
        }
        onToast(context.getString(R.string.download_started, destFile.name))
    }

    fun saveBlobBase64(dataUri: String, suggestedName: String, mimeType: String, spaceId: String) {
        scope.launch {
            runCatching {
                val comma = dataUri.indexOf(',')
                if (comma < 0) error("Invalid blob payload")
                val encoded = dataUri.substring(comma + 1)
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                val dest = uniqueFile(suggestedName)
                FileOutputStream(dest).use { it.write(bytes) }
                val id = repository.recordDownload(
                    fileName = dest.name,
                    url = "blob:${dest.name}",
                    downloadId = -1L,
                    mimeType = mimeType.ifBlank { resolveMime(dest.name) },
                    status = DownloadEntity.STATUS_SUCCESS,
                    totalBytes = bytes.size.toLong(),
                    downloadedBytes = bytes.size.toLong(),
                    localPath = dest.absolutePath,
                    spaceId = spaceId
                )
                postNotification(id.toInt(), dest.name, 100, bytes.size.toLong(), bytes.size.toLong(), true, null)
                onToast(context.getString(R.string.download_completed, dest.name))
            }.onFailure {
                onToast(context.getString(R.string.download_failed))
            }
        }
    }

    fun pause(id: Long) {
        pauseFlags[id]?.set(true)
    }

    fun cancel(id: Long) {
        cancelFlags[id]?.set(true)
        activeJobs[id]?.cancel()
        scope.launch {
            val item = repository.findDownloadById(id) ?: return@launch
            if (item.localPath.isNotBlank()) {
                runCatching { File(item.localPath).delete() }
            }
            repository.updateDownloadProgress(
                id = id,
                status = DownloadEntity.STATUS_CANCELLED,
                downloadedBytes = 0L,
                totalBytes = item.totalBytes,
                speedBytesPerSec = 0L,
                localPath = "",
                errorMessage = "",
                supportsResume = false,
                etag = ""
            )
            cancelNotification(id.toInt())
        }
    }

    fun resumeOrRetry(item: DownloadEntity, userAgent: String?) {
        if (!UrlUtils.isSafeHttpUrl(item.url)) return
        val destFile = if (item.localPath.isNotBlank()) File(item.localPath) else uniqueFile(item.fileName)
        launchTransfer(
            id = item.id,
            url = item.url,
            destFile = destFile,
            mimeType = item.mimeType,
            userAgent = userAgent,
            spaceId = item.spaceId,
            isPrivate = false,
            previousEtag = item.etag
        )
    }

    private fun launchTransfer(
        id: Long,
        url: String,
        destFile: File,
        mimeType: String,
        userAgent: String?,
        spaceId: String,
        isPrivate: Boolean,
        previousEtag: String
    ) {
        activeJobs[id]?.cancel()
        val pauseFlag = AtomicBoolean(false)
        val cancelFlag = AtomicBoolean(false)
        pauseFlags[id] = pauseFlag
        cancelFlags[id] = cancelFlag

        activeJobs[id] = scope.launch {
            var currentUrl = url
            var conn: HttpURLConnection? = null
            var downloaded = if (destFile.exists()) destFile.length() else 0L
            var total = -1L
            var supportsResume = false
            var etag = previousEtag

            try {
                // Follow up to 8 redirects manually so cookies & Range headers stay intact
                var hops = 0
                while (hops < 8) {
                    val candidate = HttpURLConnection::class.java.cast(URL(currentUrl).openConnection())
                        ?: error("Connection failed")
                    candidate.instanceFollowRedirects = false
                    candidate.useCaches = false
                    candidate.connectTimeout = 15_000
                    candidate.readTimeout = 20_000
                    if (!userAgent.isNullOrBlank()) {
                        candidate.setRequestProperty("User-Agent", UrlUtils.stripControlChars(userAgent))
                    }
                    if (!isPrivate) {
                        val cookies = ProfileManager.cookieManagerFor(spaceId, false).getCookie(currentUrl)
                        if (!cookies.isNullOrBlank()) {
                            candidate.setRequestProperty("Cookie", UrlUtils.stripControlChars(cookies))
                        }
                    }
                    if (downloaded > 0L) {
                        candidate.setRequestProperty("Range", "bytes=$downloaded-")
                        if (etag.isNotBlank()) candidate.setRequestProperty("If-Range", etag)
                    }
                    candidate.connect()
                    val code = candidate.responseCode
                    if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                        val loc = candidate.getHeaderField("Location")
                        candidate.disconnect()
                        if (loc.isNullOrBlank()) error("Empty redirect")
                        val nextUrl = URL(URL(currentUrl), loc).toString()
                        if (!UrlUtils.isSafeHttpUrl(nextUrl)) error("Unsafe redirect scheme")
                        currentUrl = nextUrl
                        hops++
                        continue
                    }
                    conn = candidate
                    break
                }

                val activeConn = conn ?: error("Too many redirects")
                val code = activeConn.responseCode
                val acceptRanges = activeConn.getHeaderField("Accept-Ranges")
                etag = activeConn.getHeaderField("ETag").orEmpty()

                if (code == 416 && downloaded > 0L) {
                    val contentRange = activeConn.getHeaderField("Content-Range")
                    val serverTotal = contentRange?.substringAfterLast('/')?.toLongOrNull() ?: -1L
                    if (serverTotal > 0L && downloaded >= serverTotal) {
                        repository.updateDownloadProgress(
                            id, DownloadEntity.STATUS_SUCCESS, downloaded, serverTotal, 0L,
                            destFile.absolutePath, "", true, etag
                        )
                        postNotification(id.toInt(), destFile.name, 100, downloaded, serverTotal, true, null)
                        onToast(context.getString(R.string.download_completed, destFile.name))
                        return@launch
                    } else {
                        error("HTTP 416")
                    }
                } else if (code == HttpURLConnection.HTTP_PARTIAL) {
                    supportsResume = true
                    val contentRange = activeConn.getHeaderField("Content-Range")
                    total = contentRange?.substringAfterLast('/')?.toLongOrNull() ?: -1L
                } else if (code == HttpURLConnection.HTTP_OK) {
                    supportsResume = acceptRanges?.contains("bytes", ignoreCase = true) == true
                    if (downloaded > 0L) {
                        // Server did not honor Range — restart cleanly and notify user
                        downloaded = 0L
                        if (destFile.exists()) destFile.delete()
                        onToast(context.getString(R.string.download_resume_unsupported))
                    }
                    total = activeConn.contentLengthLong
                } else {
                    error("HTTP $code")
                }

                repository.updateDownloadProgress(
                    id, DownloadEntity.STATUS_RUNNING, downloaded, total, 0L,
                    destFile.absolutePath, "", supportsResume, etag
                )

                val raf = RandomAccessFile(destFile, "rw")
                if (code == HttpURLConnection.HTTP_OK && downloaded == 0L) {
                    raf.setLength(0L)
                }
                raf.seek(downloaded)
                val buf = ByteArray(64 * 1024)
                var lastReportMs = System.currentTimeMillis()
                var lastUsageFlushMs = lastReportMs
                var bytesSinceReport = 0L
                var bytesSinceUsageFlush = 0L

                activeConn.inputStream.use { input ->
                    raf.use { out ->
                        while (true) {
                            if (cancelFlag.get()) return@launch
                            if (pauseFlag.get()) {
                                if (bytesSinceUsageFlush > 0L) {
                                    repository.addUsage(bytesDelta = bytesSinceUsageFlush)
                                    bytesSinceUsageFlush = 0L
                                }
                                repository.updateDownloadProgress(
                                    id, DownloadEntity.STATUS_PAUSED, downloaded, total, 0L,
                                    destFile.absolutePath, "", supportsResume, etag
                                )
                                cancelNotification(id.toInt())
                                return@launch
                            }
                            val read = input.read(buf)
                            if (read <= 0) break
                            out.write(buf, 0, read)
                            downloaded += read
                            bytesSinceReport += read
                            bytesSinceUsageFlush += read

                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 500L) {
                                val elapsed = (now - lastReportMs).coerceAtLeast(1L)
                                val speed = (bytesSinceReport * 1000L) / elapsed
                                repository.updateDownloadProgress(
                                    id, DownloadEntity.STATUS_RUNNING, downloaded, total, speed,
                                    destFile.absolutePath, "", supportsResume, etag
                                )
                                val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else -1
                                postNotification(id.toInt(), destFile.name, pct, downloaded, total, false, null)
                                bytesSinceReport = 0L
                                lastReportMs = now
                            }
                            if (now - lastUsageFlushMs >= 1_500L && bytesSinceUsageFlush > 0L) {
                                repository.addUsage(bytesDelta = bytesSinceUsageFlush)
                                bytesSinceUsageFlush = 0L
                                lastUsageFlushMs = now
                            }
                        }
                    }
                }

                if (bytesSinceUsageFlush > 0L) {
                    repository.addUsage(bytesDelta = bytesSinceUsageFlush)
                }
                val finalTotal = if (total > 0L) total else downloaded
                repository.updateDownloadProgress(
                    id, DownloadEntity.STATUS_SUCCESS, downloaded, finalTotal, 0L,
                    destFile.absolutePath, "", supportsResume, etag
                )
                postNotification(id.toInt(), destFile.name, 100, downloaded, finalTotal, true, null)
                onToast(context.getString(R.string.download_completed, destFile.name))
            } catch (e: Exception) {
                if (cancelFlag.get()) return@launch
                if (pauseFlag.get()) {
                    repository.updateDownloadProgress(
                        id, DownloadEntity.STATUS_PAUSED, downloaded, total, 0L,
                        destFile.absolutePath, "", supportsResume, etag
                    )
                } else {
                    val msg = e.message?.take(120).orEmpty().ifBlank { context.getString(R.string.download_failed) }
                    repository.updateDownloadProgress(
                        id, DownloadEntity.STATUS_FAILED, downloaded, total, 0L,
                        destFile.absolutePath, msg, supportsResume, etag
                    )
                    postNotification(id.toInt(), destFile.name, -1, downloaded, total, false, msg)
                }
            } finally {
                runCatching { conn?.disconnect() }
                activeJobs.remove(id)
                pauseFlags.remove(id)
                cancelFlags.remove(id)
            }
        }
    }

    private fun postNotification(
        notifId: Int,
        fileName: String,
        progress: Int,
        downloaded: Long,
        total: Long,
        completed: Boolean,
        error: String?
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.downloads_title), NotificationManager.IMPORTANCE_LOW)
            )
        }
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_downloads", true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(fileName)
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setAutoCancel(completed || error != null)
            .setOngoing(!completed && error == null)

        when {
            completed -> builder.setContentText(context.getString(R.string.download_status_success))
                .setProgress(0, 0, false)
            error != null -> builder.setContentText(error).setProgress(0, 0, false)
            progress in 0..100 -> builder.setContentText("${formatBytes(downloaded)} / ${formatBytes(total)}")
                .setProgress(100, progress, false)
            else -> builder.setContentText(formatBytes(downloaded)).setProgress(0, 0, true)
        }
        runCatching { nm.notify(NOTIF_BASE_ID + notifId, builder.build()) }
    }

    private fun cancelNotification(notifId: Int) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_BASE_ID + notifId)
        }
    }

    companion object {
        private const val CHANNEL_ID = "noir_downloads"
        private const val NOTIF_BASE_ID = 7000

        fun resolveMime(fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
            if (ext == "apk") return "application/vnd.android.package-archive"
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }

        fun formatBytes(bytes: Long): String {
            if (bytes < 0L) return "—"
            val kb = 1024.0
            val mb = kb * 1024.0
            val gb = mb * 1024.0
            return when {
                bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
                bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
                bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
                else -> "$bytes B"
            }
        }

        fun uriForFile(context: Context, file: File): Uri =
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        fun openOrInstallApk(context: Context, file: File, onNeedPermission: () -> Unit): Boolean {
            if (!file.exists()) return false
            val isApk = file.name.endsWith(".apk", ignoreCase = true)
            if (isApk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(permIntent) }
                onNeedPermission()
                return false
            }
            val uri = uriForFile(context, file)
            val mime = if (isApk) "application/vnd.android.package-archive" else resolveMime(file.name)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    }
}
