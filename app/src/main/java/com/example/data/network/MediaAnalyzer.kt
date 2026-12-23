package com.example.data.network

import android.net.Uri
import android.text.Html
import com.example.data.model.AnalyzedMedia
import com.example.data.model.ConnectionTestResult
import com.example.data.model.DownloadModeOption
import com.example.data.model.DownloadSettings
import com.example.data.model.MediaFormatOption
import com.example.data.model.MediaKind
import com.example.data.model.SocialPlatform
import com.example.data.model.VideoQualityOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

class MediaAnalyzer {

    private fun buildClient(settings: DownloadSettings): OkHttpClient {
        val timeout = settings.timeoutSeconds.toLong().coerceIn(10L, 120L)
        return OkHttpClient.Builder()
            .connectTimeout(timeout, TimeUnit.SECONDS)
            .readTimeout(timeout, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun testCobaltEndpoint(endpoint: String, apiKey: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val normalized = endpoint.trim().trimEnd('/')
            if (!PlatformDetector.isValidHttpUrl(normalized)) {
                return@withContext ConnectionTestResult(
                    success = false,
                    message = "يرجى إدخال رابط خادم صحيح يبدأ بـ https:// أو http://",
                )
            }
            val start = System.currentTimeMillis()
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()
            try {
                val reqBuilder = Request.Builder()
                    .url(normalized)
                    .header("Accept", "application/json")
                    .get()
                if (apiKey.isNotBlank()) {
                    reqBuilder.header("Authorization", "Api-Key ${apiKey.trim()}")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val latency = System.currentTimeMillis() - start
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val serverInfo = try {
                            val json = JSONObject(body)
                            val cobalt = json.optJSONObject("cobalt")
                            val ver = cobalt?.optString("version").orEmpty()
                            if (ver.isNotBlank()) " (Cobalt v$ver)" else ""
                        } catch (_: Exception) {
                            ""
                        }
                        ConnectionTestResult(
                            success = true,
                            message = "تم الاتصال بالخادم بنجاح$serverInfo • ${latency}ms",
                            latencyMs = latency,
                        )
                    } else if (resp.code == 405 || resp.code == 400) {
                        ConnectionTestResult(
                            success = true,
                            message = "الخادم يستجيب (HTTP ${resp.code}) • ${latency}ms",
                            latencyMs = latency,
                        )
                    } else {
                        ConnectionTestResult(
                            success = false,
                            message = "استجاب الخادم برمز HTTP ${resp.code}",
                            latencyMs = latency,
                        )
                    }
                }
            } catch (e: Exception) {
                ConnectionTestResult(
                    success = false,
                    message = "تعذر الاتصال بالخادم: ${e.localizedMessage ?: "خطأ في الشبكة"}",
                )
            }
        }

    suspend fun analyze(rawInput: String, settings: DownloadSettings): Result<AnalyzedMedia> =
        withContext(Dispatchers.IO) {
            runCatching {
                val extractedUrl = PlatformDetector.extractFirstUrl(rawInput)
                    ?: throw IllegalArgumentException("يرجى إدخال رابط صحيح يبدأ بـ http أو https")
                val cleanUrl = PlatformDetector.cleanUrl(extractedUrl, settings.stripTrackingParams)
                val platform = PlatformDetector.detectPlatform(cleanUrl)
                val client = buildClient(settings)
                val userAgent = settings.userAgentPreset.header

                // 1) Check direct media URL via HEAD request first
                val guessedDirectKind = PlatformDetector.guessDirectMediaKind(cleanUrl)
                if (platform == SocialPlatform.DIRECT || guessedDirectKind != null) {
                    val directResult = inspectDirectUrl(client, cleanUrl, userAgent, platform)
                    if (directResult != null) return@runCatching directResult
                }

                // 2) If user configured a custom Cobalt-compatible API endpoint, query it for real video/audio streams
                val customEndpoint = settings.customApiEndpoint.trim().trimEnd('/')
                val customOptions = mutableListOf<MediaFormatOption>()
                var customTitle: String? = null
                var customThumb: String? = null
                var customServerError: String? = null
                if (customEndpoint.isNotBlank() && PlatformDetector.isValidHttpUrl(customEndpoint)) {
                    val cobaltOutcome = queryCobaltServer(
                        client = client,
                        endpoint = customEndpoint,
                        apiKey = settings.customApiKey,
                        targetUrl = cleanUrl,
                        settings = settings,
                    )
                    if (cobaltOutcome != null) {
                        customOptions.addAll(cobaltOutcome.options)
                        customTitle = cobaltOutcome.title
                        customThumb = cobaltOutcome.thumbnailUrl
                        customServerError = cobaltOutcome.errorMessage
                    }
                }

                // 3) Platform-specific public metadata & media extraction
                when (platform) {
                    SocialPlatform.YOUTUBE -> analyzeYouTube(
                        client = client,
                        rawUrl = extractedUrl,
                        cleanUrl = cleanUrl,
                        userAgent = userAgent,
                        customOptions = customOptions,
                        customTitle = customTitle,
                        customThumb = customThumb,
                        customServerError = customServerError,
                        hasCustomServer = customEndpoint.isNotBlank(),
                    )
                    SocialPlatform.TWITTER -> analyzeTwitter(
                        client = client,
                        rawUrl = extractedUrl,
                        cleanUrl = cleanUrl,
                        userAgent = userAgent,
                        useFxTwitter = settings.useFxTwitterHelper,
                        customOptions = customOptions,
                        customTitle = customTitle,
                        customThumb = customThumb,
                        customServerError = customServerError,
                        hasCustomServer = customEndpoint.isNotBlank(),
                    )
                    else -> analyzeGenericPage(
                        client = client,
                        rawUrl = extractedUrl,
                        cleanUrl = cleanUrl,
                        platform = platform,
                        userAgent = userAgent,
                        customOptions = customOptions,
                        customTitle = customTitle,
                        customThumb = customThumb,
                        customServerError = customServerError,
                        hasCustomServer = customEndpoint.isNotBlank(),
                    )
                }
            }
        }

    private fun inspectDirectUrl(
        client: OkHttpClient,
        url: String,
        userAgent: String,
        platform: SocialPlatform,
    ): AnalyzedMedia? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .head()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 405) return null
                val contentType = resp.header("Content-Type")
                val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                val kind = PlatformDetector.guessDirectMediaKind(url, contentType) ?: return null
                val ext = PlatformDetector.extractExtension(
                    url,
                    contentType,
                    when (kind) {
                        MediaKind.VIDEO -> "mp4"
                        MediaKind.IMAGE -> "jpg"
                        MediaKind.AUDIO -> "mp3"
                    },
                )
                val fileName = Uri.parse(url).lastPathSegment
                    ?.substringBefore('?')
                    ?.substringBeforeLast('.')
                    ?.takeIf { it.isNotBlank() }
                    ?: "ملف_${kind.labelAr}"
                val mime = contentType?.substringBefore(';')?.trim()?.takeIf { it.isNotBlank() }
                    ?: when (kind) {
                        MediaKind.VIDEO -> "video/$ext"
                        MediaKind.IMAGE -> "image/$ext"
                        MediaKind.AUDIO -> "audio/$ext"
                    }
                val option = MediaFormatOption(
                    id = "direct_${ext}",
                    label = "${kind.labelAr} مباشر (${ext.uppercase(Locale.US)})",
                    qualityBadge = "ORIGINAL",
                    extension = ext,
                    kind = kind,
                    downloadUrl = url,
                    mimeType = mime,
                    estimatedBytes = contentLength,
                    resolutionText = contentType?.substringBefore(';').orEmpty(),
                    sourceLabel = "رابط مباشر",
                )
                AnalyzedMedia(
                    originalUrl = url,
                    cleanUrl = url,
                    platform = platform,
                    title = fileName,
                    author = Uri.parse(url).host.orEmpty(),
                    thumbnailUrl = if (kind == MediaKind.IMAGE) url else null,
                    options = listOf(option),
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private data class CobaltResult(
        val options: List<MediaFormatOption>,
        val title: String? = null,
        val thumbnailUrl: String? = null,
        val errorMessage: String? = null,
    )

    private fun queryCobaltServer(
        client: OkHttpClient,
        endpoint: String,
        apiKey: String,
        targetUrl: String,
        settings: DownloadSettings,
    ): CobaltResult? {
        val options = mutableListOf<MediaFormatOption>()
        var lastError: String? = null
        var discoveredTitle: String? = null
        var discoveredThumb: String? = null

        val qualitiesToRequest = listOf(
            settings.defaultVideoQuality,
            VideoQualityOption.Q720,
            VideoQualityOption.Q480,
        ).distinct()

        // Request primary configured mode
        val primaryResp = callCobaltOnce(
            client = client,
            endpoint = endpoint,
            apiKey = apiKey,
            targetUrl = targetUrl,
            videoQuality = qualitiesToRequest.first().value,
            downloadMode = settings.defaultDownloadMode.value,
            settings = settings,
        )
        if (primaryResp.error != null) {
            lastError = primaryResp.error
        } else {
            options.addAll(primaryResp.options)
            discoveredTitle = primaryResp.title ?: discoveredTitle
            discoveredThumb = primaryResp.thumbnailUrl ?: discoveredThumb
        }

        // If user is in AUTO mode and primary returned a tunnel/redirect video, also offer audio-only stream
        if (settings.defaultDownloadMode == DownloadModeOption.AUTO && options.isNotEmpty()) {
            val audioResp = callCobaltOnce(
                client = client,
                endpoint = endpoint,
                apiKey = apiKey,
                targetUrl = targetUrl,
                videoQuality = settings.defaultVideoQuality.value,
                downloadMode = "audio",
                settings = settings,
            )
            audioResp.options.forEach { audioOpt ->
                if (options.none { it.downloadUrl == audioOpt.downloadUrl }) {
                    options.add(audioOpt)
                }
            }
        }

        return CobaltResult(
            options = options,
            title = discoveredTitle,
            thumbnailUrl = discoveredThumb,
            errorMessage = if (options.isEmpty()) lastError else null,
        )
    }

    private data class CobaltSingleResp(
        val options: List<MediaFormatOption> = emptyList(),
        val title: String? = null,
        val thumbnailUrl: String? = null,
        val error: String? = null,
    )

    private fun callCobaltOnce(
        client: OkHttpClient,
        endpoint: String,
        apiKey: String,
        targetUrl: String,
        videoQuality: String,
        downloadMode: String,
        settings: DownloadSettings,
    ): CobaltSingleResp {
        return try {
            val json = JSONObject().apply {
                put("url", targetUrl)
                put("videoQuality", videoQuality)
                put("videoCodec", settings.defaultVideoCodec.value)
                put("audioFormat", settings.defaultAudioFormat.value)
                put("audioBitrate", settings.defaultAudioBitrate.value)
                put("downloadMode", downloadMode)
                put("disableMetadata", !settings.embedMetadata)
                put("tiktokFullAudio", false)
                if (settings.disableWatermark) {
                    put("alwaysProxy", false)
                }
            }
            val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val reqBuilder = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .post(body)
            if (apiKey.isNotBlank()) {
                reqBuilder.header("Authorization", "Api-Key ${apiKey.trim()}")
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errText = try {
                        JSONObject(text).optJSONObject("error")?.optString("code")
                            ?: "HTTP ${resp.code}"
                    } catch (_: Exception) {
                        "HTTP ${resp.code}"
                    }
                    return CobaltSingleResp(error = "استجابة خادم الاستخراج: $errText")
                }
                val obj = JSONObject(text)
                val status = obj.optString("status")
                val filename = obj.optString("filename").takeIf { it.isNotBlank() }
                when (status) {
                    "tunnel", "redirect", "stream" -> {
                        val streamUrl = obj.optString("url")
                        if (streamUrl.isBlank()) return CobaltSingleResp(error = "لم يُعد الخادم رابطاً صالحاً")
                        val isAudio = downloadMode == "audio"
                        val ext = if (isAudio) settings.defaultAudioFormat.value else "mp4"
                        val mime = if (isAudio) "audio/$ext" else "video/mp4"
                        val label = when {
                            isAudio -> "صوت ${settings.defaultAudioFormat.value.uppercase(Locale.US)} • ${settings.defaultAudioBitrate.value}kbps"
                            downloadMode == "mute" -> "فيديو بدون صوت (${videoQuality}p)"
                            else -> "فيديو ${videoQuality}p • ${settings.defaultVideoCodec.value.uppercase(Locale.US)}"
                        }
                        CobaltSingleResp(
                            options = listOf(
                                MediaFormatOption(
                                    id = "cobalt_${downloadMode}_${videoQuality}",
                                    label = label,
                                    qualityBadge = if (isAudio) settings.defaultAudioFormat.value.uppercase(Locale.US) else "${videoQuality}p",
                                    extension = ext,
                                    kind = if (isAudio) MediaKind.AUDIO else MediaKind.VIDEO,
                                    downloadUrl = streamUrl,
                                    mimeType = mime,
                                    resolutionText = if (isAudio) "${settings.defaultAudioBitrate.value} kbps" else "${videoQuality}p",
                                    sourceLabel = "خادم Cobalt",
                                    isFromCustomServer = true,
                                )
                            ),
                            title = filename?.substringBeforeLast('.'),
                        )
                    }
                    "picker" -> {
                        val picker = obj.optJSONArray("picker") ?: JSONArray()
                        val list = mutableListOf<MediaFormatOption>()
                        for (i in 0 until picker.length()) {
                            val item = picker.optJSONObject(i) ?: continue
                            val itemUrl = item.optString("url")
                            if (itemUrl.isBlank()) continue
                            val type = item.optString("type").lowercase(Locale.US)
                            val isPhoto = type == "photo" || type == "image"
                            val isGif = type == "gif"
                            val ext = when {
                                isGif -> "gif"
                                isPhoto -> "jpg"
                                else -> "mp4"
                            }
                            list.add(
                                MediaFormatOption(
                                    id = "cobalt_picker_$i",
                                    label = when {
                                        isPhoto -> "صورة #${i + 1} (جودة عالية)"
                                        isGif -> "صورة متحركة GIF #${i + 1}"
                                        else -> "فيديو #${i + 1} (${videoQuality}p)"
                                    },
                                    qualityBadge = if (isPhoto) "HD IMG" else if (isGif) "GIF" else "${videoQuality}p",
                                    extension = ext,
                                    kind = if (isPhoto || isGif) MediaKind.IMAGE else MediaKind.VIDEO,
                                    downloadUrl = itemUrl,
                                    mimeType = if (isPhoto) "image/jpeg" else if (isGif) "image/gif" else "video/mp4",
                                    sourceLabel = "خادم Cobalt",
                                    isFromCustomServer = true,
                                )
                            )
                        }
                        val firstThumb = picker.optJSONObject(0)?.optString("thumb")?.takeIf { it.isNotBlank() }
                        CobaltSingleResp(options = list, thumbnailUrl = firstThumb, title = filename?.substringBeforeLast('.'))
                    }
                    "error" -> {
                        val errCode = obj.optJSONObject("error")?.optString("code") ?: "unknown_error"
                        CobaltSingleResp(error = "خطأ من خادم الاستخراج: $errCode")
                    }
                    else -> CobaltSingleResp(error = "حالة غير متوقعة من الخادم: $status")
                }
            }
        } catch (e: Exception) {
            CobaltSingleResp(error = "تعذر الاتصال بخادم الاستخراج: ${e.localizedMessage ?: "خطأ"}")
        }
    }

