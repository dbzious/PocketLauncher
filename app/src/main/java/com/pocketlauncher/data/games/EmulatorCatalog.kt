package com.pocketlauncher.data.games

import android.app.Activity
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.view.Display
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.LauncherSettings

data class EmulatorDefinition(
    val id: String,
    val displayName: String,
    val packageNames: List<String>,
    val supportedSystems: Set<String>
)

data class InstalledEmulator(
    val definition: EmulatorDefinition,
    val packageName: String,
    val customConfig: CustomEmulatorConfig? = null
)

data class RetroArchCore(
    val label: String,
    val fileName: String
)

data class EmulatorBadgeInfo(
    val label: String,
    val packageName: String?
)

data class DetectedEmulatorIntent(
    val activityName: String?,
    val action: String,
    val supportsDirectRomView: Boolean
)

object EmulatorCatalog {
    val definitions = listOf(
        EmulatorDefinition(
            id = "armsx2",
            displayName = "ARMSX2",
            packageNames = listOf("com.armsx2", "come.nanodata.armsx2"),
            supportedSystems = setOf("ps2")
        ),
        EmulatorDefinition(
            id = "armsx3",
            displayName = "ARMSX3",
            packageNames = listOf("com.armsx3"),
            supportedSystems = setOf("ps3")
        ),
        EmulatorDefinition(
            id = "nethersx2",
            displayName = "NetherSX2 / AetherSX2",
            packageNames = listOf("xyz.aethersx2.android"),
            supportedSystems = setOf("ps2")
        ),
        EmulatorDefinition(
            id = "dolphin",
            displayName = "Dolphin Emulator",
            packageNames = listOf("org.dolphinemu.dolphinemu", "org.dolphinemu.mmjr", "org.dolphinemu.mmjr2"),
            supportedSystems = setOf("gc", "wii", "triforce")
        ),
        EmulatorDefinition(
            id = "cemu",
            displayName = "Cemu",
            packageNames = listOf("info.cemu.cemu", "info.cemu.cemu.debug"),
            supportedSystems = setOf("wiiu")
        ),
        EmulatorDefinition(
            id = "duckstation",
            displayName = "DuckStation",
            packageNames = listOf("com.github.stenzek.duckstation"),
            supportedSystems = setOf("psx")
        ),
        EmulatorDefinition(
            id = "ppsspp",
            displayName = "PPSSPP",
            packageNames = listOf("org.ppsspp.ppssppgold", "org.ppsspp.ppsspp"),
            supportedSystems = setOf("psp")
        ),
        EmulatorDefinition(
            id = "vita3k",
            displayName = "Vita3K",
            packageNames = listOf("org.vita3k.emulator", "org.vita3k.emulator.ikhoeyZX"),
            supportedSystems = setOf("psvita")
        ),
        EmulatorDefinition(
            id = "melonds",
            displayName = "melonDS",
            packageNames = listOf("me.magnum.melondualds", "me.magnum.melonds"),
            supportedSystems = setOf("nds")
        ),
        EmulatorDefinition(
            id = "drastic",
            displayName = "DraStic",
            packageNames = listOf("com.dsemu.drastic"),
            supportedSystems = setOf("nds")
        ),
        EmulatorDefinition(
            id = "azahar",
            displayName = "Azahar / Citra",
            packageNames = listOf("io.github.rfandango.azahar", "org.azahar_emu.azahar", "io.github.lime3ds.android", "org.citra.citra_emu"),
            supportedSystems = setOf("n3ds")
        ),
        EmulatorDefinition(
            id = "m64plus",
            displayName = "M64Plus FZ",
            packageNames = listOf("org.mupen64plusae.v3.fzurita.pro", "org.mupen64plusae.v3.fzurita"),
            supportedSystems = setOf("n64", "n64dd")
        ),
        EmulatorDefinition(
            id = "pizzaboy_gba",
            displayName = "Pizza Boy A",
            packageNames = listOf("it.dbtecno.pizzaboygbapro", "it.dbtecno.pizzaboygba"),
            supportedSystems = setOf("gba")
        ),
        EmulatorDefinition(
            id = "pizzaboy_gbc",
            displayName = "Pizza Boy C",
            packageNames = listOf("it.dbtecno.pizzaboypro", "it.dbtecno.pizzaboy"),
            supportedSystems = setOf("gb", "gbc", "sgb")
        ),
        EmulatorDefinition(
            id = "myboy",
            displayName = "My Boy!",
            packageNames = listOf("com.fastemulator.gba", "com.fastemulator.gbafree"),
            supportedSystems = setOf("gba")
        ),
        EmulatorDefinition(
            id = "myoldboy",
            displayName = "My OldBoy!",
            packageNames = listOf("com.fastemulator.gbc", "com.fastemulator.gbcfree"),
            supportedSystems = setOf("gb", "gbc", "sgb")
        ),
        EmulatorDefinition(
            id = "yabasanshiro",
            displayName = "Yaba Sanshiro 2",
            packageNames = listOf("org.devmiyax.yabasanshioro2.pro", "org.devmiyax.yabasanshioro2"),
            supportedSystems = setOf("saturn", "saturnjp")
        ),
        EmulatorDefinition(
            id = "dreamcast",
            displayName = "Redream / Flycast",
            packageNames = listOf("io.recompiled.redream", "com.flycast.emulator"),
            supportedSystems = setOf("dreamcast", "naomi", "naomi2", "naomigd", "atomiswave")
        ),
        EmulatorDefinition(
            id = "switch",
            displayName = "Switch Emulator",
            packageNames = listOf("dev.eden.eden_emulator", "org.sudachi.sudachi_emu", "org.citron.citron_emu", "org.yuzu.yuzu_emu", "org.ryujinx.android"),
            supportedSystems = setOf("switch")
        ),
        EmulatorDefinition(
            id = "scummvm",
            displayName = "ScummVM",
            packageNames = listOf("org.scummvm.scummvm"),
            supportedSystems = setOf("scummvm")
        ),
        EmulatorDefinition(
            id = "droiddeck",
            displayName = "DroidDeck",
            packageNames = listOf("com.droiddeck.launcher"),
            supportedSystems = setOf("steam", "windows", "pc")
        ),
        EmulatorDefinition(
            id = "gamenative",
            displayName = "GameNative",
            packageNames = listOf("app.gamenative", "com.gamenative.app"),
            supportedSystems = setOf("steam", "windows", "pc")
        ),
        EmulatorDefinition(
            id = "gamehub",
            displayName = "GameHub",
            packageNames = listOf("com.xiaoji.egggame", "com.xiaoji.egggame.lite"),
            supportedSystems = setOf("steam", "windows", "pc")
        ),
        EmulatorDefinition(
            id = "winlator",
            displayName = "Winlator",
            packageNames = listOf("com.winlator", "com.winlator.cmod"),
            supportedSystems = setOf("windows", "windows3x", "windows9x", "pc", "dos")
        ),
        EmulatorDefinition(
            id = "hakux",
            displayName = "HakuX",
            packageNames = listOf("com.rfandango.haku_x"),
            supportedSystems = setOf("xbox")
        ),
        EmulatorDefinition(
            id = "xendroid",
            displayName = "Xendroid",
            packageNames = listOf("xendroid.compose"),
            supportedSystems = setOf("xbox360")
        ),
        EmulatorDefinition(
            id = "retroarch",
            displayName = "RetroArch",
            packageNames = listOf("com.retroarch.aarch64", "com.retroarch", "com.retroarch.ra32"),
            supportedSystems = setOf(
                "nes", "famicom", "fds", "snes", "sfc", "snesna", "satellaview", "sufami",
                "n64", "n64dd", "gc", "wii", "gb", "gbc", "sgb", "gba", "nds", "n3ds", "virtualboy", "pokemini", "gameandwatch",
                "psx", "psp",
                "mastersystem", "mark3", "gamegear", "megadrive", "megadrivejp", "genesis", "segacd", "megacd", "megacdjp",
                "sega32x", "sega32xjp", "sega32xna", "sg-1000", "saturn", "saturnjp", "dreamcast", "naomi", "naomi2", "naomigd", "atomiswave", "stv", "model2", "model3", "multivision",
                "pcengine", "pcenginecd", "tg16", "tg-cd", "supergrafx", "pcfx", "pc88", "pc98",
                "neogeo", "neogeocd", "neogeocdjp", "ngp", "ngpc",
                "atari2600", "atari5200", "atari7800", "atari800", "atarixe", "atarijaguar", "atarilynx", "atarist",
                "wonderswan", "wonderswancolor", "3do", "amiga", "amiga600", "amiga1200", "amigacd32", "cdtv",
                "amstradcpc", "gx4000", "arduboy", "c64", "plus4", "vic20", "cdimono1", "chailove", "channelf",
                "colecovision", "intellivision", "odyssey2", "videopac", "vectrex", "megaduck", "supervision",
                "msx", "msx1", "msx2", "msxturbor", "spectravideo", "dos", "pc", "windows3x", "windows9x",
                "doom", "quake", "easyrpg", "pico8", "tic80", "wasm4", "lowresnx", "lutro", "uzebox", "vircon32",
                "scummvm", "ports", "lcdgames", "j2me", "palm", "moto", "to8", "x1", "x68000", "zmachine", "zx81", "zxspectrum",
                "arcade", "consolearcade", "cps", "cps1", "cps2", "cps3", "fba", "fbneo", "mame", "mess"
            )
        )
    )

