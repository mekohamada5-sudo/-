package com.example.data.util

import com.example.data.model.FilenameTemplate
import com.example.data.model.SocialPlatform
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object Formatters {
    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "غير معروف"
        if (bytes < 1024L) return "$bytes B"
        val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceAtMost(4)
        val pre = "KMGT"[exp - 1]
        val value = bytes / 1024.0.pow(exp.toDouble())
        return String.format(Locale.US, "%.1f %sB", value, pre)
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 KB/s"
        return "${formatBytes(bytesPerSec)}/s"
    }

    fun formatEta(seconds: Long): String {
        if (seconds <= 0L || seconds > 86400L) return "--:--"
        val mins = seconds / 60
        val secs = seconds % 60
        return if (mins >= 60) {
            val hrs = mins / 60
            val remMins = mins % 60
            String.format(Locale.US, "%d:%02d:%02d", hrs, remMins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatDuration(seconds: Int?): String? {
        if (seconds == null || seconds <= 0) return null
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatTimestamp(millis: Long): String {
        val diff = System.currentTimeMillis() - millis
        return when {
            diff < 60_000L -> "الآن"
            diff < 3_600_000L -> "منذ ${diff / 60_000L} د"
            diff < 86_400_000L -> "منذ ${diff / 3_600_000L} س"
            else -> SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("ar")).format(Date(millis))
        }
    }

    fun sanitizeFileName(raw: String, maxLen: Int = 72): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]+"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
        val base = if (cleaned.isBlank()) "media_${System.currentTimeMillis()}" else cleaned
        return if (base.length > maxLen) base.take(maxLen).trim() else base
    }

    fun buildOutputFileName(
        title: String,
        platform: SocialPlatform,
        qualityLabel: String,
        extension: String,
        template: FilenameTemplate,
    ): String {
        val safeTitle = sanitizeFileName(title, 56)
        val safeQuality = qualityLabel.replace(Regex("[^a-zA-Z0-9]+"), "").lowercase(Locale.US)
        val datePrefix = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val baseName = when (template) {
            FilenameTemplate.TITLE -> safeTitle
            FilenameTemplate.PLATFORM_TITLE -> "${platform.displayNameEn}_$safeTitle"
            FilenameTemplate.TITLE_QUALITY ->
                if (safeQuality.isNotBlank()) "${safeTitle}_$safeQuality" else safeTitle
            FilenameTemplate.DATE_TITLE -> "${datePrefix}_$safeTitle"
        }
        val cleanExt = extension.lowercase(Locale.US).trimStart('.').ifBlank { "bin" }
        return "${sanitizeFileName(baseName, 80)}.$cleanExt"
    }
}
