package com.pocketlauncher.util

import java.text.Normalizer
import java.util.Locale

/**
 * Shared text normalization utilities for title matching, search, and alphabetical indexing.
 * Pre-compiles regexes once to avoid per-call allocations in hot loops.
 */
object TextNormalization {
    private val DIACRITICS_REGEX = Regex("\\p{Mn}+")
    private val TILDE_TAG_REGEX = Regex("~[^~]+~")
    private val PAREN_TAG_REGEX = Regex("\\([^)]*\\)")
    private val BRACKET_TAG_REGEX = Regex("\\[[^\\]]*]")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun stripDiacritics(raw: String): String =
        Normalizer.normalize(raw, Normalizer.Form.NFD).replace(DIACRITICS_REGEX, "")

    /**
     * Normalizes a game or app title for fuzzy matching / search.
     * When [stripMetadataTags] is true, strips region/hack tags like `(USA)`, `[!]`, `~Hack~`.
     */
    fun normalizeTitleKey(raw: String, stripMetadataTags: Boolean = true): String {
        var s = stripDiacritics(raw)
        if (stripMetadataTags) {
            s = s.replace(TILDE_TAG_REGEX, " ")
                .replace(PAREN_TAG_REGEX, " ")
                .replace(BRACKET_TAG_REGEX, " ")
        }
        return s.lowercase(Locale.ROOT)
            .replace("&", " and ")
            .replace(NON_ALNUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }
}
