package com.pocketlauncher.ui.search

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.util.TextNormalization
import java.util.Locale

enum class UniversalSearchActionType {
    WEB_SEARCH,
    PLAY_STORE
}

sealed class UniversalSearchItem {
    data class Game(val entry: GameEntry) : UniversalSearchItem()
    data class App(val info: AppInfo) : UniversalSearchItem()
    data class QuickAction(val type: UniversalSearchActionType) : UniversalSearchItem()
}

data class UniversalSearchResult(
    val games: List<GameEntry> = emptyList(),
    val apps: List<AppInfo> = emptyList(),
    val isQuerying: Boolean = false
)

object UniversalSearchEngine {
    const val MAX_GAMES_QUERY = 24
    const val MAX_APPS_QUERY = 20
    const val MAX_GAMES_IDLE = 6
    const val MAX_APPS_IDLE = 6

    fun search(
        query: String,
        games: List<GameEntry>,
        apps: List<AppInfo>,
        includeGames: Boolean,
        favoriteAppComponents: Set<String> = emptySet(),
        recentAppComponents: List<String> = emptyList()
    ): UniversalSearchResult {
        val trimmed = query.trim()
        val normQuery = TextNormalization.normalizeTitleKey(trimmed)
        val tokens = normQuery.split(' ').filter { it.isNotBlank() }

        if (tokens.isEmpty()) {
            val idleGames = if (includeGames) {
                val played = games.filter { it.lastPlayedMs > 0L }
                    .sortedByDescending { it.lastPlayedMs }
                val base = if (played.isNotEmpty()) played else games.sortedWith(
                    compareByDescending<GameEntry> { it.isFavorite }
                        .thenBy { it.cleanTitle.lowercase(Locale.ROOT) }
                )
                base.take(MAX_GAMES_IDLE)
            } else {
                emptyList()
            }

            val recentRank = recentAppComponents.withIndex().associate { (i, key) -> key to i }
            val idleApps = apps.sortedWith(
                compareBy<AppInfo> { recentRank[it.componentKey] ?: Int.MAX_VALUE }
                    .thenByDescending { it.componentKey in favoriteAppComponents }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
            ).take(MAX_APPS_IDLE)

            return UniversalSearchResult(
                games = idleGames,
                apps = idleApps,
                isQuerying = false
            )
        }

        val matchedGames = if (includeGames && games.isNotEmpty()) {
            games.mapNotNull { game ->
                val score = scoreGame(game, normQuery, tokens)
                if (score == Int.MAX_VALUE) null else game to score
            }
                .sortedWith(
                    compareBy<Pair<GameEntry, Int>> { it.second }
                        .thenByDescending { it.first.isFavorite }
                        .thenByDescending { it.first.lastPlayedMs }
                        .thenBy { it.first.cleanTitle.lowercase(Locale.ROOT) }
                )
                .take(MAX_GAMES_QUERY)
                .map { it.first }
        } else {
            emptyList()
        }

        val recentRank = recentAppComponents.withIndex().associate { (i, key) -> key to i }
        val matchedApps = apps.mapNotNull { app ->
            val score = scoreApp(app, normQuery, tokens)
            if (score == Int.MAX_VALUE) null else app to score
        }
            .sortedWith(
                compareBy<Pair<AppInfo, Int>> { it.second }
                    .thenByDescending { it.first.componentKey in favoriteAppComponents }
                    .thenBy { recentRank[it.first.componentKey] ?: Int.MAX_VALUE }
                    .thenBy { it.first.label.lowercase(Locale.ROOT) }
            )
            .take(MAX_APPS_QUERY)
            .map { it.first }

        return UniversalSearchResult(
            games = matchedGames,
            apps = matchedApps,
            isQuerying = true
        )
    }

