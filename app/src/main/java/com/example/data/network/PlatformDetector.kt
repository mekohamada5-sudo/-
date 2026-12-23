package com.example.data.network

import android.net.Uri
import com.example.data.model.MediaKind
import com.example.data.model.SocialPlatform
import java.util.Locale

object PlatformDetector {

    private val urlRegex = Regex("""https?://[^\s<>"'\]\)]+""", RegexOption.IGNORE_CASE)

    private val trackingParams = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "igsh", "igshid", "si", "fbclid", "gclid", "s", "t", "feature", "ref",
        "ref_src", "ref_url", "pp", "spm", "share_id", "sender_device",
    )

    private val videoExtensions = setOf("mp4", "webm", "mov", "mkv", "m4v", "3gp")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif")
    private val audioExtensions = setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac")

    fun extractFirstUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        return urlRegex.find(rawText)?.value?.trimEnd('.', ',', ';', ')', ']')
    }

    fun isValidHttpUrl(url: String): Boolean {
        return try {
            val uri = Uri.parse(url.trim())
            val scheme = uri.scheme?.lowercase(Locale.US)
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun cleanUrl(rawUrl: String, stripTracking: Boolean): String {
        val trimmed = rawUrl.trim()
        if (!stripTracking) return trimmed
        return try {
            val uri = Uri.parse(trimmed)
            val host = uri.host ?: return trimmed
            val queryNames = uri.queryParameterNames
            if (queryNames.isEmpty()) return trimmed
            val builder = uri.buildUpon().clearQuery()
            for (name in queryNames) {
                if (name.lowercase(Locale.US) !in trackingParams) {
                    uri.getQueryParameters(name).forEach { value ->
                        builder.appendQueryParameter(name, value)
                    }
                }
            }
            // Keep clean URL even if scheme/host unchanged
            if (host.contains("youtu.be") || host.contains("youtube.com")) {
                builder.build().toString()
            } else {
                builder.build().toString()
            }
        } catch (_: Exception) {
            trimmed
        }
    }

    fun detectPlatform(url: String): SocialPlatform {
        val uri = try {
            Uri.parse(url.trim())
        } catch (_: Exception) {
            return SocialPlatform.OTHER
        }
        val host = uri.host?.lowercase(Locale.US)?.removePrefix("www.")?.removePrefix("m.") ?: ""
        val path = uri.path?.lowercase(Locale.US) ?: ""
        val ext = path.substringAfterLast('.', "")
        if (ext in videoExtensions || ext in imageExtensions || ext in audioExtensions) {
            return SocialPlatform.DIRECT
        }
        return when {
            host == "youtu.be" || host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") ->
                SocialPlatform.YOUTUBE
            host.endsWith("instagram.com") || host == "instagr.am" ->
                SocialPlatform.INSTAGRAM
            host.endsWith("facebook.com") || host == "fb.watch" || host == "fb.com" ->
                SocialPlatform.FACEBOOK
            host.endsWith("twitter.com") || host == "x.com" || host.endsWith(".x.com") || host == "t.co" ->
                SocialPlatform.TWITTER
            host.endsWith("pinterest.com") || host == "pin.it" || host.contains("pinterest.") || host.endsWith("pinimg.com") ->
                SocialPlatform.PINTEREST
            host.endsWith("tiktok.com") || host == "vm.tiktok.com" || host == "vt.tiktok.com" ->
                SocialPlatform.TIKTOK
            host.endsWith("reddit.com") || host == "redd.it" || host == "v.redd.it" || host == "i.redd.it" ->
                SocialPlatform.REDDIT
            host.endsWith("vimeo.com") || host == "player.vimeo.com" ->
                SocialPlatform.VIMEO
            else -> SocialPlatform.OTHER
        }
    }

    fun guessDirectMediaKind(url: String, contentType: String? = null): MediaKind? {
        val ct = contentType?.lowercase(Locale.US) ?: ""
        if (ct.startsWith("video/")) return MediaKind.VIDEO
        if (ct.startsWith("image/")) return MediaKind.IMAGE
        if (ct.startsWith("audio/")) return MediaKind.AUDIO
        val path = try {
            Uri.parse(url).path?.lowercase(Locale.US) ?: ""
        } catch (_: Exception) {
            ""
        }
        val ext = path.substringAfterLast('.', "")
        return when (ext) {
            in videoExtensions -> MediaKind.VIDEO
            in imageExtensions -> MediaKind.IMAGE
            in audioExtensions -> MediaKind.AUDIO
            else -> null
        }
    }

    fun extractExtension(url: String, contentType: String?, fallback: String): String {
        val ct = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US)
        val fromCt = when (ct) {
            "video/mp4" -> "mp4"
            "video/webm" -> "webm"
            "video/quicktime" -> "mov"
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/mp4", "audio/x-m4a", "audio/aac" -> "m4a"
            "audio/ogg", "audio/opus" -> "opus"
            "audio/wav", "audio/x-wav" -> "wav"
            else -> null
        }
        if (fromCt != null) return fromCt
        val pathExt = try {
            Uri.parse(url).path?.substringAfterLast('.', "")?.lowercase(Locale.US)
        } catch (_: Exception) {
            null
        }
        return if (!pathExt.isNullOrBlank() && pathExt.length in 2..5 && pathExt.all { it.isLetterOrDigit() }) {
            pathExt
        } else {
            fallback
        }
    }

    fun extractYouTubeVideoId(url: String): String? {
        return try {
            val uri = Uri.parse(url)
            val host = uri.host?.lowercase(Locale.US) ?: return null
            when {
                host == "youtu.be" -> uri.pathSegments.firstOrNull()
                host.contains("youtube") -> {
                    uri.getQueryParameter("v")
                        ?: uri.pathSegments.let { segments ->
                            val idx = segments.indexOfFirst { it == "shorts" || it == "embed" || it == "live" }
                            if (idx != -1 && idx + 1 < segments.size) segments[idx + 1] else null
                        }
                }
                else -> null
            }?.takeIf { it.matches(Regex("^[a-zA-Z0-9_-]{11}$")) }
        } catch (_: Exception) {
            null
        }
    }

    fun extractTwitterStatusInfo(url: String): Pair<String, String>? {
        val regex = Regex("""(?:twitter\.com|x\.com)/([^/]+)/status/(\d+)""", RegexOption.IGNORE_CASE)
        val match = regex.find(url) ?: return null
        return match.groupValues[1] to match.groupValues[2]
    }
}
