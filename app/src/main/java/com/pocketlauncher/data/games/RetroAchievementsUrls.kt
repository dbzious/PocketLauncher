package com.pocketlauncher.data.games

import java.net.URLEncoder

/**
 * Single source of truth for constructing safe RetroAchievements media URLs
 * (game icons, box art, achievement badges, and user avatars).
 */
object RetroAchievementsUrls {
    private const val MEDIA_HOST = "https://media.retroachievements.org"
    private val BADGE_UNSAFE_REGEX = Regex("[^A-Za-z0-9_-]")

    fun resolveMediaUrl(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) } ?: return null
        return when {
            trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("/") -> "$MEDIA_HOST$trimmed"
            else -> "$MEDIA_HOST/$trimmed"
        }
    }

    fun userPicUrl(username: String): String =
        "$MEDIA_HOST/UserPic/${URLEncoder.encode(username.trim(), "UTF-8")}.png"

    fun badgeUrl(rawBadgeName: String, earned: Boolean = true): String {
        val clean = rawBadgeName.replace(BADGE_UNSAFE_REGEX, "").ifBlank { "00000" }
        val suffix = if (earned) "" else "_lock"
        return "$MEDIA_HOST/Badge/$clean$suffix.png"
    }
}
