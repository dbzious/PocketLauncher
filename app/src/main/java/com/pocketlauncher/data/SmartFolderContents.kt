package com.pocketlauncher.data

import java.text.Collator
import java.util.Locale

/** Resolves a category against the current app snapshot without persisting duplicate app data. */
object SmartFolderContents {
    fun resolve(apps: List<AppInfo>, category: AppCategory, customOrder: List<String>?): List<AppInfo> {
        val collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
        val matching = apps.filter { it.category == category }.distinctBy { it.componentKey }
        val sorted = matching.sortedWith { a, b ->
            collator.compare(a.label, b.label).takeIf { it != 0 } ?: a.componentKey.compareTo(b.componentKey)
        }
        if (customOrder == null) return sorted
        val byKey = sorted.associateBy { it.componentKey }
        val seen = HashSet<String>()
        val ordered = customOrder.mapNotNull { key -> if (seen.add(key)) byKey[key] else null }
        return ordered + sorted.filter { seen.add(it.componentKey) }
    }
}
