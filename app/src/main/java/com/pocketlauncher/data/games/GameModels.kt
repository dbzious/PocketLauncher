package com.pocketlauncher.data.games

import java.text.Normalizer
import java.util.Locale

data class GameDisc(
    val label: String,
    val romUri: String,
    val fileName: String
)

data class GameEntry(
    val id: String,
    val title: String,
    val cleanTitle: String,
    val systemId: String,
    val romUri: String? = null,
    val fileName: String,
    val coverUri: String? = null,
    val backcoverUri: String? = null,
    val screenshotUri: String? = null,
    val marqueeUri: String? = null,
    val fanartUri: String? = null,
    val titlescreenUri: String? = null,
    val physicalMediaUri: String? = null,
    val box3dUri: String? = null,
    val miximageUri: String? = null,
    val videoUri: String? = null,
    val manualUri: String? = null,
    val description: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val genre: String? = null,
    val releaseYear: String? = null,
    val players: String? = null,
    val rating: Float? = null,
    val isFavorite: Boolean = false,
    val lastPlayedMs: Long = 0L,
    val playTimeSeconds: Long = 0L,
    val playCount: Int = 0,
    val romHash: String? = null,
    val raGameId: Int? = null,
    val customEmulatorPackage: String? = null,
    val customRetroArchCore: String? = null,
    val androidComponentName: String? = null,
    val scrapedTitle: String? = null,
    val useFileNameAsTitle: Boolean? = null,
    val manualBeaten: Boolean? = null,
    val discs: List<GameDisc> = emptyList()
) {
    val isMultiDisc: Boolean
        get() = discs.size > 1
    fun isBeaten(raSummary: RetroAchievementsSummary?): Boolean =
        manualBeaten ?: (raSummary?.isBeatenOrCompleted == true)

    fun resolvedCleanTitle(preferMetadataByDefault: Boolean): String =
        GameLibraryUtils.resolveEffectiveTitle(
            systemId = systemId,
            rawTitle = title,
            fileName = fileName,
            scrapedTitle = scrapedTitle,
            useFileNameOverride = useFileNameAsTitle,
            preferMetadataByDefault = preferMetadataByDefault
        )

    val effectiveCoverUri: String?
        get() = coverUri ?: box3dUri ?: miximageUri ?: screenshotUri ?: titlescreenUri ?: fanartUri

    /**
     * Resolves the preferred card/hero artwork URI according to the user's selected artwork style
     * (`AUTO`, `COVERS`, `3DBOXES`, `MIXIMAGES`), along with whether transparent `ContentScale.Fit`
     * rendering is recommended (e.g. for Miximages and 3D Boxes).
     */
    fun resolvePreferredArt(artStyle: String): Pair<String?, Boolean> = when (artStyle.uppercase(Locale.ROOT)) {
        "MIXIMAGES" -> {
            val uri = miximageUri ?: coverUri ?: box3dUri ?: screenshotUri ?: titlescreenUri ?: fanartUri
            uri to (miximageUri != null || (coverUri == null && box3dUri != null))
        }
        "3DBOXES" -> {
            val uri = box3dUri ?: coverUri ?: miximageUri ?: screenshotUri ?: titlescreenUri ?: fanartUri
            uri to (box3dUri != null || (coverUri == null && miximageUri != null))
        }
        "COVERS" -> {
            val uri = coverUri ?: box3dUri ?: miximageUri ?: screenshotUri ?: titlescreenUri ?: fanartUri
            uri to false
        }
        else -> {
            val uri = effectiveCoverUri
            uri to (coverUri == null && (box3dUri != null || miximageUri != null))
        }
    }

    /**
     * Ordered list of all available visual media assets for this game as `(mediaType, uri)`.
     */
    fun availableVisualMedia(): List<Pair<String, String>> = buildList {
        coverUri?.takeIf { it.isNotBlank() }?.let { add(GameHubStorage.MEDIA_COVERS to it) }
        backcoverUri?.takeIf { it.isNotBlank() }?.let { add(GameHubStorage.MEDIA_BACKCOVERS to it) }
        box3dUri?.takeIf { it.isNotBlank() }?.let { add(GameHubStorage.MEDIA_3DBOXES to it) }
        miximageUri?.takeIf { it.isNotBlank() }?.let { add(GameHubStorage.MEDIA_MIXIMAGES to it) }
        screenshotUri?.takeIf { it.isNotBlank() }?.let { add(GameHubStorage.MEDIA_SCREENSHOTS to it) }
        titlescreenUri?.takeIf { it.isNotBlank() }?.let { add(GameHubStorage.MEDIA_TITLESCREENS to it) }
        fanartUri?.takeIf { it.isNotBlank() }?.let { add(GameHubStorage.MEDIA_FANART to it) }
        physicalMediaUri?.takeIf { it.isNotBlank() }?.let { add(GameHubStorage.MEDIA_PHYSICAL to it) }
    }

    val effectiveBackdropUri: String?
        get() = fanartUri ?: screenshotUri ?: titlescreenUri ?: miximageUri ?: coverUri ?: box3dUri
}