    fun retroArchCoresForSystem(systemId: String): List<RetroArchCore> = when (systemId) {
        "nes", "famicom", "fds" -> listOf(
            RetroArchCore("FCEUmm", "fceumm_libretro_android.so"),
            RetroArchCore("Mesen", "mesen_libretro_android.so"),
            RetroArchCore("Nestopia UE", "nestopia_libretro_android.so")
        )
        "snes", "sfc", "snesna", "satellaview", "sufami" -> listOf(
            RetroArchCore("Snes9x", "snes9x_libretro_android.so"),
            RetroArchCore("Snes9x Current", "snes9x2010_libretro_android.so"),
            RetroArchCore("bsnes", "bsnes_libretro_android.so")
        )
        "n64", "n64dd" -> listOf(
            RetroArchCore("Mupen64Plus-Next GLES3", "mupen64plus_next_gles3_libretro_android.so"),
            RetroArchCore("ParaLLEl N64", "parallel_n64_libretro_android.so")
        )
        "gc", "wii" -> listOf(
            RetroArchCore("Dolphin", "dolphin_libretro_android.so")
        )
        "gb", "gbc", "sgb" -> listOf(
            RetroArchCore("Gambatte", "gambatte_libretro_android.so"),
            RetroArchCore("SameBoy", "sameboy_libretro_android.so"),
            RetroArchCore("mGBA", "mgba_libretro_android.so")
        )
        "gba" -> listOf(
            RetroArchCore("mGBA", "mgba_libretro_android.so"),
            RetroArchCore("gpSP", "gpsp_libretro_android.so"),
            RetroArchCore("VBA-M", "vbam_libretro_android.so")
        )
        "nds" -> listOf(
            RetroArchCore("melonDS DS", "melondsds_libretro_android.so"),
            RetroArchCore("DeSmuME", "desmume_libretro_android.so")
        )
        "n3ds" -> listOf(
            RetroArchCore("Citra", "citra_libretro_android.so")
        )
        "virtualboy" -> listOf(
            RetroArchCore("Beetle VB", "mednafen_vb_libretro_android.so")
        )
        "pokemini" -> listOf(
            RetroArchCore("PokeMini", "pokemini_libretro_android.so")
        )
        "gameandwatch", "lcdgames" -> listOf(
            RetroArchCore("GW", "gw_libretro_android.so"),
            RetroArchCore("MAME MESS", "mamemess_libretro_android.so")
        )
        "psx" -> listOf(
            RetroArchCore("SwanStation", "swanstation_libretro_android.so"),
            RetroArchCore("PCSX ReARMed", "pcsx_rearmed_libretro_android.so"),
            RetroArchCore("Beetle PSX HW", "mednafen_psx_hw_libretro_android.so")
        )
        "psp" -> listOf(
            RetroArchCore("PPSSPP", "ppsspp_libretro_android.so")
        )
        "mastersystem", "mark3", "gamegear", "megadrive", "megadrivejp", "genesis", "segacd", "megacd", "megacdjp", "sg-1000" -> listOf(
            RetroArchCore("Genesis Plus GX", "genesis_plus_gx_libretro_android.so"),
            RetroArchCore("PicoDrive", "picodrive_libretro_android.so")
        )
        "sega32x", "sega32xjp", "sega32xna" -> listOf(
            RetroArchCore("PicoDrive", "picodrive_libretro_android.so")
        )
        "multivision" -> listOf(
            RetroArchCore("Gearsystem", "gearsystem_libretro_android.so")
        )
        "saturn", "saturnjp" -> listOf(
            RetroArchCore("YabaSanshiro", "yabasanshiro_libretro_android.so"),
            RetroArchCore("Beetle Saturn", "mednafen_saturn_libretro_android.so")
        )
        "dreamcast", "naomi", "naomi2", "naomigd", "atomiswave" -> listOf(
            RetroArchCore("Flycast", "flycast_libretro_android.so")
        )
        "pcengine", "pcenginecd", "tg16", "tg-cd" -> listOf(
            RetroArchCore("Beetle PCE Fast", "mednafen_pce_fast_libretro_android.so"),
            RetroArchCore("Beetle PCE", "mednafen_pce_libretro_android.so")
        )
        "supergrafx" -> listOf(
            RetroArchCore("Beetle SuperGrafx", "mednafen_supergrafx_libretro_android.so"),
            RetroArchCore("Beetle PCE", "mednafen_pce_libretro_android.so")
        )
        "pcfx" -> listOf(
            RetroArchCore("Beetle PC-FX", "mednafen_pcfx_libretro_android.so")
        )
        "pc88" -> listOf(RetroArchCore("QUASI88", "quasi88_libretro_android.so"))
        "pc98" -> listOf(RetroArchCore("Neko Project II Kai", "np2kai_libretro_android.so"))
        "neogeo" -> listOf(
            RetroArchCore("FinalBurn Neo", "fbneo_libretro_android.so"),
            RetroArchCore("Geolith", "geolith_libretro_android.so"),
            RetroArchCore("NeoCD", "neocd_libretro_android.so")
        )
        "neogeocd", "neogeocdjp" -> listOf(
            RetroArchCore("NeoCD", "neocd_libretro_android.so")
        )
        "ngp", "ngpc" -> listOf(
            RetroArchCore("Beetle NeoPop", "mednafen_ngp_libretro_android.so"),
            RetroArchCore("RACE", "race_libretro_android.so")
        )
        "atari2600" -> listOf(RetroArchCore("Stella", "stella_libretro_android.so"))
        "atari5200" -> listOf(RetroArchCore("a5200", "a5200_libretro_android.so"))
        "atari7800" -> listOf(RetroArchCore("ProSystem", "prosystem_libretro_android.so"))
        "atari800", "atarixe" -> listOf(RetroArchCore("Atari800", "atari800_libretro_android.so"))
        "atarijaguar" -> listOf(RetroArchCore("Virtual Jaguar", "virtualjaguar_libretro_android.so"))
        "atarilynx" -> listOf(
            RetroArchCore("Beetle Lynx", "mednafen_lynx_libretro_android.so"),
            RetroArchCore("Handy", "handy_libretro_android.so")
        )
        "atarist" -> listOf(RetroArchCore("Hatari", "hatari_libretro_android.so"))
        "wonderswan", "wonderswancolor" -> listOf(
            RetroArchCore("Beetle Cygne", "mednafen_wswan_libretro_android.so")
        )
        "3do" -> listOf(RetroArchCore("Opera", "opera_libretro_android.so"))
        "amiga", "amiga600", "amiga1200", "amigacd32", "cdtv" -> listOf(
            RetroArchCore("PUAE", "puae_libretro_android.so")
        )
        "amstradcpc", "gx4000" -> listOf(
            RetroArchCore("Caprice32", "cap32_libretro_android.so"),
            RetroArchCore("CrocoDS", "crocods_libretro_android.so")
        )
        "arduboy" -> listOf(RetroArchCore("Arduous", "arduous_libretro_android.so"))
        "c64" -> listOf(RetroArchCore("VICE x64sc", "vice_x64sc_libretro_android.so"))
        "plus4" -> listOf(RetroArchCore("VICE xplus4", "vice_xplus4_libretro_android.so"))
        "vic20" -> listOf(RetroArchCore("VICE xvic", "vice_xvic_libretro_android.so"))
        "cdimono1" -> listOf(RetroArchCore("SAME_CDI", "same_cdi_libretro_android.so"))
        "chailove" -> listOf(RetroArchCore("ChaiLove", "chailove_libretro_android.so"))
        "channelf" -> listOf(RetroArchCore("FreeChaF", "freechaf_libretro_android.so"))
        "colecovision" -> listOf(
            RetroArchCore("blueMSX", "bluemsx_libretro_android.so"),
            RetroArchCore("Gearcoleco", "gearcoleco_libretro_android.so")
        )
        "intellivision" -> listOf(RetroArchCore("FreeIntv", "freeintv_libretro_android.so"))
        "odyssey2", "videopac" -> listOf(RetroArchCore("O2EM", "o2em_libretro_android.so"))
        "vectrex" -> listOf(RetroArchCore("vecx", "vecx_libretro_android.so"))
        "megaduck" -> listOf(RetroArchCore("SameDuck", "sameduck_libretro_android.so"))
        "supervision" -> listOf(RetroArchCore("Potator", "potator_libretro_android.so"))
        "msx", "msx1", "msx2", "msxturbor", "spectravideo" -> listOf(
            RetroArchCore("blueMSX", "bluemsx_libretro_android.so"),
            RetroArchCore("fMSX", "fmsx_libretro_android.so")
        )
        "dos", "pc", "windows3x", "windows9x" -> listOf(
            RetroArchCore("DOSBox Pure", "dosbox_pure_libretro_android.so"),
            RetroArchCore("DOSBox Core", "dosbox_core_libretro_android.so")
        )
        "doom" -> listOf(RetroArchCore("PrBoom", "prboom_libretro_android.so"))
        "quake" -> listOf(RetroArchCore("TyrQuake", "tyrquake_libretro_android.so"))
        "easyrpg" -> listOf(RetroArchCore("EasyRPG", "easyrpg_libretro_android.so"))
        "pico8" -> listOf(
            RetroArchCore("FAKE-08", "fake08_libretro_android.so"),
            RetroArchCore("Retro8", "retro8_libretro_android.so")
        )
        "tic80" -> listOf(RetroArchCore("TIC-80", "tic80_libretro_android.so"))
        "wasm4" -> listOf(RetroArchCore("WASM-4", "wasm4_libretro_android.so"))
        "lowresnx" -> listOf(RetroArchCore("LowRes NX", "lowresnx_libretro_android.so"))
        "lutro" -> listOf(RetroArchCore("Lutro", "lutro_libretro_android.so"))
        "uzebox" -> listOf(RetroArchCore("Uzem", "uzem_libretro_android.so"))
        "vircon32" -> listOf(RetroArchCore("Vircon32", "vircon32_libretro_android.so"))
        "scummvm" -> listOf(RetroArchCore("ScummVM", "scummvm_libretro_android.so"))
        "ports" -> listOf(
            RetroArchCore("ECWolf", "ecwolf_libretro_android.so"),
            RetroArchCore("CannonBall", "cannonball_libretro_android.so")
        )
        "j2me" -> listOf(RetroArchCore("SquirrelJME", "squirreljme_libretro_android.so"))
        "palm" -> listOf(RetroArchCore("Mu", "mu_libretro_android.so"))
        "moto", "to8" -> listOf(RetroArchCore("Theodore", "theodore_libretro_android.so"))
        "x1" -> listOf(RetroArchCore("X Millennium", "x1_libretro_android.so"))
        "x68000" -> listOf(RetroArchCore("PX68k", "px68k_libretro_android.so"))
        "zmachine" -> listOf(RetroArchCore("MojoZork", "mojozork_libretro_android.so"))
        "zx81" -> listOf(RetroArchCore("EightyOne", "81_libretro_android.so"))
        "zxspectrum" -> listOf(RetroArchCore("Fuse", "fuse_libretro_android.so"))
        "arcade", "consolearcade", "cps", "cps1", "cps2", "cps3", "fbneo", "mame", "model2", "model3", "stv" -> listOf(
            RetroArchCore("FinalBurn Neo", "fbneo_libretro_android.so"),
            RetroArchCore("MAME Current", "mamearcade_libretro_android.so"),
            RetroArchCore("MAME 2003-Plus", "mame2003_plus_libretro_android.so")
        )
        "fba" -> listOf(
            RetroArchCore("FB Alpha 2012", "fbalpha2012_libretro_android.so"),
            RetroArchCore("FinalBurn Neo", "fbneo_libretro_android.so")
        )
        "mess" -> listOf(RetroArchCore("MAME MESS", "mamemess_libretro_android.so"))
        else -> emptyList()
    }