    private fun analyzeYouTube(
        client: OkHttpClient,
        rawUrl: String,
        cleanUrl: String,
        userAgent: String,
        customOptions: List<MediaFormatOption>,
        customTitle: String?,
        customThumb: String?,
        customServerError: String?,
        hasCustomServer: Boolean,
    ): AnalyzedMedia {
        val videoId = PlatformDetector.extractYouTubeVideoId(cleanUrl)
            ?: PlatformDetector.extractYouTubeVideoId(rawUrl)
        var title = customTitle ?: "فيديو يوتيوب"
        var author = "YouTube"
        var thumbUrl = customThumb

        // Fetch real public YouTube oEmbed metadata
        try {
            val encoded = URLEncoder.encode(cleanUrl, "UTF-8")
            val oembedReq = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .header("User-Agent", userAgent)
                .build()
            client.newCall(oembedReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    title = json.optString("title").takeIf { it.isNotBlank() } ?: title
                    author = json.optString("author_name").takeIf { it.isNotBlank() } ?: author
                    thumbUrl = json.optString("thumbnail_url").takeIf { it.isNotBlank() } ?: thumbUrl
                }
            }
        } catch (_: Exception) {
            // Keep fallback title
        }

        val options = mutableListOf<MediaFormatOption>()
        options.addAll(customOptions)

