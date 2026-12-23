package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioBitrateOption
import com.example.data.model.AudioFormatOption
import com.example.data.model.DownloadModeOption
import com.example.data.model.DownloadSettings
import com.example.data.model.FilenameTemplate
import com.example.data.model.ImageFormatOption
import com.example.data.model.SpeedLimitOption
import com.example.data.model.UserAgentPreset
import com.example.data.model.VideoCodecOption
import com.example.data.model.VideoQualityOption
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "media_pro_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val VIDEO_CODEC = stringPreferencesKey("video_codec")
        val AUDIO_FORMAT = stringPreferencesKey("audio_format")
        val AUDIO_BITRATE = stringPreferencesKey("audio_bitrate")
        val DOWNLOAD_MODE = stringPreferencesKey("download_mode")
        val IMAGE_FORMAT = stringPreferencesKey("image_format")
        val ALWAYS_ASK_QUALITY = booleanPreferencesKey("always_ask_quality")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent")
        val SPEED_LIMIT = stringPreferencesKey("speed_limit")
        val AUTO_RETRY = booleanPreferencesKey("auto_retry")
        val RETRY_COUNT = intPreferencesKey("retry_count")
        val TIMEOUT_SECONDS = intPreferencesKey("timeout_seconds")
        val STRIP_TRACKING = booleanPreferencesKey("strip_tracking")
        val USER_AGENT = stringPreferencesKey("user_agent")
        val FOLDER_NAME = stringPreferencesKey("folder_name")
        val ORGANIZE_BY_PLATFORM = booleanPreferencesKey("organize_by_platform")
        val FILENAME_TEMPLATE = stringPreferencesKey("filename_template")
        val EMBED_METADATA = booleanPreferencesKey("embed_metadata")
        val SKIP_DUPLICATES = booleanPreferencesKey("skip_duplicates")
        val CUSTOM_API_ENDPOINT = stringPreferencesKey("custom_api_endpoint")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        val USE_FX_TWITTER = booleanPreferencesKey("use_fx_twitter")
        val DISABLE_WATERMARK = booleanPreferencesKey("disable_watermark")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_DETECT_CLIPBOARD = booleanPreferencesKey("auto_detect_clipboard")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    }

    val settingsFlow: Flow<DownloadSettings> = context.dataStore.data.map { prefs ->
        DownloadSettings(
            defaultVideoQuality = prefs[Keys.VIDEO_QUALITY]?.let { v ->
                VideoQualityOption.entries.find { it.value == v }
            } ?: VideoQualityOption.Q1080,
            defaultVideoCodec = prefs[Keys.VIDEO_CODEC]?.let { v ->
                VideoCodecOption.entries.find { it.value == v }
            } ?: VideoCodecOption.H264,
            defaultAudioFormat = prefs[Keys.AUDIO_FORMAT]?.let { v ->
                AudioFormatOption.entries.find { it.value == v }
            } ?: AudioFormatOption.MP3,
            defaultAudioBitrate = prefs[Keys.AUDIO_BITRATE]?.let { v ->
                AudioBitrateOption.entries.find { it.value == v }
            } ?: AudioBitrateOption.B192,
            defaultDownloadMode = prefs[Keys.DOWNLOAD_MODE]?.let { v ->
                DownloadModeOption.entries.find { it.value == v }
            } ?: DownloadModeOption.AUTO,
            imageFormat = prefs[Keys.IMAGE_FORMAT]?.let { v ->
                ImageFormatOption.entries.find { it.value == v }
            } ?: ImageFormatOption.ORIGINAL,
            alwaysAskQuality = prefs[Keys.ALWAYS_ASK_QUALITY] ?: true,
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
            maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT] ?: 2).coerceIn(1, 5),
            speedLimit = prefs[Keys.SPEED_LIMIT]?.let { name ->
                SpeedLimitOption.entries.find { it.name == name }
            } ?: SpeedLimitOption.UNLIMITED,
            autoRetry = prefs[Keys.AUTO_RETRY] ?: true,
            retryCount = (prefs[Keys.RETRY_COUNT] ?: 2).coerceIn(1, 5),
            timeoutSeconds = (prefs[Keys.TIMEOUT_SECONDS] ?: 30).coerceIn(10, 120),
            stripTrackingParams = prefs[Keys.STRIP_TRACKING] ?: true,
            userAgentPreset = prefs[Keys.USER_AGENT]?.let { v ->
                UserAgentPreset.entries.find { it.value == v }
            } ?: UserAgentPreset.MOBILE,
            folderName = prefs[Keys.FOLDER_NAME]?.takeIf { it.isNotBlank() } ?: "MediaPro",
            organizeByPlatform = prefs[Keys.ORGANIZE_BY_PLATFORM] ?: true,
            filenameTemplate = prefs[Keys.FILENAME_TEMPLATE]?.let { v ->
                FilenameTemplate.entries.find { it.value == v }
            } ?: FilenameTemplate.PLATFORM_TITLE,
            embedMetadata = prefs[Keys.EMBED_METADATA] ?: true,
            skipDuplicates = prefs[Keys.SKIP_DUPLICATES] ?: true,
            customApiEndpoint = prefs[Keys.CUSTOM_API_ENDPOINT] ?: "",
            customApiKey = prefs[Keys.CUSTOM_API_KEY] ?: "",
            useFxTwitterHelper = prefs[Keys.USE_FX_TWITTER] ?: true,
            disableWatermark = prefs[Keys.DISABLE_WATERMARK] ?: true,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.find { it.name == name }
            } ?: ThemeMode.DARK,
            autoDetectClipboard = prefs[Keys.AUTO_DETECT_CLIPBOARD] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        )
    }

    suspend fun update(transform: (DownloadSettings) -> DownloadSettings) {
        context.dataStore.edit { prefs ->
            val current = DownloadSettings(
                defaultVideoQuality = prefs[Keys.VIDEO_QUALITY]?.let { v -> VideoQualityOption.entries.find { it.value == v } } ?: VideoQualityOption.Q1080,
                defaultVideoCodec = prefs[Keys.VIDEO_CODEC]?.let { v -> VideoCodecOption.entries.find { it.value == v } } ?: VideoCodecOption.H264,
                defaultAudioFormat = prefs[Keys.AUDIO_FORMAT]?.let { v -> AudioFormatOption.entries.find { it.value == v } } ?: AudioFormatOption.MP3,
                defaultAudioBitrate = prefs[Keys.AUDIO_BITRATE]?.let { v -> AudioBitrateOption.entries.find { it.value == v } } ?: AudioBitrateOption.B192,
                defaultDownloadMode = prefs[Keys.DOWNLOAD_MODE]?.let { v -> DownloadModeOption.entries.find { it.value == v } } ?: DownloadModeOption.AUTO,
                imageFormat = prefs[Keys.IMAGE_FORMAT]?.let { v -> ImageFormatOption.entries.find { it.value == v } } ?: ImageFormatOption.ORIGINAL,
                alwaysAskQuality = prefs[Keys.ALWAYS_ASK_QUALITY] ?: true,
                wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
                maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT] ?: 2).coerceIn(1, 5),
                speedLimit = prefs[Keys.SPEED_LIMIT]?.let { name -> SpeedLimitOption.entries.find { it.name == name } } ?: SpeedLimitOption.UNLIMITED,
                autoRetry = prefs[Keys.AUTO_RETRY] ?: true,
                retryCount = (prefs[Keys.RETRY_COUNT] ?: 2).coerceIn(1, 5),
                timeoutSeconds = (prefs[Keys.TIMEOUT_SECONDS] ?: 30).coerceIn(10, 120),
                stripTrackingParams = prefs[Keys.STRIP_TRACKING] ?: true,
                userAgentPreset = prefs[Keys.USER_AGENT]?.let { v -> UserAgentPreset.entries.find { it.value == v } } ?: UserAgentPreset.MOBILE,
                folderName = prefs[Keys.FOLDER_NAME]?.takeIf { it.isNotBlank() } ?: "MediaPro",
                organizeByPlatform = prefs[Keys.ORGANIZE_BY_PLATFORM] ?: true,
                filenameTemplate = prefs[Keys.FILENAME_TEMPLATE]?.let { v -> FilenameTemplate.entries.find { it.value == v } } ?: FilenameTemplate.PLATFORM_TITLE,
                embedMetadata = prefs[Keys.EMBED_METADATA] ?: true,
                skipDuplicates = prefs[Keys.SKIP_DUPLICATES] ?: true,
                customApiEndpoint = prefs[Keys.CUSTOM_API_ENDPOINT] ?: "",
                customApiKey = prefs[Keys.CUSTOM_API_KEY] ?: "",
                useFxTwitterHelper = prefs[Keys.USE_FX_TWITTER] ?: true,
                disableWatermark = prefs[Keys.DISABLE_WATERMARK] ?: true,
                themeMode = prefs[Keys.THEME_MODE]?.let { name -> ThemeMode.entries.find { it.name == name } } ?: ThemeMode.DARK,
                autoDetectClipboard = prefs[Keys.AUTO_DETECT_CLIPBOARD] ?: true,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            )
            val updated = transform(current)
            prefs[Keys.VIDEO_QUALITY] = updated.defaultVideoQuality.value
            prefs[Keys.VIDEO_CODEC] = updated.defaultVideoCodec.value
            prefs[Keys.AUDIO_FORMAT] = updated.defaultAudioFormat.value
            prefs[Keys.AUDIO_BITRATE] = updated.defaultAudioBitrate.value
            prefs[Keys.DOWNLOAD_MODE] = updated.defaultDownloadMode.value
            prefs[Keys.IMAGE_FORMAT] = updated.imageFormat.value
            prefs[Keys.ALWAYS_ASK_QUALITY] = updated.alwaysAskQuality
            prefs[Keys.WIFI_ONLY] = updated.wifiOnly
            prefs[Keys.MAX_CONCURRENT] = updated.maxConcurrentDownloads.coerceIn(1, 5)
            prefs[Keys.SPEED_LIMIT] = updated.speedLimit.name
            prefs[Keys.AUTO_RETRY] = updated.autoRetry
            prefs[Keys.RETRY_COUNT] = updated.retryCount.coerceIn(1, 5)
            prefs[Keys.TIMEOUT_SECONDS] = updated.timeoutSeconds.coerceIn(10, 120)
            prefs[Keys.STRIP_TRACKING] = updated.stripTrackingParams
            prefs[Keys.USER_AGENT] = updated.userAgentPreset.value
            prefs[Keys.FOLDER_NAME] = updated.folderName.ifBlank { "MediaPro" }
            prefs[Keys.ORGANIZE_BY_PLATFORM] = updated.organizeByPlatform
            prefs[Keys.FILENAME_TEMPLATE] = updated.filenameTemplate.value
            prefs[Keys.EMBED_METADATA] = updated.embedMetadata
            prefs[Keys.SKIP_DUPLICATES] = updated.skipDuplicates
            prefs[Keys.CUSTOM_API_ENDPOINT] = updated.customApiEndpoint.trim()
            prefs[Keys.CUSTOM_API_KEY] = updated.customApiKey.trim()
            prefs[Keys.USE_FX_TWITTER] = updated.useFxTwitterHelper
            prefs[Keys.DISABLE_WATERMARK] = updated.disableWatermark
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.AUTO_DETECT_CLIPBOARD] = updated.autoDetectClipboard
            prefs[Keys.NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
            prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedback
        }
    }

    suspend fun resetDefaults() {
        context.dataStore.edit { it.clear() }
    }
}
