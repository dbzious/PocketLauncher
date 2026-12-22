package com.pocketlauncher.ui.drawer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlphabetIndexTest {

    @Test
    fun normalizeInitialLetter_handlesAccentsLowercaseAndSymbols() {
        assertEquals("A", normalizeInitialLetter("Árbol"))
        assertEquals("E", normalizeInitialLetter("  émulator"))
        assertEquals("N", normalizeInitialLetter("Ñoño"))
        assertEquals("#", normalizeInitialLetter("1Password"))
        assertEquals("#", normalizeInitialLetter("90s Games"))
        assertEquals("#", normalizeInitialLetter("   "))
        assertEquals("#", normalizeInitialLetter("_tool"))
    }

    @Test
    fun buildAlphabetSections_recordsFirstIndexPerLetterInOrder() {
        val labels = listOf(
            "123",
            "7Zip",
            "Alpha",
            "Ángel",
            "Brave",
            "Chrome",
            "DuckStation"
        )
        val sections = buildAlphabetSections(labels)
        assertEquals(
            listOf(
                AlphabetSection("#", 0),
                AlphabetSection("A", 2),
                AlphabetSection("B", 4),
                AlphabetSection("C", 5),
                AlphabetSection("D", 6)
            ),
            sections
        )
    }

    @Test
    fun activeLetterForPosition_tracksVisibleSection() {
        val sections = listOf(
            AlphabetSection("#", 0),
            AlphabetSection("A", 2),
            AlphabetSection("C", 5),
            AlphabetSection("Z", 9)
        )
        assertNull(activeLetterForPosition(0, emptyList()))
        assertEquals("#", activeLetterForPosition(-1, sections))
        assertEquals("#", activeLetterForPosition(1, sections))
        assertEquals("A", activeLetterForPosition(2, sections))
        assertEquals("A", activeLetterForPosition(4, sections))
        assertEquals("C", activeLetterForPosition(5, sections))
        assertEquals("Z", activeLetterForPosition(12, sections))
    }
}