        // Add real downloadable YouTube thumbnail resolutions
        if (videoId != null) {
            val thumbCandidates = listOf(
                Triple("maxresdefault", "1280×720 HD", "HD"),
                Triple("sddefault", "640×480 SD", "SD"),
                Triple("hqdefault", "480×360 HQ", "HQ"),
                Triple("mqdefault", "320×180 MQ", "MQ"),
            )
            thumbCandidates.forEach { (key, res, badge) ->
                val tUrl = "https://i.ytimg.com/vi/$videoId/$key.jpg"
                val size = probeContentLength(client, tUrl, userAgent)
                if (size > 1000L || key == "hqdefault" || key == "mqdefault") {
                    options.add(
                        MediaFormatOption(
                            id = "yt_thumb_$key",
                            label = "صورة الغلاف المصغرة ($res)",
                            qualityBadge = badge,
                            extension = "jpg",
                            kind = MediaKind.IMAGE,
                            downloadUrl = tUrl,
                            mimeType = "image/jpeg",
                            estimatedBytes = size,
                            resolutionText = res,
                            sourceLabel = "يوتيوب مباشر",
                        )
                    )
                }
            }
            if (thumbUrl.isNullOrBlank()) {
                thumbUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            }
        }

        val needsExtractor = customOptions.isEmpty()
        val note = when {
            customOptions.isNotEmpty() -> null
            hasCustomServer && !customServerError.isNullOrBlank() ->
                "$customServerError — يمكنك تحميل صور الغلاف المتاحة أدناه."
            else ->
                "تم جلب بيانات الفيديو وصور الغلاف بجميع الجودات. لتحميل ملف الفيديو/الصوت مباشرة بجودات 4K/1080p/720p/MP3، اربط خادم Cobalt من الإعدادات."
        }

