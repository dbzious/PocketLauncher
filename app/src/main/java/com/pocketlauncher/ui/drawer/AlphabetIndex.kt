package com.pocketlauncher.ui.drawer

import java.text.Normalizer

internal data class AlphabetSection(
    val letter: String,
    val firstIndex: Int
)

private val COMBINING_MARKS_REGEX = Regex("\\p{M}+")

internal fun normalizeInitialLetter(label: String): String {
    val trimmed = label.trim()
    if (trimmed.isEmpty()) return "#"
    val normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
    val stripped = COMBINING_MARKS_REGEX.replace(normalized, "")
    val firstChar = stripped.firstOrNull { !it.isWhitespace() } ?: return "#"
    val upper = firstChar.uppercaseChar()
    return if (upper in 'A'..'Z') upper.toString() else "#"
}

internal fun buildAlphabetSections(labels: List<String>): List<AlphabetSection> {
    if (labels.isEmpty()) return emptyList()
    val seen = HashSet<String>()
    val sections = ArrayList<AlphabetSection>()
    labels.forEachIndexed { index, label ->
        val letter = normalizeInitialLetter(label)
        if (seen.add(letter)) {
            sections.add(AlphabetSection(letter = letter, firstIndex = index))
        }
    }
    return sections
}

internal fun activeLetterForPosition(
    firstVisiblePosition: Int,
    sections: List<AlphabetSection>
): String? {
    if (sections.isEmpty()) return null
    if (firstVisiblePosition <= 0) return sections.first().letter
    var active = sections.first().letter
    for (section in sections) {
        if (section.firstIndex <= firstVisiblePosition) {
            active = section.letter
        } else {
            break
        }
    }
    return active
}
