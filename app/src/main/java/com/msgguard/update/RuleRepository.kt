package com.msgguard.update

import com.msgguard.model.RuleSet
import java.io.File
import java.io.IOException

/**
 * Current rules = newest usable of (bundled asset, cached download). A download is saved only when it
 * parses, is usable and has a higher version, so a bad download never replaces working rules.
 */
class RuleRepository(
    private val cacheFile: File,
    private val readBundled: () -> String?,
) {
    @Volatile
    private var current: RuleSet? = null

    fun current(): RuleSet? = current ?: synchronized(this) {
        current ?: load().also { current = it }
    }

    /** Returns the accepted rules, or null when [text] is invalid or not newer than the current rules. */
    @Synchronized
    fun offer(text: String): RuleSet? {
        val candidate = parseUsable(text) ?: return null
        val now = current()
        if (now != null && candidate.version <= now.version) return null
        try {
            val tmp = File(cacheFile.path + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(cacheFile)) return null
        } catch (_: IOException) {
            return null
        }
        current = candidate
        return candidate
    }

    private fun load(): RuleSet? {
        val bundled = readBundled()?.let(::parseUsable)
        val cached = try {
            if (cacheFile.exists()) parseUsable(cacheFile.readText()) else null
        } catch (_: IOException) {
            null
        }
        // Ties keep the bundled copy.
        return listOfNotNull(bundled, cached).maxByOrNull { it.version }
    }

    private fun parseUsable(text: String): RuleSet? =
        RuleSet.parse(text)?.takeIf { it.version > 0 && (it.keywords.isNotEmpty() || it.blockDomains.isNotEmpty()) }

    companion object {
        const val FILE_NAME = "rules-cache.json"
    }
}
