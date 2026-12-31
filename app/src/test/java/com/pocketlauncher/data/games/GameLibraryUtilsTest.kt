package com.pocketlauncher.data.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLibraryUtilsTest {

    @Test
    fun resolveSystemForFolder_supportsEsDeAndFlexibleAliases() {
        assertEquals(GameSystem.SNES, GameLibraryUtils.resolveSystemForFolder("snes"))
        assertEquals(GameSystem.SFC, GameLibraryUtils.resolveSystemForFolder("sfc"))
        assertEquals(GameSystem.SNES, GameLibraryUtils.resolveSystemForFolder("Super Nintendo"))
        assertEquals(GameSystem.GAMECUBE, GameLibraryUtils.resolveSystemForFolder("gc"))
        assertEquals(GameSystem.GAMECUBE, GameLibraryUtils.resolveSystemForFolder("GameCube"))
        assertEquals(GameSystem.NDS, GameLibraryUtils.resolveSystemForFolder("nds"))
        assertEquals(GameSystem.NDS, GameLibraryUtils.resolveSystemForFolder("Nintendo DS"))
        assertEquals(GameSystem.N3DS, GameLibraryUtils.resolveSystemForFolder("n3ds"))
        assertEquals(GameSystem.GENESIS, GameLibraryUtils.resolveSystemForFolder("genesis"))
        assertEquals(GameSystem.FBNEO, GameLibraryUtils.resolveSystemForFolder("fbneo"))
        assertNull(GameLibraryUtils.resolveSystemForFolder("unknown_folder"))
    }

    @Test
    fun resolveSystemForFolder_respectsCustomMappings() {
        val custom = mapOf("My Retro Games" to "ps2")
        assertEquals(
            GameSystem.PS2,
            GameLibraryUtils.resolveSystemForFolder("My Retro Games", custom)
        )
        assertEquals(
            GameSystem.PS2,
            GameLibraryUtils.resolveSystemForFolder("my-retro-games", custom)
        )
    }

    @Test
    fun cleanRomTitle_stripsRegionsRevisionsAndExtensions() {
        assertEquals(
            "Super Metroid",
            GameLibraryUtils.cleanRomTitle("Super Metroid (Japan, USA) (En,Ja).sfc")
        )
        assertEquals(
            "Castlevania - Symphony of the Night",
            GameLibraryUtils.cleanRomTitle("Castlevania - Symphony of the Night (USA) [Rev 1].chd")
        )
        assertEquals(
            "Chrono Trigger",
            GameLibraryUtils.cleanRomTitle("Chrono_Trigger_(USA).sfc")
        )
    }

    @Test
    fun romBaseNameAndHiddenChecks_workAsExpected() {
        assertEquals("Mario Kart 8", GameLibraryUtils.romBaseName("Mario Kart 8.nsp"))
        assertEquals("nsp", GameLibraryUtils.fileExtension("Mario Kart 8.nsp"))
        assertTrue(GameLibraryUtils.isHiddenOrBiosPath(".nomedia"))
        assertTrue(GameLibraryUtils.isHiddenOrBiosPath("BIOS"))
    }

    @Test
    fun decodeHtmlEntities_handlesNamedDoubleEscapedAndNumericEntities() {
        assertEquals(
            "\"Novela visual\" & aventura",
            GameLibraryUtils.decodeHtmlEntities("&quot;Novela visual&quot; &amp; aventura")
        )
        assertEquals(
            "\"Double escaped\" it's <ok>",
            GameLibraryUtils.decodeHtmlEntities("&amp;quot;Double escaped&amp;quot; it&#39;s &lt;ok&gt;")
        )
        assertEquals(
            "Pokémon — 999",
            GameLibraryUtils.decodeHtmlEntities("Pok&#233;mon &mdash; 999")
        )
    }
}
