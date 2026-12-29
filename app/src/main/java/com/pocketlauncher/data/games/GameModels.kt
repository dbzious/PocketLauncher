package com.pocketlauncher.data.games

import java.util.Locale

enum class ConsoleFamily(val sortOrder: Int) {
    NINTENDO(0),
    SONY(1),
    SEGA(2),
    MICROSOFT(3),
    ATARI(4),
    NEC(5),
    SNK(6),
    OTHER(7)
}

enum class GameSystem(
    val id: String,
    val shortCode: String,
    val displayName: String,
    val esDeFolderName: String,
    val folderAliases: Set<String>,
    val validExtensions: Set<String>,
    val screenScraperSystemId: Int? = null,
    val libretroSystemName: String? = null,
    val raConsoleId: Int? = null,
    val tgdbPlatformId: Int? = null,
    val family: ConsoleFamily = ConsoleFamily.OTHER
) {
    NES(
        id = "nes",
        shortCode = "NES",
        displayName = "NES",
        esDeFolderName = "nes",
        folderAliases = setOf("nes", "famicom", "fc", "nintendones", "nintendoentertainmentsystem"),
        validExtensions = setOf("nes", "unf", "unif", "fds", "zip", "7z"),
        screenScraperSystemId = 3,
        libretroSystemName = "Nintendo - Nintendo Entertainment System",
        raConsoleId = 7,
        tgdbPlatformId = 7,
        family = ConsoleFamily.NINTENDO
    ),
    SNES(
        id = "snes",
        shortCode = "SNES",
        displayName = "SNES",
        esDeFolderName = "snes",
        folderAliases = setOf("snes", "sfc", "superfamicom", "supernintendo", "nintendosnes", "snesna"),
        validExtensions = setOf("sfc", "smc", "fig", "swc", "bs", "zip", "7z"),
        screenScraperSystemId = 4,
        libretroSystemName = "Nintendo - Super Nintendo Entertainment System",
        raConsoleId = 3,
        tgdbPlatformId = 6,
        family = ConsoleFamily.NINTENDO
    ),
    N64(
        id = "n64",
        shortCode = "N64",
        displayName = "Nintendo 64",
        esDeFolderName = "n64",
        folderAliases = setOf("n64", "nintendo64", "n64dd"),
        validExtensions = setOf("z64", "n64", "v64", "ndd", "zip", "7z"),
        screenScraperSystemId = 14,
        libretroSystemName = "Nintendo - Nintendo 64",
        raConsoleId = 2,
        tgdbPlatformId = 3,
        family = ConsoleFamily.NINTENDO
    ),
    GAMECUBE(
        id = "gc",
        shortCode = "GC",
        displayName = "GameCube",
        esDeFolderName = "gc",
        folderAliases = setOf("gc", "gamecube", "ngc", "nintendogamecube"),
        validExtensions = setOf("iso", "rvz", "gcz", "ciso", "gcm", "dol", "m3u"),
        screenScraperSystemId = 13,
        libretroSystemName = "Nintendo - GameCube",
        raConsoleId = 16,
        tgdbPlatformId = 2,
        family = ConsoleFamily.NINTENDO
    ),
    WII(
        id = "wii",
        shortCode = "Wii",
        displayName = "Wii",
        esDeFolderName = "wii",
        folderAliases = setOf("wii", "nintendowii"),
        validExtensions = setOf("iso", "rvz", "wbfs", "gcz", "ciso", "wia", "wad"),
        screenScraperSystemId = 16,
        libretroSystemName = "Nintendo - Wii",
        raConsoleId = 19,
        tgdbPlatformId = 9,
        family = ConsoleFamily.NINTENDO
    ),
    WIIU(
        id = "wiiu",
        shortCode = "WiiU",
        displayName = "Wii U",
        esDeFolderName = "wiiu",
        folderAliases = setOf("wiiu", "nintendowiiu"),
        validExtensions = setOf("wua", "wud", "wux", "rpx", "wuhb"),
        screenScraperSystemId = 18,
        libretroSystemName = "Nintendo - Wii U",
        raConsoleId = null,
        tgdbPlatformId = 38,
        family = ConsoleFamily.NINTENDO
    ),
    GB(
        id = "gb",
        shortCode = "GB",
        displayName = "Game Boy",
        esDeFolderName = "gb",
        folderAliases = setOf("gb", "gameboy", "nintendogameboy"),
        validExtensions = setOf("gb", "sgb", "zip", "7z"),
        screenScraperSystemId = 9,
        libretroSystemName = "Nintendo - Game Boy",
        raConsoleId = 4,
        tgdbPlatformId = 4,
        family = ConsoleFamily.NINTENDO
    ),
    GBC(
        id = "gbc",
        shortCode = "GBC",
        displayName = "Game Boy Color",
        esDeFolderName = "gbc",
        folderAliases = setOf("gbc", "gameboycolor", "nintendogameboycolor"),
        validExtensions = setOf("gbc", "gb", "zip", "7z"),
        screenScraperSystemId = 10,
        libretroSystemName = "Nintendo - Game Boy Color",
        raConsoleId = 6,
        tgdbPlatformId = 41,
        family = ConsoleFamily.NINTENDO
    ),
    GBA(
        id = "gba",
        shortCode = "GBA",
        displayName = "Game Boy Advance",
        esDeFolderName = "gba",
        folderAliases = setOf("gba", "gameboyadvance", "nintendogameboyadvance"),
        validExtensions = setOf("gba", "agb", "zip", "7z"),
        screenScraperSystemId = 12,
        libretroSystemName = "Nintendo - Game Boy Advance",
        raConsoleId = 5,
        tgdbPlatformId = 5,
        family = ConsoleFamily.NINTENDO
    ),
    NDS(
        id = "nds",
        shortCode = "NDS",
        displayName = "Nintendo DS",
        esDeFolderName = "nds",
        folderAliases = setOf("nds", "ds", "nintendods"),
        validExtensions = setOf("nds", "dsi", "ids", "zip", "7z"),
        screenScraperSystemId = 15,
        libretroSystemName = "Nintendo - Nintendo DS",
        raConsoleId = 18,
        tgdbPlatformId = 8,
        family = ConsoleFamily.NINTENDO
    ),
    N3DS(
        id = "n3ds",
        shortCode = "3DS",
        displayName = "Nintendo 3DS",
        esDeFolderName = "n3ds",
        folderAliases = setOf("n3ds", "3ds", "nintendo3ds"),
        validExtensions = setOf("3ds", "cci", "cia", "cxi", "app", "zip", "7z"),
        screenScraperSystemId = 17,
        libretroSystemName = "Nintendo - Nintendo 3DS",
        raConsoleId = 62,
        tgdbPlatformId = 4912,
        family = ConsoleFamily.NINTENDO
    ),
    SWITCH(
        id = "switch",
        shortCode = "NSW",
        displayName = "Nintendo Switch",
        esDeFolderName = "switch",
        folderAliases = setOf("switch", "ns", "nsw", "nintendoswitch"),
        validExtensions = setOf("nsp", "xci", "nca", "nro"),
        screenScraperSystemId = 225,
        libretroSystemName = "Nintendo - Switch",
        raConsoleId = null,
        tgdbPlatformId = 4971,
        family = ConsoleFamily.NINTENDO
    ),
    PSX(
        id = "psx",
        shortCode = "PS1",
        displayName = "PlayStation",
        esDeFolderName = "psx",
        folderAliases = setOf("psx", "ps1", "psone", "playstation", "playstation1", "sonyplaystation"),
        validExtensions = setOf("chd", "cue", "bin", "iso", "pbp", "cso", "m3u"),
        screenScraperSystemId = 57,
        libretroSystemName = "Sony - PlayStation",
        raConsoleId = 12,
        tgdbPlatformId = 10,
        family = ConsoleFamily.SONY
    ),
    PS2(
        id = "ps2",
        shortCode = "PS2",
        displayName = "PlayStation 2",
        esDeFolderName = "ps2",
        folderAliases = setOf("ps2", "playstation2", "sonyplaystation2"),
        validExtensions = setOf("iso", "chd", "cso", "gz", "bin", "m3u"),
        screenScraperSystemId = 58,
        libretroSystemName = "Sony - PlayStation 2",
        raConsoleId = 21,
        tgdbPlatformId = 11,
        family = ConsoleFamily.SONY
    ),
    PSP(
        id = "psp",
        shortCode = "PSP",
        displayName = "PSP",
        esDeFolderName = "psp",
        folderAliases = setOf("psp", "playstationportable", "sonypsp"),
        validExtensions = setOf("iso", "cso", "chd", "pbp"),
        screenScraperSystemId = 61,
        libretroSystemName = "Sony - PlayStation Portable",
        raConsoleId = 41,
        tgdbPlatformId = 13,
        family = ConsoleFamily.SONY
    ),
    PSVITA(
        id = "psvita",
        shortCode = "VITA",
        displayName = "PS Vita",
        esDeFolderName = "psvita",
        folderAliases = setOf("psvita", "vita", "playstationvita", "sonypsvita"),
        validExtensions = setOf("vpk", "zip", "psvita"),
        screenScraperSystemId = 62,
        libretroSystemName = "Sony - PlayStation Vita",
        raConsoleId = null,
        tgdbPlatformId = 39,
        family = ConsoleFamily.SONY
    ),
    MASTERSYSTEM(
        id = "mastersystem",
        shortCode = "SMS",
        displayName = "Master System",
        esDeFolderName = "mastersystem",
        folderAliases = setOf("mastersystem", "sms", "segamastersystem", "markiii"),
        validExtensions = setOf("sms", "sg", "zip", "7z"),
        screenScraperSystemId = 2,
        libretroSystemName = "Sega - Master System - Mark III",
        raConsoleId = 11,
        tgdbPlatformId = 35,
        family = ConsoleFamily.SEGA
    ),
    GAMEGEAR(
        id = "gamegear",
        shortCode = "GG",
        displayName = "Game Gear",
        esDeFolderName = "gamegear",
        folderAliases = setOf("gamegear", "gg", "segagamegear"),
        validExtensions = setOf("gg", "zip", "7z"),
        screenScraperSystemId = 21,
        libretroSystemName = "Sega - Game Gear",
        raConsoleId = 15,
        tgdbPlatformId = 20,
        family = ConsoleFamily.SEGA
    ),
    MEGADRIVE(
        id = "megadrive",
        shortCode = "MD",
        displayName = "Mega Drive / Genesis",
        esDeFolderName = "megadrive",
        folderAliases = setOf("megadrive", "genesis", "md", "segagenesis", "segamegadrive"),
        validExtensions = setOf("md", "gen", "smd", "bin", "zip", "7z"),
        screenScraperSystemId = 1,
        libretroSystemName = "Sega - Mega Drive - Genesis",
        raConsoleId = 1,
        tgdbPlatformId = 18,
        family = ConsoleFamily.SEGA
    ),
    SEGACD(
        id = "segacd",
        shortCode = "SCD",
        displayName = "Sega CD",
        esDeFolderName = "segacd",
        folderAliases = setOf("segacd", "megacd", "scd", "mcd"),
        validExtensions = setOf("chd", "cue", "iso", "bin", "m3u"),
        screenScraperSystemId = 20,
        libretroSystemName = "Sega - Mega-CD - Sega CD",
        raConsoleId = 9,
        tgdbPlatformId = 21,
        family = ConsoleFamily.SEGA
    ),
    SATURN(
        id = "saturn",
        shortCode = "SAT",
        displayName = "Sega Saturn",
        esDeFolderName = "saturn",
        folderAliases = setOf("saturn", "segasaturn", "ss"),
        validExtensions = setOf("chd", "cue", "iso", "bin", "mds", "m3u"),
        screenScraperSystemId = 22,
        libretroSystemName = "Sega - Saturn",
        raConsoleId = 39,
        tgdbPlatformId = 17,
        family = ConsoleFamily.SEGA
    ),
    DREAMCAST(
        id = "dreamcast",
        shortCode = "DC",
        displayName = "Dreamcast",
        esDeFolderName = "dreamcast",
        folderAliases = setOf("dreamcast", "dc", "segadreamcast"),
        validExtensions = setOf("chd", "cdi", "gdi", "cue", "m3u"),
        screenScraperSystemId = 23,
        libretroSystemName = "Sega - Dreamcast",
        raConsoleId = 40,
        tgdbPlatformId = 16,
        family = ConsoleFamily.SEGA
    ),
    PCENGINE(
        id = "pcengine",
        shortCode = "PCE",
        displayName = "PC Engine / TG-16",
        esDeFolderName = "pcengine",
        folderAliases = setOf("pcengine", "pce", "tg16", "turbografx16", "turbografx", "pcenginecd", "pcecd"),
        validExtensions = setOf("pce", "chd", "cue", "ccd", "sgx", "zip", "7z", "m3u"),
        screenScraperSystemId = 31,
        libretroSystemName = "NEC - PC Engine - TurboGrafx 16",
        raConsoleId = 8,
        tgdbPlatformId = 34,
        family = ConsoleFamily.NEC
    ),
    NEOGEO(
        id = "neogeo",
        shortCode = "NEO",
        displayName = "Neo Geo",
        esDeFolderName = "neogeo",
        folderAliases = setOf("neogeo", "neogeoaes", "neogeomvs", "neogeocd"),
        validExtensions = setOf("zip", "7z", "chd", "cue", "neo"),
        screenScraperSystemId = 142,
        libretroSystemName = "SNK - Neo Geo",
        raConsoleId = 27,
        tgdbPlatformId = 24,
        family = ConsoleFamily.SNK
    ),
    NGP(
        id = "ngp",
        shortCode = "NGP",
        displayName = "Neo Geo Pocket",
        esDeFolderName = "ngpc",
        folderAliases = setOf("ngp", "ngpc", "neogeopocket", "neogeopocketcolor"),
        validExtensions = setOf("ngp", "ngc", "zip", "7z"),
        screenScraperSystemId = 82,
        libretroSystemName = "SNK - Neo Geo Pocket Color",
        raConsoleId = 14,
        tgdbPlatformId = 4923,
        family = ConsoleFamily.SNK
    ),
    ATARI2600(
        id = "atari2600",
        shortCode = "2600",
        displayName = "Atari 2600",
        esDeFolderName = "atari2600",
        folderAliases = setOf("atari2600", "a2600", "vcs", "atari"),
        validExtensions = setOf("a26", "bin", "rom", "zip", "7z"),
        screenScraperSystemId = 26,
        libretroSystemName = "Atari - 2600",
        raConsoleId = 25,
        tgdbPlatformId = 22,
        family = ConsoleFamily.ATARI
    ),
    WONDERSWAN(
        id = "wonderswan",
        shortCode = "WS",
        displayName = "WonderSwan",
        esDeFolderName = "wonderswancolor",
        folderAliases = setOf("wonderswan", "wonderswancolor", "ws", "wsc"),
        validExtensions = setOf("ws", "wsc", "zip", "7z"),
        screenScraperSystemId = 46,
        libretroSystemName = "Bandai - WonderSwan Color",
        raConsoleId = 53,
        tgdbPlatformId = 4926,
        family = ConsoleFamily.OTHER
    ),
    PICO8(
        id = "pico8",
        shortCode = "P8",
        displayName = "PICO-8",
        esDeFolderName = "pico8",
        folderAliases = setOf("pico8", "pico-8"),
        validExtensions = setOf("p8", "png", "zip"),
        screenScraperSystemId = 234,
        libretroSystemName = null,
        raConsoleId = null,
        tgdbPlatformId = 4958,
        family = ConsoleFamily.OTHER
    ),
    SCUMMVM(
        id = "scummvm",
        shortCode = "SCUM",
        displayName = "ScummVM",
        esDeFolderName = "scummvm",
        folderAliases = setOf("scummvm", "scumm"),
        validExtensions = setOf("scummvm", "svm"),
        screenScraperSystemId = 123,
        libretroSystemName = "ScummVM",
        raConsoleId = null,
        tgdbPlatformId = 4955,
        family = ConsoleFamily.OTHER
    ),
    WINDOWS(
        id = "windows",
        shortCode = "PC",
        displayName = "PC / Windows",
        esDeFolderName = "windows",
        folderAliases = setOf("windows", "pc", "winlator", "dos", "msdos"),
        validExtensions = setOf("exe", "lnk", "desktop", "bat", "sh", "dosz", "zip"),
        screenScraperSystemId = 135,
        libretroSystemName = null,
        raConsoleId = null,
        tgdbPlatformId = 1,
        family = ConsoleFamily.MICROSOFT
    ),
    ARCADE(
        id = "arcade",
        shortCode = "ARC",
        displayName = "Arcade",
        esDeFolderName = "arcade",
        folderAliases = setOf("arcade", "fbneo", "fba", "mame", "cps1", "cps2", "cps3"),
        validExtensions = setOf("zip", "7z", "chd"),
        screenScraperSystemId = 75,
        libretroSystemName = "FBNeo - Arcade Games",
        raConsoleId = 27,
        tgdbPlatformId = 23
    ),
    ANDROID(
        id = "android",
        shortCode = "AND",
        displayName = "Android Games",
        esDeFolderName = "android",
        folderAliases = setOf("android"),
        validExtensions = emptySet(),
        screenScraperSystemId = null,
        libretroSystemName = null,
        raConsoleId = null,
        tgdbPlatformId = 4916
    );

    companion object {
        val FAMILY_ALPHA_COMPARATOR: Comparator<GameSystem> =
            compareBy<GameSystem> { if (it == ANDROID) Int.MAX_VALUE else it.family.sortOrder }
                .thenBy { it.displayName.lowercase(Locale.ROOT) }

        fun fromId(id: String): GameSystem? = entries.firstOrNull { it.id == id }
    }
}