    fun formatRetroArchCoreLabel(coreLabel: String): String = "$coreLabel (RetroArch)"

    fun defaultRetroArchCoreForSystem(systemId: String): RetroArchCore? =
        retroArchCoresForSystem(systemId).firstOrNull()

    fun resolveEffectiveRetroArchCore(
        emulatorPkg: String,
        systemId: String,
        configuredCoreFileName: String?
    ): String? {
        if (!emulatorPkg.startsWith("com.retroarch")) return null
        return configuredCoreFileName?.takeIf { it.isNotBlank() }
            ?: defaultRetroArchCoreForSystem(systemId)?.fileName
    }

    fun resolveAutoEmulatorLabel(context: Context, systemId: String): String? {
        val first = getInstalledEmulatorsForSystem(context, systemId).firstOrNull() ?: return null
        return if (first.packageName.startsWith("com.retroarch")) {
            val core = defaultRetroArchCoreForSystem(systemId)
            if (core != null) formatRetroArchCoreLabel(core.label) else first.definition.displayName
        } else {
            resolveInstalledAppLabel(context, first.packageName) ?: first.definition.displayName
        }
    }

    fun resolveInstalledAppLabel(context: Context, packageName: String): String? = runCatching {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        context.packageManager.getApplicationLabel(info)?.toString()?.trim()?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun resolveRetroArchCoreLabel(systemId: String, coreFileName: String?): String? {
        val file = coreFileName?.takeIf { it.isNotBlank() } ?: return null
        retroArchCoresForSystem(systemId).firstOrNull { it.fileName.equals(file, ignoreCase = true) }?.let {
            return it.label
        }
        return file
            .removeSuffix("_libretro_android.so")
            .removeSuffix("_libretro.so")
            .removeSuffix(".so")
            .replace('_', ' ')
            .trim()
            .takeIf { it.isNotBlank() }
    }

    fun resolveEmulatorBadge(
        context: Context,
        game: GameEntry,
        prefs: com.pocketlauncher.data.LauncherPrefs,
        installedForSystem: List<InstalledEmulator>
    ): EmulatorBadgeInfo? {
        if (game.androidComponentName != null) {
            return EmulatorBadgeInfo(label = "Android", packageName = null)
        }
        val preferredPkg = game.customEmulatorPackage ?: prefs.gameHubSystemEmulators[game.systemId]
        val matched = installedForSystem.firstOrNull { it.packageName == preferredPkg }
            ?: installedForSystem.firstOrNull()
        val effectivePkg = matched?.packageName ?: preferredPkg ?: return null
        if (effectivePkg.startsWith("com.retroarch")) {
            val coreFile = resolveEffectiveRetroArchCore(
                emulatorPkg = effectivePkg,
                systemId = game.systemId,
                configuredCoreFileName = game.customRetroArchCore ?: prefs.gameHubRetroArchCores[game.systemId]
            )
            val coreLabel = resolveRetroArchCoreLabel(game.systemId, coreFile)
                ?: resolveInstalledAppLabel(context, effectivePkg)
                ?: "RetroArch"
            return EmulatorBadgeInfo(label = coreLabel, packageName = effectivePkg)
        }
        val explicitName = resolveInstalledAppLabel(context, effectivePkg)
            ?: matched?.definition?.displayName
            ?: effectivePkg.substringAfterLast('.')
        return EmulatorBadgeInfo(label = explicitName, packageName = effectivePkg)
    }

    fun getInstalledEmulatorsForSystem(context: Context, systemId: String): List<InstalledEmulator> {
        val pm = context.packageManager
        val customConfigs = LauncherSettings.prefs.value.gameHubCustomEmulators
        val results = mutableListOf<InstalledEmulator>()
        val seenPackages = mutableSetOf<String>()

        // Custom user-configured emulators appear first so they take priority when matching
        customConfigs
            .filter { it.supportedSystemIds.isEmpty() || systemId in it.supportedSystemIds }
            .forEach { cfg ->
                if (runCatching { pm.getPackageInfo(cfg.packageName, 0) }.isSuccess) {
                    val def = EmulatorDefinition(
                        id = "custom_${cfg.id}",
                        displayName = cfg.displayName,
                        packageNames = listOf(cfg.packageName),
                        supportedSystems = cfg.supportedSystemIds.ifEmpty { setOf(systemId) }
                    )
                    results += InstalledEmulator(def, cfg.packageName, customConfig = cfg)
                    seenPackages += cfg.packageName
                }
            }

        definitions
            .filter { systemId in it.supportedSystems }
            .forEach { def ->
                val installedPkg = def.packageNames.firstOrNull { pkg ->
                    pkg !in seenPackages && runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
                }
                if (installedPkg != null) {
                    results += InstalledEmulator(def, installedPkg)
                    seenPackages += installedPkg
                }
            }
        return results
    }

    internal fun findCustomEmulatorConfig(packageName: String, systemId: String): CustomEmulatorConfig? {
        val configs = LauncherSettings.prefs.value.gameHubCustomEmulators
        return configs.firstOrNull { it.packageName == packageName && systemId in it.supportedSystemIds }
            ?: configs.firstOrNull { it.packageName == packageName && it.supportedSystemIds.isEmpty() }
            ?: configs.firstOrNull { it.packageName == packageName }
    }

    internal fun selectBestViewActivity(candidateActivities: List<String>, launcherActivity: String?): String? {
        if (candidateActivities.isEmpty()) return null
        val preferredKeywords = listOf("emulat", "game", "rom", "boot", "player", "runner")
        return candidateActivities.firstOrNull { name ->
            val lower = name.lowercase()
            name != launcherActivity && preferredKeywords.any { lower.contains(it) }
        } ?: candidateActivities.firstOrNull { it != launcherActivity }
            ?: candidateActivities.first()
    }

    fun inspectEmulatorIntents(context: Context, packageName: String): DetectedEmulatorIntent {
        val pm = context.packageManager
        val launcherActivity = runCatching {
            pm.getLaunchIntentForPackage(packageName)?.component?.className
        }.getOrNull()

        val probeIntents = listOf(
            Intent(Intent.ACTION_VIEW).apply {
                setPackage(packageName)
                setDataAndType(Uri.parse("content://com.pocketlauncher.probe/game.iso"), "application/octet-stream")
            },
            Intent(Intent.ACTION_VIEW).apply {
                setPackage(packageName)
                setData(Uri.parse("content://com.pocketlauncher.probe/game.iso"))
            },
            Intent(Intent.ACTION_VIEW).apply {
                setPackage(packageName)
            }
        )

        val candidates = linkedSetOf<String>()
        for (probe in probeIntents) {
            val resolved = runCatching {
                pm.queryIntentActivities(probe, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            }.getOrDefault(emptyList())
            for (ri in resolved) {
                val ai = ri.activityInfo ?: continue
                if (ai.packageName == packageName && ai.exported && !ai.name.isNullOrBlank()) {
                    candidates += ai.name
                }
            }
        }

        val bestView = selectBestViewActivity(candidates.toList(), launcherActivity)
        return if (bestView != null) {
            DetectedEmulatorIntent(
                activityName = bestView,
                action = "ACTION_VIEW",
                supportsDirectRomView = true
            )
        } else {
            DetectedEmulatorIntent(
                activityName = launcherActivity,
                action = "ACTION_VIEW",
                supportsDirectRomView = false
            )
        }
    }

    private fun resolveSafFilePath(uri: Uri): String? {
        if (uri.scheme == "file") return uri.path
        if (uri.scheme != "content" || uri.authority != "com.android.externalstorage.documents") return null
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
        val colon = docId.indexOf(':')
        if (colon <= 0) return null
        val volume = docId.substring(0, colon)
        val relPath = docId.substring(colon + 1)
        return if (volume.equals("primary", ignoreCase = true)) {
            "/storage/emulated/0/$relPath"
        } else {
            "/storage/$volume/$relPath"
        }
    }

    internal fun buildCustomEmulatorIntent(
        cfg: CustomEmulatorConfig,
        uri: Uri,
        romUriStr: String,
        filePath: String?
    ): Intent {
        val intentAction = when (cfg.action.uppercase()) {
            "ACTION_MAIN", Intent.ACTION_MAIN -> Intent.ACTION_MAIN
            else -> Intent.ACTION_VIEW
        }
        val payload = if (cfg.useFilePath) (filePath ?: romUriStr) else romUriStr
        return Intent(intentAction).apply {
            val activity = cfg.activityName?.trim()?.takeIf { it.isNotBlank() }
            if (activity != null) {
                val resolvedActivity = if (activity.startsWith(".")) "${cfg.packageName}$activity" else activity
                component = ComponentName(cfg.packageName, resolvedActivity)
            } else {
                setPackage(cfg.packageName)
            }
            if (intentAction == Intent.ACTION_VIEW) {
                setDataAndType(uri, "application/octet-stream")
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val extra = cfg.extraKey?.trim()?.takeIf { it.isNotBlank() }
            if (extra != null) {
                putExtra(extra, payload)
                if (intentAction != Intent.ACTION_VIEW && payload.startsWith("content://", ignoreCase = true)) {
                    if (clipData == null) {
                        clipData = ClipData.newRawUri(null, uri)
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
    }

    private fun buildCandidateIntents(
        context: Context,
        emulatorPkg: String,
        systemId: String,
        uri: Uri,
        romUriStr: String,
        filePath: String?,
        retroArchCoreFileName: String?
    ): List<Intent> {
        val pathOrUri = filePath ?: romUriStr
        val candidates = mutableListOf<Intent>()

        findCustomEmulatorConfig(emulatorPkg, systemId)?.let { customCfg ->
            candidates += buildCustomEmulatorIntent(customCfg, uri, romUriStr, filePath)
        }

        fun addComponentIntent(className: String, configure: Intent.() -> Unit) {
            candidates += Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(emulatorPkg, className)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                configure()
            }
        }

        when {
            emulatorPkg.startsWith("com.retroarch") -> {
                addComponentIntent("com.retroarch.browser.retroactivity.RetroActivityFuture") {
                    putExtra("ROM", pathOrUri)
                    if (!retroArchCoreFileName.isNullOrBlank() &&
                        !retroArchCoreFileName.contains('/') &&
                        !retroArchCoreFileName.contains('\\') &&
                        !retroArchCoreFileName.contains("..")
                    ) {
                        putExtra("LIBRETRO", "/data/data/$emulatorPkg/cores/$retroArchCoreFileName")
                    }
                    putExtra("CONFIGFILE", "/storage/emulated/0/Android/data/$emulatorPkg/files/retroarch.cfg")
                    putExtra("IME", "com.android.inputmethod.latin/.LatinIME")
                }
            }
            emulatorPkg == "com.github.stenzek.duckstation" -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(emulatorPkg, "com.github.stenzek.duckstation.MainActivity")
                    setDataAndType(uri, "application/octet-stream")
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("bootPath", pathOrUri)
                }
                addComponentIntent("com.github.stenzek.duckstation.MainActivity") {
                    putExtra("bootPath", pathOrUri)
                }
            }
            emulatorPkg == "com.armsx2" -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(emulatorPkg, "com.armsx2.MainActivity")
                    setDataAndType(uri, "application/octet-stream")
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("path", pathOrUri)
                    putExtra("bootPath", pathOrUri)
                }
            }
            emulatorPkg == "come.nanodata.armsx2" -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    setPackage(emulatorPkg)
                    setDataAndType(uri, "application/octet-stream")
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("path", pathOrUri)
                    putExtra("bootPath", pathOrUri)
                }
            }
            emulatorPkg == "xyz.aethersx2.android" -> {
                addComponentIntent("$emulatorPkg.MainActivity") {
                    putExtra("bootPath", pathOrUri)
                }
            }
            emulatorPkg.startsWith("me.magnum.melon") -> {
                addComponentIntent("me.magnum.melonds.ui.emulator.EmulatorActivity") {
                    putExtra("PATH", pathOrUri)
                }
            }
            emulatorPkg.startsWith("org.dolphinemu") -> {
                addComponentIntent("org.dolphinemu.dolphinemu.ui.main.MainActivity") {
                    putExtra("AutoStartFile", pathOrUri)
                }
            }
            emulatorPkg.startsWith("info.cemu.cemu") -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(emulatorPkg, "info.cemu.cemu.emulation.EmulationActivity")
                    setData(uri)
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("info.cemu.cemu.LaunchPath", pathOrUri)
                }
            }
            emulatorPkg == "com.droiddeck.launcher" -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(emulatorPkg, "com.droiddeck.launcher.FrontEndActivity")
                    setDataAndType(uri, "application/octet-stream")
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                candidates += Intent("com.droiddeck.launcher.LAUNCH_GAME").apply {
                    component = ComponentName(emulatorPkg, "com.droiddeck.launcher.FrontEndActivity")
                    setData(uri)
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("path", pathOrUri)
                    putExtra("rom", pathOrUri)
                }
            }
            emulatorPkg == "com.rfandango.haku_x" -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(emulatorPkg, "com.rfandango.haku_x.LauncherActivity")
                    setDataAndType(uri, "application/octet-stream")
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            emulatorPkg == "xendroid.compose" -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(emulatorPkg, "xendroid.compose.EmulatorHostActivity")
                    setData(uri)
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("rom", pathOrUri)
                    putExtra("path", pathOrUri)
                }
                candidates += Intent("xendroid.intent.action.xendroid").apply {
                    component = ComponentName(emulatorPkg, "xendroid.compose.EmulatorHostActivity")
                    setData(uri)
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("rom", pathOrUri)
                    putExtra("path", pathOrUri)
                }
            }
            emulatorPkg.startsWith("org.ppsspp") -> {
                addComponentIntent("org.ppsspp.ppsspp.PpssppActivity") {
                    putExtra("org.ppsspp.ppsspp.Shortcuts", pathOrUri)
                }
            }
            emulatorPkg.contains("azahar") || emulatorPkg.contains("citra") || emulatorPkg.contains("lime3ds") -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    setPackage(emulatorPkg)
                    setDataAndType(uri, "application/octet-stream")
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("GamePath", pathOrUri)
                }
            }
            emulatorPkg.contains("yuzu") || emulatorPkg.contains("sudachi") || emulatorPkg.contains("citron") || emulatorPkg.contains("eden") -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    setPackage(emulatorPkg)
                    setData(uri)
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("GamePath", pathOrUri)
                }
            }
            emulatorPkg.startsWith("org.devmiyax.yabasanshioro2") -> {
                candidates += Intent(Intent.ACTION_VIEW).apply {
                    setPackage(emulatorPkg)
                    setData(uri)
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("org.uoyabause.android.FileNameEx", pathOrUri)
                }
            }
        }

        // Standard ACTION_VIEW variants
        candidates += Intent(Intent.ACTION_VIEW).apply {
            setPackage(emulatorPkg)
            setDataAndType(uri, "application/octet-stream")
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        candidates += Intent(Intent.ACTION_VIEW).apply {
            setPackage(emulatorPkg)
            setData(uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        candidates += Intent(Intent.ACTION_VIEW).apply {
            setPackage(emulatorPkg)
            setDataAndType(uri, "*/*")
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.packageManager.getLaunchIntentForPackage(emulatorPkg)?.let { launchIntent ->
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            launchIntent.putExtra("bootPath", pathOrUri)
            launchIntent.putExtra("ROM", pathOrUri)
            launchIntent.putExtra("AutoStartFile", pathOrUri)
            launchIntent.putExtra("PATH", pathOrUri)
            candidates += launchIntent
        }

        return candidates
    }

    fun launchGame(
        context: Context,
        game: GameEntry,
        preferredSystemEmulatorPkg: String? = null,
        retroArchCoreFileName: String? = null,
        targetDisplayId: Int? = null
    ): Result<Unit> {
        if (game.androidComponentName != null) {
            val parts = game.androidComponentName.split('/')
            if (parts.size == 2) {
                val intent = Intent.makeMainActivity(ComponentName(parts[0], parts[1])).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                return AppRepository.launchIntentOnDisplay(context, intent, targetDisplayId).also {
                    if (it.isSuccess) GameLibraryRepository.recordPlayed(context, game.id, parts[0])
                }
            }
        }
        val romUriStr = game.romUri ?: return Result.failure(IllegalStateException("Missing ROM URI"))
        val emulatorPkg = game.customEmulatorPackage
            ?: preferredSystemEmulatorPkg
            ?: getInstalledEmulatorsForSystem(context, game.systemId).firstOrNull()?.packageName
            ?: return Result.failure(IllegalStateException("NO_EMULATOR"))

        val uri = Uri.parse(romUriStr)
        val filePath = resolveSafFilePath(uri)
        val resolvedDisplay = targetDisplayId ?: (context as? Activity)?.display?.displayId ?: Display.DEFAULT_DISPLAY
        val effectiveCore = resolveEffectiveRetroArchCore(
            emulatorPkg = emulatorPkg,
            systemId = game.systemId,
            configuredCoreFileName = game.customRetroArchCore ?: retroArchCoreFileName
        )

        val candidates = buildCandidateIntents(
            context = context,
            emulatorPkg = emulatorPkg,
            systemId = game.systemId,
            uri = uri,
            romUriStr = romUriStr,
            filePath = filePath,
            retroArchCoreFileName = effectiveCore
        )

        var lastError: Throwable? = null
        for (intent in candidates) {
            val resolved = context.packageManager.resolveActivity(intent, 0) ?: continue
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            val grantUri = intent.data ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            if (grantUri != null) {
                runCatching {
                    context.grantUriPermission(
                        resolved.activityInfo.packageName,
                        grantUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            val attempt = AppRepository.launchIntentOnDisplay(
                context = context,
                intent = intent,
                targetDisplayId = resolvedDisplay,
                packageName = resolved.activityInfo.packageName
            )
            if (attempt.isSuccess) {
                GameLibraryRepository.recordPlayed(context, game.id, resolved.activityInfo.packageName)
                return Result.success(Unit)
            }
            lastError = attempt.exceptionOrNull()
        }
        return Result.failure(lastError ?: IllegalStateException("No matching activity for $emulatorPkg"))
    }
}
