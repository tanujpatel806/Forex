package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Manages HTTPS WhatsApp room invite links and the separate direct app download link.
 */
object InviteLinkManager {
    const val DEFAULT_WEB_BASE_URL = "https://ais-pre-exngwwtmslp4cnx3iemkwl-399634237107.asia-east1.run.app"
    const val DEFAULT_APP_DOWNLOAD_URL = DEFAULT_WEB_BASE_URL

    private const val PREFS_NAME = "cameo_share_prefs"
    private const val KEY_CUSTOM_DOWNLOAD_URL = "custom_app_download_url"

    fun buildHttpsInviteLink(roomCode: String): String {
        val cleanCode = sanitizeRoomCode(roomCode)
        return Uri.parse(DEFAULT_WEB_BASE_URL)
            .buildUpon()
            .appendPath("room")
            .appendQueryParameter("code", cleanCode)
            .build()
            .toString()
    }

    fun buildWhatsAppInviteMessage(roomCode: String, downloadUrl: String): String {
        val cleanCode = sanitizeRoomCode(roomCode)
        val inviteUrl = buildHttpsInviteLink(cleanCode)
        return buildString {
            append("🎄 Join my Cameo Holiday Card Game room!\n")
            append("Room Code: ").append(cleanCode).append("\n")
            append("Join Game (HTTPS): ").append(inviteUrl).append("\n")
            append("Download App: ").append(downloadUrl)
        }
    }

    fun buildAppDownloadShareMessage(downloadUrl: String): String {
        return "🎄 Play Cameo Holiday Card Game with me!\nDownload the app here: $downloadUrl"
    }

    fun getAppDownloadUrl(context: Context): String {
        val saved = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_DOWNLOAD_URL, null)
            ?.trim()
        return if (isValidHttpsUrl(saved)) saved!! else DEFAULT_APP_DOWNLOAD_URL
    }

    fun saveAppDownloadUrl(context: Context, rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_CUSTOM_DOWNLOAD_URL)
                .apply()
            return Result.success(DEFAULT_APP_DOWNLOAD_URL)
        }
        if (!isValidHttpsUrl(trimmed)) {
            return Result.failure(IllegalArgumentException("Enter a valid https:// download link"))
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_DOWNLOAD_URL, trimmed)
            .apply()
        return Result.success(trimmed)
    }

    fun isValidHttpsUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val parsed = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
    }

    fun sanitizeRoomCode(raw: String): String {
        return raw.trim()
            .uppercase()
            .filter { it.isLetterOrDigit() }
            .take(12)
    }

    /**
     * Extracts a room code whether the user pastes a raw code (ABC123),
     * a custom link (cameocards://room?code=ABC123), or an HTTPS WhatsApp invite link.
     */
    fun extractRoomCodeFromInput(input: String): String {
        val trimmed = input.trim()
        val match = Regex("(?:[?&]|\\b)(?:code|room)=([A-Za-z0-9]{4,12})", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (match != null) {
            return sanitizeRoomCode(match.groupValues[1]).take(8)
        }
        return sanitizeRoomCode(trimmed).take(8)
    }

    fun extractRoomCodeFromUri(uri: Uri?): String? {
        if (uri == null) return null
        val path = uri.path?.trimEnd('/') ?: ""
        val isCameoRoomDeepLink = uri.scheme.equals("cameocards", ignoreCase = true) &&
            uri.host.equals("room", ignoreCase = true)
        val isHttpsRoomDeepLink = uri.scheme.equals("https", ignoreCase = true) &&
            (path == "/room" || path.startsWith("/room/"))

        if (!isCameoRoomDeepLink && !isHttpsRoomDeepLink) return null

        val rawCode = uri.getQueryParameter("code") ?: uri.getQueryParameter("room") ?: return null
        val clean = sanitizeRoomCode(rawCode)
        return clean.takeIf { it.length >= 4 }
    }

    fun shareViaWhatsAppOrChooser(context: Context, message: String, chooserTitle: String) {
        val waUri = Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
        val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        try {
            context.startActivity(waIntent)
        } catch (_: Exception) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            runCatching {
                context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
            }
        }
    }

    fun openExternalHttpsUrl(context: Context, url: String): Boolean {
        if (!isValidHttpsUrl(url)) return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.trim())).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