    fun flattenForNavigation(result: UniversalSearchResult, query: String): List<UniversalSearchItem> = buildList {
        result.games.forEach { add(UniversalSearchItem.Game(it)) }
        result.apps.forEach { add(UniversalSearchItem.App(it)) }
        if (query.trim().isNotEmpty()) {
            add(UniversalSearchItem.QuickAction(UniversalSearchActionType.WEB_SEARCH))
            add(UniversalSearchItem.QuickAction(UniversalSearchActionType.PLAY_STORE))
        }
    }

    private fun scoreGame(game: GameEntry, normQuery: String, tokens: List<String>): Int {
        val normClean = TextNormalization.normalizeTitleKey(game.cleanTitle)
        val normRaw = TextNormalization.normalizeTitleKey(game.title)
        val normScraped = game.scrapedTitle?.let { TextNormalization.normalizeTitleKey(it) }.orEmpty()
        val sys = GameSystem.fromId(game.systemId)
        val systemExactTokens = buildSet {
            if (sys != null) {
                val normDisplay = TextNormalization.normalizeTitleKey(sys.displayName)
                val normShort = TextNormalization.normalizeTitleKey(sys.shortCode)
                if (normDisplay.isNotBlank()) {
                    add(normDisplay)
                    normDisplay.split(' ').filter { it.length >= 2 }.forEach(::add)
                }
                if (normShort.isNotBlank()) add(normShort)
            }
        }

        fun tokenMatchesTitle(token: String): Boolean =
            normClean.contains(token) || normRaw.contains(token) || normScraped.contains(token)

        val allMatchTitle = tokens.all(::tokenMatchesTitle)
        if (!allMatchTitle) {
            // Only allow system tokens as an exact system name/code filter (never a mid-word substring like "droid" in "android")
            val anyMatchesTitle = tokens.any(::tokenMatchesTitle)
            val allMatchTitleOrExactSystem = tokens.all { token ->
                tokenMatchesTitle(token) || token in systemExactTokens
            }
            val exactSystemQuery = tokens.size == 1 && normQuery in systemExactTokens
            if (!exactSystemQuery && !(tokens.size >= 2 && anyMatchesTitle && allMatchTitleOrExactSystem)) {
                return Int.MAX_VALUE
            }
        }

        return when {
            normClean == normQuery || normScraped == normQuery -> 0
            normClean.startsWith(normQuery) || normScraped.startsWith(normQuery) -> 1
            tokens.all { token -> hasWordPrefix(normClean, token) || hasWordPrefix(normScraped, token) } -> 2
            allMatchTitle -> 3
            else -> 4
        }
    }

    private fun scoreApp(app: AppInfo, normQuery: String, tokens: List<String>): Int {
        val normLabel = TextNormalization.normalizeTitleKey(app.label)
        if (!tokens.all { token -> normLabel.contains(token) }) return Int.MAX_VALUE

        return when {
            normLabel == normQuery -> 0
            normLabel.startsWith(normQuery) -> 1
            tokens.all { token -> hasWordPrefix(normLabel, token) } -> 2
            else -> 3
        }
    }

    private fun hasWordPrefix(haystack: String, token: String): Boolean {
        if (haystack.startsWith(token)) return true
        return haystack.contains(" $token")
    }
}

object UniversalSearchIntents {
    fun launchWebSearch(context: Context, query: String): Boolean {
        val clean = query.trim()
        if (clean.isEmpty()) return false
        val encoded = Uri.encode(clean)
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, clean)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        // Prefer user's default browser / web search handler cleanly
        return runCatching {
            context.startActivity(webSearchIntent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(browserIntent)
                true
            }.getOrDefault(false)
        }
    }

    fun launchPlayStoreSearch(context: Context, query: String): Boolean {
        val clean = query.trim()
        if (clean.isEmpty()) return false
        val encoded = Uri.encode(clean)
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded&c=apps")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webFallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$encoded&c=apps")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(marketIntent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(webFallback)
                true
            }.getOrDefault(false)
        }
    }
}
