package com.example.data.model

import com.example.ui.theme.ThemeMode

enum class SocialPlatform(
    val id: String,
    val displayNameAr: String,
    val displayNameEn: String,
    val supportedHint: String,
) {
    YOUTUBE("youtube", "يوتيوب", "YouTube", "فيديو، شورتس، صور مصغرة، صوت"),
    INSTAGRAM("instagram", "إنستغرام", "Instagram", "ريلز، منشورات، ستوري، صور"),
    FACEBOOK("facebook", "فيسبوك", "Facebook", "فيديوهات عامة، ريلز، صور"),
    TWITTER("twitter", "إكس / تويتر", "X", "مقاطع فيديو، صور، GIF، ثريد"),
    PINTEREST("pinterest", "بنترست", "Pinterest", "صور أصلية HD، فيديوهات Pin"),
    TIKTOK("tiktok", "تيك توك", "TikTok", "فيديوهات بدون علامة مائية، صوت"),
    REDDIT("reddit", "ريديت", "Reddit", "فيديوهات، GIF، معارض صور"),
    VIMEO("vimeo", "فيميو", "Vimeo", "فيديوهات HD عالية الجودة"),
    DIRECT("direct", "رابط مباشر", "Direct", "MP4, WebM, JPG, PNG, MP3, GIF"),
    OTHER("other", "موقع آخر", "Web", "استخراج وسائط من صفحات الويب"),
}

enum class MediaKind(val id: String, val labelAr: String) {
    VIDEO("video", "فيديو"),
    IMAGE("image", "صورة"),
    AUDIO("audio", "صوت"),
}

enum class DownloadStatus(val id: String, val labelAr: String) {
    QUEUED("queued", "في الانتظار"),
    DOWNLOADING("downloading", "جاري التحميل"),
    PAUSED("paused", "متوقف مؤقتاً"),
    COMPLETED("completed", "مكتمل"),
    FAILED("failed", "فشل التحميل"),
}

enum class VideoQualityOption(val value: String, val labelAr: String, val badge: String) {
    Q2160("2160", "4K فائق الوضوح (2160p)", "4K"),
    Q1440("1440", "2K عالي جداً (1440p)", "2K"),
    Q1080("1080", "Full HD كامل (1080p)", "1080p"),
    Q720("720", "HD عالي (720p)", "720p"),
    Q480("480", "SD قياسي (480p)", "480p"),
    Q360("360", "اقتصادي (360p)", "360p"),
}

enum class VideoCodecOption(val value: String, val labelAr: String) {
    H264("h264", "H.264 / MP4 (متوافق مع الجميع)"),
    VP9("vp9", "VP9 (ضغط وجودة ممتازة)"),
    AV1("av1", "AV1 (أحدث وأصغر حجماً)"),
}

enum class AudioFormatOption(val value: String, val labelAr: String) {
    MP3("mp3", "MP3 (الأكثر انتشاراً)"),
    M4A("m4a", "M4A / AAC (مناسب لهاتفك)"),
    OPUS("opus", "OPUS (نقاء عالٍ وحجم صغير)"),
    WAV("wav", "WAV (بدون فقدان جودة)"),
}

enum class AudioBitrateOption(val value: String, val labelAr: String) {
    B320("320", "320 kbps — ممتازة"),
    B256("256", "256 kbps — عالية جداً"),
    B192("192", "192 kbps — متوازنة"),
    B128("128", "128 kbps — اقتصادية"),
}

enum class DownloadModeOption(val value: String, val labelAr: String) {
    AUTO("auto", "فيديو + صوت (أفضل جودة)"),
    AUDIO("audio", "صوت فقط"),
    MUTE("mute", "فيديو بدون صوت"),
}

enum class ImageFormatOption(val value: String, val labelAr: String) {
    ORIGINAL("original", "الأصلية (Original)"),
    JPG("jpg", "JPG (حجم أصغر)"),
    PNG("png", "PNG (دقة عالية)"),
    WEBP("webp", "WebP (حديثة وخفيفة)"),
}

