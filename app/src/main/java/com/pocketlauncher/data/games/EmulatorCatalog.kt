package com.pocketlauncher.data.games

import android.app.Activity
import android.app.ActivityOptions
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.view.Display
import com.pocketlauncher.data.AppRepository

data class EmulatorDefinition(
    val id: String,
    val displayName: String,
    val packageNames: List<String>,
    val supportedSystems: Set<String>
)

data class InstalledEmulator(
    val definition: EmulatorDefinition,
    val packageName: String
)

data class RetroArchCore(
    val label: String,
    val fileName: String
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
            id = "nethersx2",
            displayName = "NetherSX2 / AetherSX2",
            packageNames = listOf("xyz.aethersx2.android"),
            supportedSystems = setOf("ps2")
        ),
        EmulatorDefinition(
            id = "dolphin",
            displayName = "Dolphin Emulator",
            packageNames = listOf("org.dolphinemu.dolphinemu", "org.dolphinemu.mmjr", "org.dolphinemu.mmjr2"),
            supportedSystems = setOf("gc", "wii")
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
            supportedSystems = setOf("n64")
        ),
        EmulatorDefinition(
            id = "dreamcast",
            displayName = "Redream / Flycast",
            packageNames = listOf("io.recompiled.redream", "com.flycast.emulator"),
            supportedSystems = setOf("dreamcast")
        ),
        EmulatorDefinition(
            id = "switch",
            displayName = "Switch Emulator",
            packageNames = listOf("dev.eden.eden_emulator", "org.sudachi.sudachi_emu", "org.citron.citron_emu", "org.yuzu.yuzu_emu"),
            supportedSystems = setOf("switch")
        ),
        EmulatorDefinition(
            id = "retroarch",
            displayName = "RetroArch",
            packageNames = listOf("com.retroarch.aarch64", "com.retroarch", "com.retroarch.ra32"),
            supportedSystems = setOf("nes", "snes", "n64", "gb", "gbc", "gba", "nds", "psx", "psp", "megadrive", "dreamcast", "arcade")
        )
    )

    fun retroArchCoresForSystem(systemId: String): List<RetroArchCore> = when (systemId) {
        "nes" -> listOf(
            RetroArchCore("FCEUmm", "fceumm_libretro_android.so"),
            RetroArchCore("Mesen", "mesen_libretro_android.so"),
            RetroArchCore("Nestopia UE", "nestopia_libretro_android.so")
        )
        "snes" -> listOf(
            RetroArchCore("Snes9x", "snes9x_libretro_android.so"),
            RetroArchCore("Snes9x Current", "snes9x2010_libretro_android.so"),
            RetroArchCore("bsnes", "bsnes_libretro_android.so")
        )
        "n64" -> listOf(
            RetroArchCore("Mupen64Plus-Next GLES3", "mupen64plus_next_gles3_libretro_android.so"),
            RetroArchCore("ParaLLEl N64", "parallel_n64_libretro_android.so")
        )
        "gb", "gbc" -> listOf(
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
        "psx" -> listOf(
            RetroArchCore("SwanStation", "swanstation_libretro_android.so"),
            RetroArchCore("PCSX ReARMed", "pcsx_rearmed_libretro_android.so"),
            RetroArchCore("Beetle PSX HW", "mednafen_psx_hw_libretro_android.so")
        )
        "psp" -> listOf(
            RetroArchCore("PPSSPP", "ppsspp_libretro_android.so")
        )
        "megadrive" -> listOf(
            RetroArchCore("Genesis Plus GX", "genesis_plus_gx_libretro_android.so"),
            RetroArchCore("PicoDrive", "picodrive_libretro_android.so")
        )
        "dreamcast" -> listOf(
            RetroArchCore("Flycast", "flycast_libretro_android.so")
        )
        "arcade" -> listOf(
            RetroArchCore("FinalBurn Neo", "fbneo_libretro_android.so"),
            RetroArchCore("MAME 2003-Plus", "mame2003_plus_libretro_android.so"),
            RetroArchCore("MAME Current", "mame_libretro_android.so")
        )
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
            first.definition.displayName
        }
    }

    fun getInstalledEmulatorsForSystem(context: Context, systemId: String): List<InstalledEmulator> {
        val pm = context.packageManager
        return definitions
            .filter { systemId in it.supportedSystems }
            .mapNotNull { def ->
                val installedPkg = def.packageNames.firstOrNull { pkg ->
                    runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
                }
                installedPkg?.let { InstalledEmulator(def, it) }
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

    private fun buildCandidateIntents(
        context: Context,
        emulatorPkg: String,
        uri: Uri,
        romUriStr: String,
        filePath: String?,
        retroArchCoreFileName: String?
    ): List<Intent> {
        val pathOrUri = filePath ?: romUriStr
        val candidates = mutableListOf<Intent>()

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
                    if (it.isSuccess) GameLibraryRepository.recordPlayed(context, game.id)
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
            configuredCoreFileName = retroArchCoreFileName
        )

        val candidates = buildCandidateIntents(
            context = context,
            emulatorPkg = emulatorPkg,
            uri = uri,
            romUriStr = romUriStr,
            filePath = filePath,
            retroArchCoreFileName = effectiveCore
        )

        var lastError: Throwable? = null
        for (intent in candidates) {
            val resolved = context.packageManager.resolveActivity(intent, 0) ?: continue
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            if (intent.data != null) {
                runCatching {
                    context.grantUriPermission(
                        resolved.activityInfo.packageName,
                        intent.data,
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
                GameLibraryRepository.recordPlayed(context, game.id)
                return Result.success(Unit)
            }
            lastError = attempt.exceptionOrNull()
        }
        return Result.failure(lastError ?: IllegalStateException("No matching activity for $emulatorPkg"))
    }
}