data class LocalGameMetadata(
    val baseKey: String,
    val name: String? = null,
    val description: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val genre: String? = null,
    val releaseYear: String? = null,
    val players: String? = null,
    val rating: Float? = null,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val useFileNameAsTitle: Boolean? = null,
    val manualBeaten: Boolean? = null
)

data class GameCollection(
    val id: String,
    val name: String,
    val gameIds: Set<String> = emptySet()
)

data class CustomEmulatorConfig(
    val id: String,
    val displayName: String,
    val packageName: String,
    val activityName: String? = null,
    val action: String = "ACTION_VIEW",
    val extraKey: String? = null,
    val useFilePath: Boolean = true,
    val supportedSystemIds: Set<String> = emptySet()
)

enum class GameHubViewMode {
    CAROUSEL,
    GRID,
    LIST;

    companion object {
        fun fromName(raw: String?): GameHubViewMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CAROUSEL
    }
}

data class SystemMediaIndex(
    val covers: Map<String, String> = emptyMap(),
    val backcovers: Map<String, String> = emptyMap(),
    val screenshots: Map<String, String> = emptyMap(),
    val marquees: Map<String, String> = emptyMap(),
    val fanart: Map<String, String> = emptyMap(),
    val titlescreens: Map<String, String> = emptyMap(),
    val physicalMedia: Map<String, String> = emptyMap(),
    val boxes3d: Map<String, String> = emptyMap(),
    val miximages: Map<String, String> = emptyMap(),
    val videos: Map<String, String> = emptyMap(),
    val manuals: Map<String, String> = emptyMap()
) {
    fun mergeWith(other: SystemMediaIndex): SystemMediaIndex = SystemMediaIndex(
        covers = covers + other.covers,
        backcovers = backcovers + other.backcovers,
        screenshots = screenshots + other.screenshots,
        marquees = marquees + other.marquees,
        fanart = fanart + other.fanart,
        titlescreens = titlescreens + other.titlescreens,
        physicalMedia = physicalMedia + other.physicalMedia,
        boxes3d = boxes3d + other.boxes3d,
        miximages = miximages + other.miximages,
        videos = videos + other.videos,
        manuals = manuals + other.manuals
    )
}