data class GameEntry(
    val id: String,
    val title: String,
    val cleanTitle: String,
    val systemId: String,
    val romUri: String? = null,
    val fileName: String,
    val coverUri: String? = null,
    val screenshotUri: String? = null,
    val marqueeUri: String? = null,
    val fanartUri: String? = null,
    val titlescreenUri: String? = null,
    val physicalMediaUri: String? = null,
    val box3dUri: String? = null,
    val miximageUri: String? = null,
    val videoUri: String? = null,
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
    val androidComponentName: String? = null,
    val scrapedTitle: String? = null,
    val useFileNameAsTitle: Boolean = false,
    val manualBeaten: Boolean? = null
) {
    fun isBeaten(raSummary: RetroAchievementsSummary?): Boolean =
        manualBeaten ?: (raSummary?.isBeatenOrCompleted == true)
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
    val useFileNameAsTitle: Boolean = false,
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
    val screenshots: Map<String, String> = emptyMap(),
    val marquees: Map<String, String> = emptyMap(),
    val fanart: Map<String, String> = emptyMap(),
    val titlescreens: Map<String, String> = emptyMap(),
    val physicalMedia: Map<String, String> = emptyMap(),
    val boxes3d: Map<String, String> = emptyMap(),
    val miximages: Map<String, String> = emptyMap(),
    val videos: Map<String, String> = emptyMap()
) {
    fun mergeWith(other: SystemMediaIndex): SystemMediaIndex = SystemMediaIndex(
        covers = covers + other.covers,
        screenshots = screenshots + other.screenshots,
        marquees = marquees + other.marquees,
        fanart = fanart + other.fanart,
        titlescreens = titlescreens + other.titlescreens,
        physicalMedia = physicalMedia + other.physicalMedia,
        boxes3d = boxes3d + other.boxes3d,
        miximages = miximages + other.miximages,
        videos = videos + other.videos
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
        return GameSystem.entries.firstOrNull { system ->
            system != GameSystem.ANDROID && normalized in system.folderAliases
        }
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

    fun parseM3uReferencedFileNames(m3uContent: String): Set<String> {
        val refs = mutableSetOf<String>()
        m3uContent.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim().removePrefix("\uFEFF")
            if (trimmed.isBlank() || trimmed.startsWith("#")) return@forEach
            val baseName = trimmed.substringAfterLast('/').substringAfterLast('\\').trim()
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
        cueReferencedNames: Set<String> = emptySet()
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
            val group = discGroups[desc.groupKey]
            if (group != null && group.size > 1) {
                primaryDiscWinners[desc.groupKey] == name
            } else {
                true
            }
        }
    }
}
