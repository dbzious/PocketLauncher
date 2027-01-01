package com.pocketlauncher.data.games

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

internal object GameScraperSearchHelpers {
    private val SEARCH_SPECIAL_CHARS_REGEX = Regex("""[!?:;'’"`´,.\\/_\-&+~()\[\]{}]+""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val TOKEN_SPLIT_REGEX = Regex("""[^a-z0-9]+""")

    fun buildSearchQueryVariants(rawTitle: String, romBaseName: String = ""): List<String> {
        val out = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        fun addUnique(candidate: String) {
            val cleaned = candidate.trim().replace(MULTI_SPACE_REGEX, " ")
            if (cleaned.length >= 2 && seen.add(cleaned.lowercase(Locale.ROOT))) {
                out += cleaned
            }
        }
        fun stripSpecial(s: String): String =
            s.replace(SEARCH_SPECIAL_CHARS_REGEX, " ").replace(MULTI_SPACE_REGEX, " ").trim()

        val clean = rawTitle.trim()
        addUnique(clean)
        addUnique(stripSpecial(clean))
        val base = romBaseName.trim()
        if (base.isNotEmpty() && !base.equals(clean, ignoreCase = true)) {
            addUnique(base)
            addUnique(stripSpecial(base))
        }
        return out
    }

    fun normalizeMatchKey(raw: String): String =
        com.pocketlauncher.util.TextNormalization.stripDiacritics(raw)
            .lowercase(Locale.ROOT)
            .replace(TOKEN_SPLIT_REGEX, "")

    fun scoreCandidateTitles(candidateTitles: List<String>, targetTitle: String): Int {
        val targetKey = normalizeMatchKey(targetTitle)
        val targetTokens = com.pocketlauncher.util.TextNormalization.stripDiacritics(targetTitle)
            .lowercase(Locale.ROOT)
            .split(TOKEN_SPLIT_REGEX)
            .filter { it.length >= 2 }
            .toSet()
        return candidateTitles.maxOfOrNull { t ->
            val normLower = com.pocketlauncher.util.TextNormalization.stripDiacritics(t).lowercase(Locale.ROOT)
            val k = normLower.replace(TOKEN_SPLIT_REGEX, "")
            val overlap = if (targetTokens.isEmpty()) 0 else targetTokens.count { it in normLower }
            when {
                k == targetKey -> 1000
                k.startsWith(targetKey) || targetKey.startsWith(k) -> 500 - kotlin.math.abs(k.length - targetKey.length)
                overlap > 0 -> 200 + overlap * 40 - kotlin.math.abs(k.length - targetKey.length)
                else -> -kotlin.math.abs(k.length - targetKey.length)
            }
        } ?: Int.MIN_VALUE
    }

    fun isUnmistakableCandidate(ranked: List<Pair<Int, ScrapeMatchCandidate>>): Boolean =
        when {
            ranked.isEmpty() -> false
            ranked.size == 1 -> ranked[0].first >= 450
            else -> ranked[0].first >= 1000 && ranked[1].first < 1000
        }

    fun rankSteamGridDbHits(
        hits: List<SteamGridDbClient.SgdbSearchHit>,
        targetTitle: String
    ): List<Pair<Int, ScrapeMatchCandidate>> =
        hits.take(12).map { hit ->
            val score = scoreCandidateTitles(listOf(hit.name), targetTitle)
            score to ScrapeMatchCandidate(
                id = "sgdb_${hit.id}",
                provider = "SteamGridDB",
                title = hit.name,
                releaseYear = hit.releaseYear,
                previewCoverUrl = null,
                data = ScrapedGameData(title = hit.name, releaseYear = hit.releaseYear)
            )
        }.sortedByDescending { it.first }

    fun parseTheGamesDbSearchCandidates(
        jsonText: String,
        targetTitle: String,
        extractImages: (JSONObject?, JSONArray?) -> ScrapedGameData
    ): List<Pair<Int, ScrapeMatchCandidate>> = runCatching {
        val root = JSONObject(jsonText)
        val games = root.optJSONObject("data")?.optJSONArray("games") ?: return emptyList()
        if (games.length() == 0) return emptyList()
        val boxartInc = root.optJSONObject("include")?.optJSONObject("boxart")
        val baseUrlObj = boxartInc?.optJSONObject("base_url")
        val boxartDataObj = boxartInc?.optJSONObject("data")
        val ranked = mutableListOf<Pair<Int, ScrapeMatchCandidate>>()
        for (i in 0 until minOf(games.length(), 12)) {
            val g = games.optJSONObject(i) ?: continue
            val gameIdInt = g.optInt("id", 0)
            if (gameIdInt <= 0) continue
            val gameIdStr = gameIdInt.toString()
            val title = g.optString("game_title").trim().takeIf { it.isNotBlank() } ?: continue
            val score = scoreCandidateTitles(listOf(title), targetTitle)
            val overview = g.optString("overview").trim().takeIf { it.isNotBlank() }
            val releaseYear = GameLibraryUtils.extractYear(g.optString("release_date"))
            val players = g.optInt("players", 0).takeIf { it > 0 }?.toString()
            val extracted = extractImages(baseUrlObj, boxartDataObj?.optJSONArray(gameIdStr))
            val data = ScrapedGameData(
                title = title,
                description = overview,
                releaseYear = releaseYear,
                players = players,
                coverUrl = extracted.coverUrl,
                screenshotUrl = extracted.screenshotUrl,
                fanartUrl = extracted.fanartUrl,
                marqueeUrl = extracted.marqueeUrl,
                marqueeFallbackUrls = extracted.marqueeFallbackUrls
            )
            ranked += score to ScrapeMatchCandidate(
                id = "tgdb_$gameIdStr",
                provider = "TheGamesDB",
                title = title,
                releaseYear = releaseYear,
                previewCoverUrl = extracted.coverUrl,
                data = data
            )
        }
        ranked.sortedByDescending { it.first }
    }.getOrDefault(emptyList())

    fun parseTheGamesDbImagesResponse(
        jsonText: String,
        gameId: String
    ): ScrapedGameData? = runCatching {
        val root = JSONObject(jsonText)
        val data = root.optJSONObject("data") ?: return null
        val baseUrlObj = data.optJSONObject("base_url")
        val imagesArr = data.optJSONObject("images")?.optJSONArray(gameId) ?: return null
        extractTgdbImages(baseUrlObj, imagesArr)
    }.getOrNull()

    fun extractTgdbImages(
        baseUrlObj: JSONObject?,
        imagesForGame: JSONArray?
    ): ScrapedGameData {
        val largeBase = baseUrlObj?.optString("large")?.takeIf { it.isNotBlank() }
            ?: baseUrlObj?.optString("medium")?.takeIf { it.isNotBlank() }
            ?: baseUrlObj?.optString("original")?.takeIf { it.isNotBlank() }
        val originalBase = baseUrlObj?.optString("original")?.takeIf { it.isNotBlank() } ?: largeBase
        if (largeBase.isNullOrBlank() || imagesForGame == null) return ScrapedGameData()

        var coverUrl: String? = null
        var screenshotUrl: String? = null
        var fanartUrl: String? = null
        var clearLogoUrl: String? = null
        var bannerUrl: String? = null

        for (i in 0 until imagesForGame.length()) {
            val img = imagesForGame.optJSONObject(i) ?: continue
            val type = img.optString("type").lowercase(Locale.ROOT)
            val side = img.optString("side").lowercase(Locale.ROOT)
            val file = img.optString("filename").trim().takeIf { it.isNotBlank() } ?: continue
            when {
                type == "boxart" && (side == "front" || coverUrl == null) -> coverUrl = "$largeBase$file"
                type == "screenshot" && screenshotUrl == null -> screenshotUrl = "$largeBase$file"
                type == "fanart" && fanartUrl == null -> fanartUrl = "$largeBase$file"
                type == "clearlogo" && clearLogoUrl == null -> clearLogoUrl = "${originalBase ?: largeBase}$file"
                type == "banner" && bannerUrl == null -> bannerUrl = "$largeBase$file"
            }
        }
        val resolvedMarquee = clearLogoUrl ?: bannerUrl
        val marqueeFallbacks = listOfNotNull(bannerUrl).filter { it != resolvedMarquee }
        return ScrapedGameData(
            coverUrl = coverUrl,
            screenshotUrl = screenshotUrl,
            fanartUrl = fanartUrl,
            marqueeUrl = resolvedMarquee,
            marqueeFallbackUrls = marqueeFallbacks
        )
    }

    fun isPdfFile(file: java.io.File): Boolean = runCatching {
        if (!file.isFile || file.length() < 5L) return false
        val header = ByteArray(5)
        val n = file.inputStream().use { it.read(header) }
        n >= 5 && header[0] == '%'.code.toByte() && header[1] == 'P'.code.toByte() &&
            header[2] == 'D'.code.toByte() && header[3] == 'F'.code.toByte() && header[4] == '-'.code.toByte()
    }.getOrDefault(false)

    fun executeDownloadToFile(
        urlStr: String,
        destFile: java.io.File,
        maxBytes: Int,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        userAgent: String
    ): Pair<Int, Long> = runCatching {
        val conn = (java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("User-Agent", userAgent)
        }
        try {
            val code = conn.responseCode
            if (code in 200..299) {
                if (conn.contentLengthLong > maxBytes) return@runCatching code to -1L
                destFile.parentFile?.mkdirs()
                var total = 0L
                val ok = conn.inputStream.use { inp ->
                    destFile.outputStream().use { out ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val n = inp.read(buf)
                            if (n <= 0) break
                            total += n
                            if (total > maxBytes) return@use false
                            out.write(buf, 0, n)
                        }
                        true
                    }
                }
                if (!ok) {
                    runCatching { destFile.delete() }
                    code to -1L
                } else {
                    code to total
                }
            } else {
                code to -1L
            }
        } finally {
            conn.disconnect()
        }
    }.getOrElse {
        runCatching { destFile.delete() }
        -1 to -1L
    }

    fun guessVideoExtension(url: String): String {
        val lower = url.substringBefore('?').lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".webm") -> "webm"
            lower.endsWith(".mkv") -> "mkv"
            else -> "mp4"
        }
    }

    fun guessImageExtension(url: String, bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) return "jpg"
        if (bytes.size >= 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) return "png"
        val lower = url.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "jpg"
            lower.endsWith(".webp") -> "webp"
            else -> "png"
        }
    }
}