        return AnalyzedMedia(
            originalUrl = rawUrl,
            cleanUrl = cleanUrl,
            platform = SocialPlatform.YOUTUBE,
            title = title,
            author = author,
            thumbnailUrl = thumbUrl,
            options = options,
            noteAr = note,
            requiresExtractorForVideo = needsExtractor,
        )
    }

    private fun analyzeTwitter(
        client: OkHttpClient,
        rawUrl: String,
        cleanUrl: String,
        userAgent: String,
        useFxTwitter: Boolean,
        customOptions: List<MediaFormatOption>,
        customTitle: String?,
        customThumb: String?,
        customServerError: String?,
        hasCustomServer: Boolean,
    ): AnalyzedMedia {
        val options = mutableListOf<MediaFormatOption>()
        options.addAll(customOptions)
        var title = customTitle ?: "منشور إكس / تويتر"
        var author = "X"
        var thumbUrl = customThumb
        var durationSec: Int? = null

        val statusInfo = PlatformDetector.extractTwitterStatusInfo(cleanUrl)
            ?: PlatformDetector.extractTwitterStatusInfo(rawUrl)

        if (useFxTwitter && statusInfo != null) {
            try {
                val (screenName, statusId) = statusInfo
                val apiReq = Request.Builder()
                    .url("https://api.fxtwitter.com/$screenName/status/$statusId")
                    .header("User-Agent", userAgent)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(apiReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val root = JSONObject(resp.body?.string().orEmpty())
                        val tweet = root.optJSONObject("tweet")
                        if (tweet != null) {
                            val tweetText = tweet.optString("text").take(80).trim()
                            if (tweetText.isNotBlank()) title = tweetText
                            val authorObj = tweet.optJSONObject("author")
                            if (authorObj != null) {
                                author = authorObj.optString("name").ifBlank { "@${authorObj.optString("screen_name")}" }
                            }
                            val media = tweet.optJSONObject("media")
                            val videos = media?.optJSONArray("videos")
                            if (videos != null) {
                                for (i in 0 until videos.length()) {
                                    val v = videos.optJSONObject(i) ?: continue
                                    val vUrl = v.optString("url")
                                    if (vUrl.isNotBlank()) {
                                        val w = v.optInt("width", 0)
                                        val h = v.optInt("height", 0)
                                        val res = if (w > 0 && h > 0) "${w}×${h}" else "MP4"
                                        val dur = v.optDouble("duration", 0.0).toInt()
                                        if (dur > 0) durationSec = dur
                                        thumbUrl = v.optString("thumbnail_url").takeIf { it.isNotBlank() } ?: thumbUrl
                                        val bytes = probeContentLength(client, vUrl, userAgent)
                                        options.add(
                                            MediaFormatOption(
                                                id = "fx_video_$i",
                                                label = "فيديو ${if (videos.length() > 1) "#${i + 1} " else ""}($res)",
                                                qualityBadge = if (h >= 1080) "1080p" else if (h >= 720) "720p" else if (h > 0) "${h}p" else "HD",
                                                extension = "mp4",
                                                kind = MediaKind.VIDEO,
                                                downloadUrl = vUrl,
                                                mimeType = "video/mp4",
                                                estimatedBytes = bytes,
                                                resolutionText = res,
                                                sourceLabel = "FxTwitter",
                                            )
                                        )
                                    }
                                    // Add variant qualities if present
                                    val variants = v.optJSONArray("variants")
                                    if (variants != null) {
                                        for (j in 0 until variants.length()) {
                                            val vr = variants.optJSONObject(j) ?: continue
                                            val ct = vr.optString("content_type")
                                            val vrUrl = vr.optString("url")
                                            val bitrate = vr.optInt("bitrate", 0)
                                            if (ct.contains("mp4") && vrUrl.isNotBlank() && options.none { it.downloadUrl == vrUrl }) {
                                                val kbps = bitrate / 1000
                                                val badge = when {
                                                    kbps >= 1800 -> "HD"
                                                    kbps >= 800 -> "SD"
                                                    else -> "360p"
                                                }
                                                options.add(
                                                    MediaFormatOption(
                                                        id = "fx_var_${i}_$j",
                                                        label = "فيديو MP4 (${if (kbps > 0) "$kbps kbps" else "بديل"})",
                                                        qualityBadge = badge,
                                                        extension = "mp4",
                                                        kind = MediaKind.VIDEO,
                                                        downloadUrl = vrUrl,
                                                        mimeType = "video/mp4",
                                                        estimatedBytes = probeContentLength(client, vrUrl, userAgent),
                                                        sourceLabel = "FxTwitter",
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val photos = media?.optJSONArray("photos")
                            if (photos != null) {
                                for (i in 0 until photos.length()) {
                                    val p = photos.optJSONObject(i) ?: continue
                                    val pUrl = p.optString("url")
                                    if (pUrl.isNotBlank()) {
                                        val w = p.optInt("width", 0)
                                        val h = p.optInt("height", 0)
                                        val res = if (w > 0 && h > 0) "${w}×${h}" else "أصلية"
                                        if (thumbUrl.isNullOrBlank()) thumbUrl = pUrl
                                        options.add(
                                            MediaFormatOption(
                                                id = "fx_photo_$i",
                                                label = "صورة ${if (photos.length() > 1) "#${i + 1} " else ""}($res)",
                                                qualityBadge = "HD",
                                                extension = PlatformDetector.extractExtension(pUrl, null, "jpg"),
                                                kind = MediaKind.IMAGE,
                                                downloadUrl = pUrl,
                                                mimeType = "image/jpeg",
                                                estimatedBytes = probeContentLength(client, pUrl, userAgent),
                                                resolutionText = res,
                                                sourceLabel = "FxTwitter",
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Fall back to OpenGraph parsing below
            }
        }

        if (options.isEmpty()) {
            val og = scrapeOpenGraph(client, cleanUrl, userAgent, SocialPlatform.TWITTER)
            title = if (title == "منشور إكس / تويتر" && !og.title.isNullOrBlank()) og.title else title
            thumbUrl = thumbUrl ?: og.thumbnailUrl
            options.addAll(og.options)
        }

        val needsExtractor = options.none { it.kind == MediaKind.VIDEO } && !hasCustomServer
        val note = when {
            options.isNotEmpty() -> null
            hasCustomServer && !customServerError.isNullOrBlank() -> customServerError
            else -> "لم نتمكن من استخراج وسائط عامة من هذا المنشور. قد يكون الحساب خاصاً أو يتطلب ربط خادم Cobalt من الإعدادات."
        }

        return AnalyzedMedia(
            originalUrl = rawUrl,
            cleanUrl = cleanUrl,
            platform = SocialPlatform.TWITTER,
            title = title,
            author = author,
            thumbnailUrl = thumbUrl,
            durationSeconds = durationSec,
            options = options,
            noteAr = note,
            requiresExtractorForVideo = options.isEmpty() && needsExtractor,
        )
    }

    private fun analyzeGenericPage(
        client: OkHttpClient,
        rawUrl: String,
        cleanUrl: String,
        platform: SocialPlatform,
        userAgent: String,
        customOptions: List<MediaFormatOption>,
        customTitle: String?,
        customThumb: String?,
        customServerError: String?,
        hasCustomServer: Boolean,
    ): AnalyzedMedia {
        val og = scrapeOpenGraph(client, cleanUrl, userAgent, platform)
        val merged = mutableListOf<MediaFormatOption>()
        merged.addAll(customOptions)
        og.options.forEach { opt ->
            if (merged.none { it.downloadUrl == opt.downloadUrl }) {
                merged.add(opt)
            }
        }
        val title = customTitle ?: og.title ?: "وسائط ${platform.displayNameAr}"
        val thumb = customThumb ?: og.thumbnailUrl
        val hasVideo = merged.any { it.kind == MediaKind.VIDEO }
        val note = when {
            hasVideo -> null
            merged.isNotEmpty() && platform in setOf(SocialPlatform.INSTAGRAM, SocialPlatform.FACEBOOK, SocialPlatform.TIKTOK) ->
                "تم العثور على صور/غلاف قابل للتحميل. لتحميل الفيديوهات والريلز بجميع الجودات، اربط خادم Cobalt من الإعدادات."
            merged.isNotEmpty() -> null
            hasCustomServer && !customServerError.isNullOrBlank() -> customServerError
            else ->
                "لم يتم العثور على رابط وسائط مباشر داخل هذه الصفحة العامة. بعض المنصات تحمي روابط الفيديو؛ يمكنك ربط خادم Cobalt من الإعدادات لاستخراج جميع الجودات."
        }

        return AnalyzedMedia(
            originalUrl = rawUrl,
            cleanUrl = cleanUrl,
            platform = platform,
            title = title,
            author = og.author.ifBlank { platform.displayNameEn },
            thumbnailUrl = thumb,
            options = merged,
            noteAr = note,
            requiresExtractorForVideo = !hasVideo && platform in setOf(
                SocialPlatform.INSTAGRAM,
                SocialPlatform.FACEBOOK,
                SocialPlatform.TIKTOK,
                SocialPlatform.REDDIT,
                SocialPlatform.VIMEO,
            ),
        )
    }

    private data class OgResult(
        val title: String? = null,
        val author: String = "",
        val thumbnailUrl: String? = null,
        val options: List<MediaFormatOption> = emptyList(),
    )

    private fun scrapeOpenGraph(
        client: OkHttpClient,
        url: String,
        userAgent: String,
        platform: SocialPlatform,
    ): OgResult {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "ar,en;q=0.9")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return OgResult()
                val contentType = resp.header("Content-Type").orEmpty()
                if (contentType.startsWith("image/") || contentType.startsWith("video/") || contentType.startsWith("audio/")) {
                    val kind = PlatformDetector.guessDirectMediaKind(url, contentType) ?: MediaKind.IMAGE
                    val ext = PlatformDetector.extractExtension(url, contentType, "jpg")
                    return OgResult(
                        title = Uri.parse(url).lastPathSegment?.substringBeforeLast('.') ?: "ملف مباشر",
                        thumbnailUrl = if (kind == MediaKind.IMAGE) url else null,
                        options = listOf(
                            MediaFormatOption(
                                id = "direct_resp",
                                label = "${kind.labelAr} (${ext.uppercase(Locale.US)})",
                                qualityBadge = "HD",
                                extension = ext,
                                kind = kind,
                                downloadUrl = url,
                                mimeType = contentType.substringBefore(';').trim(),
                                estimatedBytes = resp.header("Content-Length")?.toLongOrNull() ?: -1L,
                                sourceLabel = platform.displayNameAr,
                            )
                        ),
                    )
                }
                val html = resp.body?.string()?.take(250_000) ?: return OgResult()
                val ogTitle = extractMeta(html, "og:title")
                    ?: extractMeta(html, "twitter:title")
                    ?: Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE)
                        .find(html)?.groupValues?.get(1)
                val decodedTitle = ogTitle?.let { decodeHtml(it).trim() }?.takeIf { it.isNotBlank() }
                val siteName = extractMeta(html, "og:site_name")?.let { decodeHtml(it).trim() }.orEmpty()

                val foundOptions = mutableListOf<MediaFormatOption>()
                val videoUrls = linkedSetOf<String>()
                val imageUrls = linkedSetOf<String>()

                listOf("og:video:secure_url", "og:video:url", "og:video", "twitter:player:stream").forEach { prop ->
                    extractAllMeta(html, prop).forEach { raw ->
                        val resolved = decodeHtml(raw).trim()
                        if (PlatformDetector.isValidHttpUrl(resolved) &&
                            (resolved.contains(".mp4", true) || resolved.contains(".webm", true) || resolved.contains(".mov", true))
                        ) {
                            videoUrls.add(resolved)
                        }
                    }
                }
                // Direct mp4 matches inside HTML (common on Pinterest/public pages)
                Regex("""https?://[^\s"'<>\\]+\.mp4(?:\?[^\s"'<>\\]*)?""", RegexOption.IGNORE_CASE)
                    .findAll(html)
                    .take(3)
                    .forEach { m ->
                        val candidate = m.value.replace("\\u0026", "&").replace("\\/", "/")
                        if (PlatformDetector.isValidHttpUrl(candidate)) {
                            videoUrls.add(candidate)
                        }
                    }

                listOf("og:image:secure_url", "og:image", "twitter:image:src", "twitter:image").forEach { prop ->
                    extractAllMeta(html, prop).forEach { raw ->
                        val resolved = decodeHtml(raw).trim()
                        if (PlatformDetector.isValidHttpUrl(resolved)) {
                            imageUrls.add(resolved)
                        }
                    }
                }

                // Pinterest originals upgrade attempt
                if (platform == SocialPlatform.PINTEREST) {
                    val pinMatches = Regex("""https://i\.pinimg\.com/(?:originals|736x|564x|474x)/[^\s"'<>\\]+\.(?:jpg|jpeg|png|webp)""")
                        .findAll(html)
                        .map { it.value }
                        .distinct()
                        .toList()
                    pinMatches.firstOrNull { it.contains("/originals/") }?.let { imageUrls.add(it) }
                    pinMatches.firstOrNull { it.contains("/736x/") }?.let { imageUrls.add(it) }
                }

                videoUrls.take(4).forEachIndexed { idx, vUrl ->
                    foundOptions.add(
                        MediaFormatOption(
                            id = "og_vid_$idx",
                            label = "فيديو ${if (videoUrls.size > 1) "#${idx + 1} " else ""}(MP4)",
                            qualityBadge = "HD",
                            extension = "mp4",
                            kind = MediaKind.VIDEO,
                            downloadUrl = vUrl,
                            mimeType = "video/mp4",
                            estimatedBytes = probeContentLength(client, vUrl, userAgent),
                            sourceLabel = platform.displayNameAr,
                        )
                    )
                }

                imageUrls.take(5).forEachIndexed { idx, iUrl ->
                    val ext = PlatformDetector.extractExtension(iUrl, null, "jpg")
                    val badge = when {
                        iUrl.contains("/originals/") -> "ORIGINAL"
                        iUrl.contains("/736x/") -> "HD"
                        else -> "IMG"
                    }
                    foundOptions.add(
                        MediaFormatOption(
                            id = "og_img_$idx",
                            label = if (badge == "ORIGINAL") "صورة أصلية عالية الدقة" else "صورة ${if (imageUrls.size > 1) "#${idx + 1}" else "(HD)"}",
                            qualityBadge = badge,
                            extension = ext,
                            kind = MediaKind.IMAGE,
                            downloadUrl = iUrl,
                            mimeType = "image/$ext",
                            estimatedBytes = probeContentLength(client, iUrl, userAgent),
                            sourceLabel = platform.displayNameAr,
                        )
                    )
                }

                OgResult(
                    title = decodedTitle,
                    author = siteName,
                    thumbnailUrl = imageUrls.firstOrNull(),
                    options = foundOptions,
                )
            }
        } catch (_: Exception) {
            OgResult()
        }
    }

    private fun extractMeta(html: String, key: String): String? {
        return extractAllMeta(html, key).firstOrNull()
    }

    private fun extractAllMeta(html: String, key: String): List<String> {
        val escaped = Regex.escape(key)
        val p1 = Regex(
            """<meta[^>]+(?:property|name)=["']$escaped["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        )
        val p2 = Regex(
            """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$escaped["']""",
            RegexOption.IGNORE_CASE,
        )
        return (p1.findAll(html).map { it.groupValues[1] } + p2.findAll(html).map { it.groupValues[1] })
            .distinct()
            .toList()
    }

    private fun decodeHtml(input: String): String {
        return Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY).toString()
    }

    private fun probeContentLength(client: OkHttpClient, url: String, userAgent: String): Long {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .head()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.header("Content-Length")?.toLongOrNull() ?: -1L else -1L
            }
        } catch (_: Exception) {
            -1L
        }
    }
}