object GameLibraryUtils {
    private val PAREN_BRACKET_REGEX = Regex("""\s*(\([^)]*\)|\[[^\]]*\])""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val YEAR_REGEX = Regex("""(19\d{2}|20\d{2})""")
    private val FOLDER_TOKEN_REGEX = Regex("""[^a-z0-9]""")

    fun normalizeFolderToken(name: String): String =
        name.lowercase(Locale.ROOT).replace(FOLDER_TOKEN_REGEX, "")

    fun resolveSystemForFolder(
        folderName: String,
        customMappings: Map<String, String> = emptyMap()
    ): GameSystem? {
        val directCustom = customMappings[folderName]
        if (directCustom != null) {
            GameSystem.fromId(directCustom)?.let { return it }
        }
        val normalized = normalizeFolderToken(folderName)
        if (normalized.isBlank()) return null
        val normalizedCustom = customMappings.entries.firstOrNull {
            normalizeFolderToken(it.key) == normalized
        }?.value
        if (normalizedCustom != null) {
            GameSystem.fromId(normalizedCustom)?.let { return it }
        }
        val exact = GameSystem.entries.firstOrNull { system ->
            system != GameSystem.ANDROID &&
                (system.esDeFolderName.equals(folderName, ignoreCase = true) ||
                    system.id.equals(folderName, ignoreCase = true))
        }
        if (exact != null) return exact
        return GameSystem.entries.firstOrNull { system ->
            system != GameSystem.ANDROID && normalized in system.folderAliases
        }
    }

    private val ES_MEDIA_SUFFIX_REGEX = Regex(
        """-(image|boxart|box2dfront|cover|3dbox|marquee|wheel|logo|fanart|screenshot|thumb|titlescreen|physicalmedia|miximage|mix|video)$""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Canonicalizes a filename stem for cross-platform (macOS/Android/FAT32) media matching:
     * Unicode NFC normalization + trim + lowercase.
     */
    fun normalizeMediaKey(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val nfc = if (Normalizer.isNormalized(trimmed, Normalizer.Form.NFC)) {
            trimmed
        } else {
            Normalizer.normalize(trimmed, Normalizer.Form.NFC)
        }
        return nfc.lowercase(Locale.ROOT)
    }

    /**
     * Produces index keys for a media file (e.g. `Super Mario World.png`, `Game.sfc.png`,
     * or Skraper-style `Game-image.png`), ordered from most exact to fallback.
     */
    fun mediaKeysForMediaFile(fileName: String): List<String> {
        val base = romBaseName(fileName)
        val primary = normalizeMediaKey(base)
        if (primary.isEmpty()) return emptyList()
        val keys = linkedSetOf(primary)
        // Strip EmulationStation / Skraper suffixes like -image, -boxart, -marquee, etc.
        val withoutSuffix = ES_MEDIA_SUFFIX_REGEX.replace(primary, "").trim()
        if (withoutSuffix.isNotEmpty()) keys.add(withoutSuffix)
        // Double-extension media like "Super Mario World.sfc.png" -> also index "super mario world"
        val innerBase = romBaseName(base)
        if (innerBase != base) {
            val innerKey = normalizeMediaKey(innerBase)
            if (innerKey.isNotEmpty()) keys.add(innerKey)
        }
        return keys.toList()
    }

    /**
     * Produces lookup keys for a ROM file (and optional parent subfolder for multi-disc or
     * per-game directory setups), ordered from most exact to fallback.
     */
    fun mediaKeyCandidatesForRom(fileName: String, parentFolderName: String? = null): List<String> {
        val base = romBaseName(fileName)
        val primary = normalizeMediaKey(base)
        val keys = linkedSetOf<String>()
        if (primary.isNotEmpty()) keys.add(primary)
        // Double-extension ROM like "Super Mario World.sfc.zip" -> also check "super mario world"
        val innerBase = romBaseName(base)
        if (innerBase != base) {
            val innerKey = normalizeMediaKey(innerBase)
            if (innerKey.isNotEmpty()) keys.add(innerKey)
        }
        // Full filename with extension (some ES-DE scrapers keep ROM extension in media name)
        val fullKey = normalizeMediaKey(fileName)
        if (fullKey.isNotEmpty()) keys.add(fullKey)
        // Subfolder-based game fallback (e.g. "Final Fantasy VII/Disc 1.chd" -> "final fantasy vii")
        if (!parentFolderName.isNullOrBlank()) {
            val folderKey = normalizeMediaKey(parentFolderName)
            if (folderKey.isNotEmpty()) keys.add(folderKey)
        }
        return keys.toList()
    }

    private val HTML_ENTITY_REGEX = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);")

