package com.pocketlauncher.data.games

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ScrapeMatchCandidate(
    val id: String,
    val provider: String,
    val title: String,
    val releaseYear: String? = null,
    val previewCoverUrl: String? = null,
    val data: ScrapedGameData
)

internal object SteamGridDbClient {
    private const val BASE_URL = "https://www.steamgriddb.com/api/v2"
    private const val USER_AGENT = "PocketLauncher/1.0"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_BYTES = 1 * 1024 * 1024

    data class SgdbSearchHit(
        val id: Int,
        val name: String,
        val releaseYear: String?
    )

    fun searchGames(query: String, apiKey: String, limit: Int = 8): List<SgdbSearchHit> {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2 || apiKey.isBlank()) return emptyList()
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8").replace("+", "%20")
        val body = httpGet("$BASE_URL/search/autocomplete/$encoded", apiKey) ?: return emptyList()
        return parseSearchResponse(body, limit)
    }

    internal fun parseSearchResponse(rawJson: String, limit: Int = 8): List<SgdbSearchHit> = runCatching {
        val root = JSONObject(rawJson)
        if (!root.optBoolean("success", false)) return@runCatching emptyList()
        val data = root.optJSONArray("data") ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until minOf(data.length(), limit)) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optInt("id", -1)
                val name = obj.optString("name").trim()
                if (id <= 0 || name.isBlank()) continue
                val releaseEpoch = obj.optLong("release_date", 0L)
                val year = if (releaseEpoch > 0L) {
                    val sdf = SimpleDateFormat("yyyy", Locale.ROOT).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    sdf.format(Date(releaseEpoch * 1000L))
                } else null
                add(SgdbSearchHit(id = id, name = name, releaseYear = year))
            }
        }
    }.getOrDefault(emptyList())

    fun fetchArtworkForGame(hit: SgdbSearchHit, apiKey: String): ScrapedGameData? {
        if (apiKey.isBlank()) return null
        val gridsBody = httpGet(
            "$BASE_URL/grids/game/${hit.id}?dimensions=600x900,342x482,660x930",
            apiKey
        )
        val coverUrl = gridsBody?.let(::parseFirstAssetUrl)
            ?: httpGet("$BASE_URL/grids/game/${hit.id}", apiKey)?.let(::parseFirstAssetUrl)
        val fanartUrl = httpGet("$BASE_URL/heroes/game/${hit.id}", apiKey)?.let(::parseFirstAssetUrl)
        val marqueeUrl = httpGet("$BASE_URL/logos/game/${hit.id}", apiKey)?.let(::parseFirstAssetUrl)
        if (coverUrl == null && fanartUrl == null && marqueeUrl == null) return null
        return ScrapedGameData(
            title = hit.name,
            releaseYear = hit.releaseYear,
            coverUrl = coverUrl,
            fanartUrl = fanartUrl,
            marqueeUrl = marqueeUrl
        )
    }

    fun fetchBestMatch(query: String, apiKey: String): ScrapedGameData? {
        val hits = searchGames(query, apiKey, limit = 10)
        val best = pickBestHit(query, hits) ?: return null
        return fetchArtworkForGame(best, apiKey)
    }

    private val NOISE_WORDS = setOf("the", "a", "an", "of", "and", "version", "edition", "ver")
    private val TOKEN_SPLIT_REGEX = Regex("""[^a-z0-9]+""")

    private fun tokenizeForMatch(raw: String): List<String> =
        com.pocketlauncher.util.TextNormalization.stripDiacritics(raw)
            .lowercase(Locale.ROOT)
            .split(TOKEN_SPLIT_REGEX)
            .filter { it.isNotBlank() && it !in NOISE_WORDS }

    private fun isNumberToken(token: String): Boolean = token.all { it.isDigit() }

    internal fun pickBestHit(query: String, hits: List<SgdbSearchHit>): SgdbSearchHit? {
        if (hits.isEmpty()) return null
        val normQuery = GameScraper.normalizeMatchKey(query)
        hits.firstOrNull { GameScraper.normalizeMatchKey(it.name) == normQuery }?.let { return it }

        val queryTokens = tokenizeForMatch(query).toSet()
        if (queryTokens.isEmpty()) return null
        val queryNumbers = queryTokens.filter(::isNumberToken).toSet()

        var bestHit: SgdbSearchHit? = null
        var bestScore = 0.0

        for (hit in hits) {
            val hitTokens = tokenizeForMatch(hit.name).toSet()
            if (hitTokens.isEmpty()) continue
            val matched = queryTokens.intersect(hitTokens)
            if (matched.isEmpty()) continue

            // Multi-word queries must not accept a hit that shares only a single franchise word
            // (e.g. "Pokemon Boundless Black 2" must NEVER match "Pokemon Pinball").
            if (queryTokens.size >= 2 && hitTokens.size >= 2 && matched.size < 2) continue

            val precision = matched.size.toDouble() / hitTokens.size.toDouble()
            val recall = matched.size.toDouble() / queryTokens.size.toDouble()
            var f1 = (2.0 * precision * recall) / (precision + recall)

            // Sequel/number alignment: reward matching sequel number, penalize mismatched sequel numbers
            val hitNumbers = hitTokens.filter(::isNumberToken).toSet()
            if (queryNumbers.isNotEmpty() || hitNumbers.isNotEmpty()) {
                when {
                    queryNumbers == hitNumbers -> f1 += 0.08
                    queryNumbers.isNotEmpty() && hitNumbers.isNotEmpty() && queryNumbers.intersect(hitNumbers).isEmpty() -> f1 -= 0.30
                    else -> f1 -= 0.12
                }
            }

            // Require every distinctive word of the candidate hit to be well-represented
            // (rejects unrelated spin-offs whose extra words don't appear in the query)
            if (precision < 0.60) continue

            if (f1 > bestScore) {
                bestScore = f1
                bestHit = hit
            }
        }

        // Strict minimum similarity threshold: never blindly fall back to hits.first()
        return if (bestScore >= 0.55) bestHit else null
    }

    internal fun parseFirstAssetUrl(rawJson: String): String? = runCatching {
        val root = JSONObject(rawJson)
        if (!root.optBoolean("success", false)) return@runCatching null
        val arr = root.optJSONArray("data") ?: return@runCatching null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url").trim()
            if (url.startsWith("https://") || url.startsWith("http://")) return@runCatching url
        }
        null
    }.getOrNull()

    private fun httpGet(urlStr: String, apiKey: String): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) return@runCatching null
                    out.write(buf, 0, read)
                }
                out.toByteArray().toString(Charsets.UTF_8)
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
