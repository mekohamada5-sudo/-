package com.example.data.network

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadRepository
import com.example.data.model.ActiveTransferTelemetry
import com.example.data.model.DownloadSettings
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaKind
import com.example.data.model.SocialPlatform
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class MediaDownloadEngine(
    private val context: Context,
    private val repository: DownloadRepository,
    private val settingsFlow: kotlinx.coroutines.flow.Flow<DownloadSettings>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val _telemetry = MutableStateFlow<Map<Long, ActiveTransferTelemetry>>(emptyMap())
    val telemetry: StateFlow<Map<Long, ActiveTransferTelemetry>> = _telemetry.asStateFlow()

    companion object {
        private const val CHANNEL_ID = "media_pro_downloads"
    }

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun isOnWifi(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun scheduleQueue() {
        scope.launch {
            val settings = settingsFlow.first()
            val allQueue = repository.queueDownloads.first()
            val activeCount = activeJobs.size
            val slotsAvailable = (settings.maxConcurrentDownloads - activeCount).coerceAtLeast(0)
            if (slotsAvailable == 0) return@launch
            val pending = allQueue
                .filter { it.status == DownloadStatus.QUEUED.id && !activeJobs.containsKey(it.id) }
                .sortedBy { it.createdAt }
                .take(slotsAvailable)
            pending.forEach { entity ->
                startDownloadJob(entity.id)
            }
        }
    }

    fun startDownloadJob(downloadId: Long) {
        if (activeJobs.containsKey(downloadId)) return
        val job = scope.launch {
            try {
                executeDownload(downloadId)
            } catch (_: CancellationException) {
                // Status already updated by pause/cancel
            } finally {
                activeJobs.remove(downloadId)
                _telemetry.update { it - downloadId }
                scheduleQueue()
            }
        }
        activeJobs[downloadId] = job
    }

    fun pauseDownload(downloadId: Long) {
        scope.launch {
            repository.updateStatus(downloadId, DownloadStatus.PAUSED.id)
            activeJobs.remove(downloadId)?.cancel()
            _telemetry.update { it - downloadId }
            scheduleQueue()
        }
    }

    fun resumeDownload(downloadId: Long) {
        scope.launch {
            repository.updateStatus(downloadId, DownloadStatus.QUEUED.id, null)
            scheduleQueue()
        }
    }

    fun pauseAll() {
        scope.launch {
            repository.pauseAllActive()
            val jobs = activeJobs.values.toList()
            activeJobs.clear()
            jobs.forEach { it.cancel() }
            _telemetry.value = emptyMap()
        }
    }

    fun resumeAll() {
        scope.launch {
            val queue = repository.queueDownloads.first()
            queue.filter { it.status == DownloadStatus.PAUSED.id }.forEach {
                repository.updateStatus(it.id, DownloadStatus.QUEUED.id, null)
            }
            scheduleQueue()
        }
    }

    fun cancelAndDelete(downloadId: Long) {
        scope.launch {
            activeJobs.remove(downloadId)?.cancel()
            _telemetry.update { it - downloadId }
            repository.deleteById(downloadId)
            scheduleQueue()
        }
    }

    private suspend fun executeDownload(downloadId: Long) {
        val entity = repository.getById(downloadId) ?: return
        val settings = settingsFlow.first()

        if (settings.wifiOnly && !isOnWifi()) {
            repository.updateStatus(
                downloadId,
                DownloadStatus.PAUSED.id,
                context.getString(R.string.wifi_only_warning),
            )
            return
        }

        repository.updateStatus(downloadId, DownloadStatus.DOWNLOADING.id, null)

        val maxAttempts = if (settings.autoRetry) settings.retryCount.coerceIn(1, 5) else 1
        var lastError: String? = null

        for (attempt in 1..maxAttempts) {
            try {
                performStreamingDownload(entity, settings)
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "خطأ أثناء التحميل"
                if (attempt < maxAttempts) {
                    delay(1200L * attempt)
                }
            }
        }

        repository.updateStatus(downloadId, DownloadStatus.FAILED.id, lastError)
        showResultNotification(entity.title, success = false, message = lastError, enabled = settings.notificationsEnabled)
    }

    private suspend fun performStreamingDownload(entity: DownloadEntity, settings: DownloadSettings) {
        val timeout = settings.timeoutSeconds.toLong().coerceIn(10L, 120L)
        val client = OkHttpClient.Builder()
            .connectTimeout(timeout, TimeUnit.SECONDS)
            .readTimeout(timeout, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val request = Request.Builder()
            .url(entity.downloadUrl)
            .header("User-Agent", settings.userAgentPreset.header)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("استجابة الخادم غير صالحة (HTTP ${response.code})")
            }
            val body = response.body ?: throw IOException("لم يُعد الخادم أي بيانات")
            val totalBytes = body.contentLength()
            val contentType = response.header("Content-Type")?.substringBefore(';')?.trim()
                ?.takeIf { it.isNotBlank() } ?: entity.mimeType

            val platform = SocialPlatform.entries.find { it.id == entity.platformId } ?: SocialPlatform.OTHER
            val kind = MediaKind.entries.find { it.id == entity.mediaKind } ?: MediaKind.VIDEO
            val targetPair = createMediaStoreDestination(
                fileName = entity.fileName,
                mimeType = contentType,
                kind = kind,
                platform = platform,
                folderName = settings.folderName,
                organizeByPlatform = settings.organizeByPlatform,
            ) ?: throw IOException("تعذر إنشاء ملف في وحدة التخزين")

            val (uri, relativePath) = targetPair
            var downloaded = 0L
            var lastTickTime = System.currentTimeMillis()
            var lastTickBytes = 0L
            val speedLimit = settings.speedLimit.bytesPerSec
            val windowStart = System.currentTimeMillis()

            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (speedLimit > 0L) {
                                val expectedElapsedMs = (downloaded * 1000L) / speedLimit
                                val actualElapsedMs = (now - windowStart).coerceAtLeast(1L)
                                if (expectedElapsedMs > actualElapsedMs) {
                                    delay((expectedElapsedMs - actualElapsedMs).coerceAtMost(500L))
                                }
                            }

                            if (now - lastTickTime >= 280L) {
                                val deltaBytes = downloaded - lastTickBytes
                                val deltaMs = (now - lastTickTime).coerceAtLeast(1L)
                                val speed = (deltaBytes * 1000L) / deltaMs
                                val eta = if (totalBytes > downloaded && speed > 0L) {
                                    (totalBytes - downloaded) / speed
                                } else {
                                    -1L
                                }
                                _telemetry.update { map ->
                                    map + (entity.id to ActiveTransferTelemetry(
                                        bytesDownloaded = downloaded,
                                        totalBytes = totalBytes,
                                        speedBytesPerSec = speed,
                                        etaSeconds = eta,
                                    ))
                                }
                                repository.updateProgress(entity.id, downloaded, totalBytes)
                                lastTickTime = now
                                lastTickBytes = downloaded
                            }
                        }
                        out.flush()
                    }
                } ?: throw IOException("تعذر فتح مسار الحفظ")

                finalizeMediaStoreEntry(uri)
                val finalSize = if (downloaded > 0L) downloaded else totalBytes
                repository.markCompleted(entity.id, uri.toString(), relativePath, finalSize)
                showResultNotification(entity.title, success = true, message = entity.qualityLabel, enabled = settings.notificationsEnabled)
            } catch (e: Exception) {
                runCatching { context.contentResolver.delete(uri, null, null) }
                throw e
            }
        }
    }

    private fun createMediaStoreDestination(
        fileName: String,
        mimeType: String,
        kind: MediaKind,
        platform: SocialPlatform,
        folderName: String,
        organizeByPlatform: Boolean,
    ): Pair<Uri, String>? {
        val safeRoot = folderName.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "MediaPro" }
        val baseDir = when (kind) {
            MediaKind.VIDEO -> Environment.DIRECTORY_MOVIES
            MediaKind.IMAGE -> Environment.DIRECTORY_PICTURES
            MediaKind.AUDIO -> Environment.DIRECTORY_MUSIC
        }
        val relPath = if (organizeByPlatform) {
            "$baseDir/$safeRoot/${platform.displayNameEn}/"
        } else {
            "$baseDir/$safeRoot/"
        }

        val collection = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> when (kind) {
                MediaKind.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                MediaKind.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                MediaKind.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            else -> when (kind) {
                MediaKind.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                MediaKind.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                MediaKind.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val uri = context.contentResolver.insert(collection, values) ?: return null
        return uri to relPath + fileName
    }

    private fun finalizeMediaStoreEntry(uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            context.contentResolver.update(uri, values, null, null)
        }
    }

    private fun showResultNotification(title: String, success: Boolean, message: String?, enabled: Boolean) {
        if (!enabled) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val notifTitle = if (success) {
            context.getString(R.string.notif_completed_title)
        } else {
            context.getString(R.string.notif_failed_title)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(notifTitle)
            .setContentText("$title${if (!message.isNullOrBlank()) " • $message" else ""}")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching {
            manager.notify((System.currentTimeMillis() and 0xFFFFFFF).toInt(), notification)
        }
    }
}