enum class SpeedLimitOption(val bytesPerSec: Long, val labelAr: String) {
    UNLIMITED(0L, "غير محدود"),
    MB10(10L * 1024 * 1024, "10 ميجا/ث"),
    MB5(5L * 1024 * 1024, "5 ميجا/ث"),
    MB2(2L * 1024 * 1024, "2 ميجا/ث"),
    MB1(1L * 1024 * 1024, "1 ميجا/ث"),
}

enum class FilenameTemplate(val value: String, val labelAr: String, val preview: String) {
    TITLE("title", "اسم الملف فقط", "my_video_clip.mp4"),
    PLATFORM_TITLE("platform_title", "المنصة + العنوان", "YouTube_my_video_clip.mp4"),
    TITLE_QUALITY("title_quality", "العنوان + الجودة", "my_video_clip_1080p.mp4"),
    DATE_TITLE("date_title", "التاريخ + العنوان", "20261223_my_video_clip.mp4"),
}

enum class UserAgentPreset(val value: String, val labelAr: String, val header: String) {
    MOBILE(
        "mobile",
        "متصفح أندرويد (افتراضي)",
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
    ),
    DESKTOP(
        "desktop",
        "متصفح سطح المكتب",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
    ),
    DEFAULT(
        "default",
        "بسيط (MediaPro)",
        "MediaProAndroid/1.0",
    ),
}

enum class LibraryViewMode { GRID, LIST }

data class DownloadSettings(
    val defaultVideoQuality: VideoQualityOption = VideoQualityOption.Q1080,
    val defaultVideoCodec: VideoCodecOption = VideoCodecOption.H264,
    val defaultAudioFormat: AudioFormatOption = AudioFormatOption.MP3,
    val defaultAudioBitrate: AudioBitrateOption = AudioBitrateOption.B192,
    val defaultDownloadMode: DownloadModeOption = DownloadModeOption.AUTO,
    val imageFormat: ImageFormatOption = ImageFormatOption.ORIGINAL,
    val alwaysAskQuality: Boolean = true,
    val wifiOnly: Boolean = false,
    val maxConcurrentDownloads: Int = 2,
    val speedLimit: SpeedLimitOption = SpeedLimitOption.UNLIMITED,
    val autoRetry: Boolean = true,
    val retryCount: Int = 2,
    val timeoutSeconds: Int = 30,
    val stripTrackingParams: Boolean = true,
    val userAgentPreset: UserAgentPreset = UserAgentPreset.MOBILE,
    val folderName: String = "MediaPro",
    val organizeByPlatform: Boolean = true,
    val filenameTemplate: FilenameTemplate = FilenameTemplate.PLATFORM_TITLE,
    val embedMetadata: Boolean = true,
    val skipDuplicates: Boolean = true,
    val customApiEndpoint: String = "",
    val customApiKey: String = "",
    val useFxTwitterHelper: Boolean = true,
    val disableWatermark: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val autoDetectClipboard: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val hapticFeedback: Boolean = true,
)

data class MediaFormatOption(
    val id: String,
    val label: String,
    val qualityBadge: String,
    val extension: String,
    val kind: MediaKind,
    val downloadUrl: String,
    val mimeType: String,
    val estimatedBytes: Long = -1L,
    val resolutionText: String = "",
    val sourceLabel: String = "",
    val isFromCustomServer: Boolean = false,
)

data class AnalyzedMedia(
    val originalUrl: String,
    val cleanUrl: String,
    val platform: SocialPlatform,
    val title: String,
    val author: String = "",
    val thumbnailUrl: String? = null,
    val durationSeconds: Int? = null,
    val options: List<MediaFormatOption>,
    val noteAr: String? = null,
    val requiresExtractorForVideo: Boolean = false,
)

data class ActiveTransferTelemetry(
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = -1L,
)

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long = 0L,
)
