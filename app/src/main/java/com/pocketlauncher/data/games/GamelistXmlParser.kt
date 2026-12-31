package com.pocketlauncher.data.games

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

object GamelistXmlParser {

    private const val MAX_XML_BYTES = 10L * 1024L * 1024L // 10 MB safety cap
    private val FMT_DATETIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss", Locale.ROOT)
    private val FMT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ROOT)

    fun parse(xmlContent: String): Map<String, LocalGameMetadata> {
        if (xmlContent.isBlank()) return emptyMap()
        return parse(xmlContent.byteInputStream(Charsets.UTF_8))
    }

    fun parse(inputStream: InputStream): Map<String, LocalGameMetadata> {
        val result = mutableMapOf<String, LocalGameMetadata>()
        runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                isValidating = false
                isExpandEntityReferences = false
                runCatching { isXIncludeAware = false }
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
            }
            val bounded = BoundedInputStream(inputStream, MAX_XML_BYTES)
            val doc = factory.newDocumentBuilder().parse(bounded)
            val gameNodes = doc.getElementsByTagName("game")
            for (i in 0 until gameNodes.length) {
                val node = gameNodes.item(i)
                if (node.nodeType != Node.ELEMENT_NODE) continue
                val el = node as Element
                val rawPath = childText(el, "path") ?: continue
                val fileName = rawPath.substringAfterLast('/').substringAfterLast('\\')
                val baseKey = GameLibraryUtils.normalizeMediaKey(GameLibraryUtils.romBaseName(fileName))
                if (baseKey.isBlank()) continue

                val name = childText(el, "name")
                val desc = childText(el, "desc")
                val developer = childText(el, "developer")
                val publisher = childText(el, "publisher")
                val genre = childText(el, "genre")
                val players = childText(el, "players")
                val releaseYear = GameLibraryUtils.extractYear(childText(el, "releasedate"))
                val rating = GameLibraryUtils.normalizeRating(childText(el, "rating")?.toFloatOrNull())
                val favorite = childText(el, "favorite").equals("true", ignoreCase = true)
                val playCount = childText(el, "playcount")?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                val lastPlayedMs = parseEsDeTimestamp(childText(el, "lastplayed"))

                result[baseKey] = LocalGameMetadata(
                    baseKey = baseKey,
                    name = name,
                    description = desc,
                    developer = developer,
                    publisher = publisher,
                    genre = genre,
                    releaseYear = releaseYear,
                    players = players,
                    rating = rating,
                    isFavorite = favorite,
                    playCount = playCount,
                    lastPlayedMs = lastPlayedMs
                )
            }
        }
        return result
    }

    private fun childText(parent: Element, tagName: String): String? {
        val list = parent.getElementsByTagName(tagName)
        if (list.length == 0) return null
        val raw = list.item(0)?.textContent?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return GameLibraryUtils.decodeHtmlEntities(raw)?.trim()?.takeIf { it.isNotBlank() }
    }

    internal fun parseEsDeTimestamp(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        runCatching {
            val ldt = LocalDateTime.parse(trimmed, FMT_DATETIME)
            val ms = ldt.toInstant(ZoneOffset.UTC).toEpochMilli()
            if (ms > 0L) return ms
        }
        runCatching {
            val ld = LocalDate.parse(trimmed, FMT_DATE)
            val ms = ld.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
            if (ms > 0L) return ms
        }
        return 0L
    }

    private class BoundedInputStream(
        input: InputStream,
        private val maxBytes: Long
    ) : FilterInputStream(input) {
        private var readSoFar = 0L

        override fun read(): Int {
            if (readSoFar >= maxBytes) throw IOException("XML exceeds max size of $maxBytes bytes")
            val b = super.read()
            if (b != -1) readSoFar++
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (readSoFar >= maxBytes) throw IOException("XML exceeds max size of $maxBytes bytes")
            val allowed = minOf(len.toLong(), maxBytes - readSoFar).toInt()
            val n = super.read(b, off, allowed)
            if (n > 0) readSoFar += n
            return n
        }
    }
}