    /**
     * Decodes common HTML/XML character entities (including numeric decimal/hex entities and
     * double-escaped `&amp;quot;` from scraped ES-DE gamelists) into plain text.
     */
    fun decodeHtmlEntities(raw: String?): String? {
        if (raw == null || raw.isEmpty() || !raw.contains('&')) return raw
        var current: String = raw
        repeat(2) {
            if (!current.contains('&')) return current
            val decoded = HTML_ENTITY_REGEX.replace(current) { match ->
                val token = match.groupValues[1]
                when {
                    token.startsWith("#x", ignoreCase = true) -> {
                        val cp = token.substring(2).toIntOrNull(16)
                        if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp))
                        else match.value
                    }
                    token.startsWith("#") -> {
                        val cp = token.substring(1).toIntOrNull(10)
                        if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp))
                        else match.value
                    }
                    else -> when (token.lowercase(Locale.ROOT)) {
                        "quot" -> "\""
                        "apos" -> "'"
                        "amp" -> "&"
                        "lt" -> "<"
                        "gt" -> ">"
                        "nbsp" -> " "
                        "ndash" -> "–"
                        "mdash" -> "—"
                        "hellip" -> "…"
                        "lsquo" -> "‘"
                        "rsquo" -> "’"
                        "ldquo" -> "“"
                        "rdquo" -> "”"
                        "copy" -> "©"
                        "reg" -> "®"
                        "trade" -> "™"
                        else -> match.value
                    }
                }
            }
            if (decoded == current) return decoded
            current = decoded
        }
        return current
    }

    data class DiscTagInfo(
        val groupBase: String,
        val discSortKey: Int,
        val discLabel: String
    )

    private val DISC_TAG_PAREN_REGEX = Regex(
        """(?i)\s*[\(\[]\s*(?:disc|disk|cd|side)\s*0*([1-9][0-9]?|[a-d])(?:\s*(?:of|/)\s*\d+)?\s*[\)\]]"""
    )
    private val DISC_TAG_TRAILING_REGEX = Regex(
        """(?i)(?:[\s_\-–—]+)(?:disc|disk|cd|side)\s*0*([1-9][0-9]?|[a-d])(?:\s*(?:of|/)\s*\d+)?\s*$"""
    )

    fun extractDiscInfo(fileName: String): DiscTagInfo? {
        val base = romBaseName(fileName)
        val match = DISC_TAG_PAREN_REGEX.find(base) ?: DISC_TAG_TRAILING_REGEX.find(base) ?: return null
        val token = match.groupValues[1].uppercase(Locale.ROOT)
        val sortKey = token.toIntOrNull() ?: (100 + (token.firstOrNull()?.code ?: 0))
        val stripped = base.removeRange(match.range)
            .replace(Regex("""\s{2,}"""), " ")
            .trim(' ', '-', '_', '–', '—')
        if (stripped.isBlank()) return null
        val label = if (token.toIntOrNull() != null) "Disc $token" else "Side $token"
        return DiscTagInfo(groupBase = stripped, discSortKey = sortKey, discLabel = label)
    }

    /**
     * Groups loose multi-disc ROMs (e.g. `Game (USA) (Disc 1).chd`, `Game (USA) (Disc 2).chd`)
     * within the same system into a single [GameEntry] carrying all discs sorted naturally.
     */
    fun groupMultiDiscEntries(entries: List<GameEntry>): List<GameEntry> {
        if (entries.size < 2) return entries
        val grouped = linkedMapOf<String, MutableList<Pair<GameEntry, DiscTagInfo>>>()
        val ungrouped = mutableListOf<GameEntry>()

        for (entry in entries) {
            if (entry.isMultiDisc || entry.androidComponentName != null) {
                ungrouped += entry
                continue
            }
            val info = extractDiscInfo(entry.fileName)
            if (info == null || entry.romUri.isNullOrBlank()) {
                ungrouped += entry
            } else {
                val key = "${entry.systemId}::${normalizeMediaKey(info.groupBase)}"
                grouped.getOrPut(key) { mutableListOf() }.add(entry to info)
            }
        }

        val result = ArrayList<GameEntry>(entries.size)
        result.addAll(ungrouped)
        for ((_, group) in grouped) {
            if (group.size < 2) {
                result.add(group[0].first)
                continue
            }
            val sorted = group.sortedWith(compareBy<Pair<GameEntry, DiscTagInfo>>({ it.second.discSortKey }, { it.first.fileName.lowercase(Locale.ROOT) }))
            val primary = sorted.first().first
            val primaryInfo = sorted.first().second
            val discs = sorted.mapNotNull { (e, info) ->
                val uri = e.romUri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                GameDisc(label = info.discLabel, romUri = uri, fileName = e.fileName)
            }
            val cleanGroupTitle = if (!primary.scrapedTitle.isNullOrBlank() && primary.useFileNameAsTitle != true) {
                primary.cleanTitle
            } else {
                cleanRomTitle(primaryInfo.groupBase)
            }
            result.add(
                primary.copy(
                    title = primaryInfo.groupBase,
                    cleanTitle = cleanGroupTitle,
                    coverUri = sorted.firstNotNullOfOrNull { it.first.coverUri },
                    backcoverUri = sorted.firstNotNullOfOrNull { it.first.backcoverUri },
                    screenshotUri = sorted.firstNotNullOfOrNull { it.first.screenshotUri },
                    marqueeUri = sorted.firstNotNullOfOrNull { it.first.marqueeUri },
                    fanartUri = sorted.firstNotNullOfOrNull { it.first.fanartUri },
                    titlescreenUri = sorted.firstNotNullOfOrNull { it.first.titlescreenUri },
                    physicalMediaUri = sorted.firstNotNullOfOrNull { it.first.physicalMediaUri },
                    box3dUri = sorted.firstNotNullOfOrNull { it.first.box3dUri },
                    miximageUri = sorted.firstNotNullOfOrNull { it.first.miximageUri },
                    videoUri = sorted.firstNotNullOfOrNull { it.first.videoUri },
                    manualUri = sorted.firstNotNullOfOrNull { it.first.manualUri },
                    description = sorted.firstNotNullOfOrNull { it.first.description },
                    developer = sorted.firstNotNullOfOrNull { it.first.developer },
                    publisher = sorted.firstNotNullOfOrNull { it.first.publisher },
                    genre = sorted.firstNotNullOfOrNull { it.first.genre },
                    releaseYear = sorted.firstNotNullOfOrNull { it.first.releaseYear },
                    players = sorted.firstNotNullOfOrNull { it.first.players },
                    rating = sorted.firstNotNullOfOrNull { it.first.rating },
                    isFavorite = sorted.any { it.first.isFavorite },
                    lastPlayedMs = sorted.maxOf { it.first.lastPlayedMs },
                    playTimeSeconds = sorted.sumOf { it.first.playTimeSeconds },
                    playCount = sorted.sumOf { it.first.playCount },
                    discs = discs
                )
            )
        }
        return result
    }

    fun resolveMediaUri(mediaMap: Map<String, String>, candidates: List<String>): String? {
        if (mediaMap.isEmpty()) return null
        for (key in candidates) {
            mediaMap[key]?.let { return it }
        }
        return null
    }

    /**
     * Returns all candidate ES-DE system folder names from [availableDirNames] that match
     * [romFolderName] or [system], ordered from lowest to highest priority so merging them
     * lets the exact ROM folder match win any key collisions while never missing media stored
     * under a canonical or alias ES-DE folder name.
     */
    fun matchingEsDeSystemDirsOrdered(
        availableDirNames: List<String>,
        system: GameSystem,
        romFolderName: String
    ): List<String> {
        val aliasMatches = mutableListOf<String>()
        val idMatches = mutableListOf<String>()
        val esDeMatches = mutableListOf<String>()
        val romFolderMatches = mutableListOf<String>()
        for (name in availableDirNames) {
            when {
                name.equals(romFolderName, ignoreCase = true) -> romFolderMatches.add(name)
                name.equals(system.esDeFolderName, ignoreCase = true) -> esDeMatches.add(name)
                name.equals(system.id, ignoreCase = true) -> idMatches.add(name)
                normalizeFolderToken(name) in system.folderAliases -> aliasMatches.add(name)
            }
        }
        return (aliasMatches + idMatches + esDeMatches + romFolderMatches).distinct()
    }

    fun romBaseName(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        return if (dot > 0) fileName.substring(0, dot) else fileName
    }

    /**
     * Storage/metadata base key for a game. For Android games `fileName` is the package name
     * (e.g. `com.mojang.minecraftpe`), so we must not strip after the last dot.
     */
    fun mediaBaseName(systemId: String, fileName: String): String =
        if (systemId == GameSystem.ANDROID.id) fileName else romBaseName(fileName)

    fun fileExtension(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        return if (dot > 0 && dot < fileName.lastIndex) {
            fileName.substring(dot + 1).lowercase(Locale.ROOT)
        } else ""
    }

    fun cleanRomTitle(fileName: String): String {
        val base = romBaseName(fileName)
        val stripped = PAREN_BRACKET_REGEX.replace(base, " ").trim()
        val spaced = if (' ' !in stripped && '_' in stripped) {
            stripped.replace('_', ' ')
        } else {
            stripped
        }
        return MULTI_SPACE_REGEX.replace(spaced, " ").trim().ifBlank { base }
    }

    /**
     * Resolves the displayed game title according to the global default and per-game override:
     * - [useFileNameOverride] == `true`: always ROM/file base name (or app label on Android).
     * - [useFileNameOverride] == `false`: always metadata/scraped title (falling back to cleaned ROM title).
     * - [useFileNameOverride] == `null`: follows [preferMetadataByDefault].
     */
    fun resolveEffectiveTitle(
        systemId: String,
        rawTitle: String,
        fileName: String,
        scrapedTitle: String?,
        useFileNameOverride: Boolean?,
        preferMetadataByDefault: Boolean
    ): String {
        val useFileName = useFileNameOverride ?: !preferMetadataByDefault
        return if (systemId == GameSystem.ANDROID.id) {
            if (useFileName) rawTitle else (scrapedTitle?.takeIf { it.isNotBlank() } ?: rawTitle)
        } else if (useFileName) {
            romBaseName(fileName)
        } else {
            scrapedTitle?.takeIf { it.isNotBlank() } ?: cleanRomTitle(fileName)
        }
    }

    fun isHiddenOrBiosPath(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        return lower.startsWith(".") || lower == "bios" || lower == "system" || lower == "saves" || lower == "states"
    }

    fun extractYear(rawDate: String?): String? {
        if (rawDate.isNullOrBlank()) return null
        return YEAR_REGEX.find(rawDate.trim())?.groupValues?.getOrNull(1)
    }

    fun normalizeRating(raw: Float?): Float? {
        if (raw == null || raw.isNaN() || raw <= 0f) return null
        return when {
            raw <= 1f -> raw.coerceIn(0f, 1f)
            raw <= 5f -> (raw / 5f).coerceIn(0f, 1f)
            raw <= 20f -> (raw / 20f).coerceIn(0f, 1f)
            else -> (raw / 100f).coerceIn(0f, 1f)
        }
    }

    fun formatPlayTime(seconds: Long): String {
        if (seconds <= 0L) return "0m"
        if (seconds < 60L) return "< 1m"
        val totalMinutes = seconds / 60L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours == 0L -> "${minutes}m"
            minutes == 0L -> "${hours}h"
            else -> "${hours}h ${minutes}m"
        }
    }

    fun sortGamesAlphabetically(games: List<GameEntry>, favoritesFirst: Boolean): List<GameEntry> {
        return if (favoritesFirst) {
            games.sortedWith(
                compareByDescending<GameEntry> { it.isFavorite }
                    .thenBy { it.cleanTitle.lowercase(Locale.ROOT) }
            )
        } else {
            games.sortedBy { it.cleanTitle.lowercase(Locale.ROOT) }
        }
    }

    fun collectSlideshowUris(
        games: List<GameEntry>,
        maxItems: Int = 24,
        featuredGameId: String? = null
    ): List<String> {
        val shotsAndFanart = linkedSetOf<String>()
        if (!featuredGameId.isNullOrBlank()) {
            val featured = games.firstOrNull { it.id == featuredGameId }
            val featuredPrimary = featured?.fanartUri?.takeIf { it.isNotBlank() }
                ?: featured?.screenshotUri?.takeIf { it.isNotBlank() }
                ?: featured?.coverUri?.takeIf { it.isNotBlank() }
            if (featuredPrimary != null) {
                shotsAndFanart += featuredPrimary
            }
        }
        for (g in games) {
            g.screenshotUri?.takeIf { it.isNotBlank() }?.let { shotsAndFanart += it }
            g.fanartUri?.takeIf { it.isNotBlank() }?.let { shotsAndFanart += it }
            if (shotsAndFanart.size >= maxItems) break
        }
        if (shotsAndFanart.isNotEmpty()) return shotsAndFanart.toList()
        val covers = linkedSetOf<String>()
        for (g in games) {
            g.coverUri?.takeIf { it.isNotBlank() }?.let { covers += it }
            if (covers.size >= maxItems) break
        }
        return covers.toList()
    }

    private val CUE_FILE_REGEX = Regex("""(?i)^\s*FILE\s+(?:"([^"]+)"|(\S+))""")
    private val DISC_TAG_REGEX = Regex("""(?i)[\s._-]*[\(\[]?\s*(?:disc|disk|cd|side)\s*(\d+|[a-d])\s*[\)\]]?""")

    fun parseM3uReferencedPaths(m3uContent: String): List<String> {
        val paths = linkedSetOf<String>()
        m3uContent.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim().removePrefix("\uFEFF")
            if (trimmed.isBlank() || trimmed.startsWith("#")) return@forEach
            var normalized = trimmed.replace('\\', '/')
            while (normalized.startsWith("./")) normalized = normalized.removePrefix("./")
            normalized = normalized.trimStart('/')
            if (normalized.isNotBlank()) paths += normalized
        }
        return paths.toList()
    }

    fun parseM3uReferencedFileNames(m3uContent: String): Set<String> {
        val refs = mutableSetOf<String>()
        parseM3uReferencedPaths(m3uContent).forEach { relPath ->
            val baseName = relPath.substringAfterLast('/').trim()
            if (baseName.isNotBlank()) refs += baseName.lowercase(Locale.ROOT)
        }
        return refs
    }

    fun parseCueReferencedFileNames(cueContent: String): Set<String> {
        val refs = mutableSetOf<String>()
        cueContent.lineSequence().forEach { rawLine ->
            val match = CUE_FILE_REGEX.find(rawLine) ?: return@forEach
            val rawTarget = match.groupValues[1].ifBlank { match.groupValues[2] }.trim()
            val baseName = rawTarget.substringAfterLast('/').substringAfterLast('\\').trim()
            if (baseName.isNotBlank()) refs += baseName.lowercase(Locale.ROOT)
        }
        return refs
    }

    internal data class DiscDescriptor(val groupKey: String, val discOrder: Int)

    internal fun extractDiscDescriptor(fileName: String): DiscDescriptor? {
        val base = romBaseName(fileName)
        val match = DISC_TAG_REGEX.find(base) ?: return null
        val token = match.groupValues[1].lowercase(Locale.ROOT)
        val order = token.toIntOrNull() ?: when (token) {
            "a" -> 1
            "b" -> 2
            "c" -> 3
            "d" -> 4
            else -> return null
        }
        val stripped = (base.removeRange(match.range))
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .lowercase(Locale.ROOT)
        if (stripped.isBlank()) return null
        return DiscDescriptor(groupKey = stripped, discOrder = order)
    }

    /**
     * Filters ROM filenames inside a directory:
     * 1. Keeps .m3u playlists while hiding ONLY the disc files referenced inside them
     *    (never hiding unrelated single-disc games in the same directory).
     * 2. Hides binary/track files referenced by .cue sheets in the same directory.
     * 3. Collapses multi-disc files (e.g., "(Disc 1)", "(Disc 2)") when no .m3u covers them,
     *    showing only the lowest disc number per game.
     */
    fun filterDirectoryRomFileNames(
        fileNames: List<String>,
        validExtensions: Set<String>,
        m3uReferencedNames: Set<String> = emptySet(),
        cueReferencedNames: Set<String> = emptySet(),
        collapseMultiDisc: Boolean = true
    ): List<String> {
        val normalizedHidden = (m3uReferencedNames + cueReferencedNames)
            .mapTo(mutableSetOf()) { it.lowercase(Locale.ROOT) }
        val candidates = fileNames.filter { name ->
            val ext = fileExtension(name)
            val isM3u = ext == "m3u"
            if (!isM3u && ext !in validExtensions) return@filter false
            isM3u || name.lowercase(Locale.ROOT) !in normalizedHidden
        }
        val m3uStems = candidates
            .filter { fileExtension(it) == "m3u" }
            .mapTo(mutableSetOf()) { romBaseName(it).lowercase(Locale.ROOT) }

        val discGroups = mutableMapOf<String, MutableList<Pair<String, Int>>>()
        for (name in candidates) {
            if (fileExtension(name) == "m3u") continue
            val desc = extractDiscDescriptor(name) ?: continue
            discGroups.getOrPut(desc.groupKey) { mutableListOf() }.add(name to desc.discOrder)
        }
        val primaryDiscWinners = discGroups.mapValues { (_, list) ->
            list.minByOrNull { it.second }?.first
        }

        return candidates.filter { name ->
            if (fileExtension(name) == "m3u") return@filter true
            val desc = extractDiscDescriptor(name) ?: return@filter true
            if (desc.groupKey in m3uStems) return@filter false
            if (!collapseMultiDisc) return@filter true
            val group = discGroups[desc.groupKey]
            if (group != null && group.size > 1) {
                primaryDiscWinners[desc.groupKey] == name
            } else {
                true
            }
        }
    }
}
