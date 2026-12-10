package com.msgguard.update

import com.msgguard.model.RuleSet
import com.msgguard.rules.DomainUtils
import java.io.File
import java.io.IOException

/**
 * Current rules = newest usable of (bundled asset, cached download), with the official 165 blocklist
 * merged into `blockDomains` (allowDomains always win). A download is saved only when it parses, is
 * usable and has a higher version than the copy it replaces, so a bad download never breaks protection.
 */
class RuleRepository(
    private val cacheFile: File,
    private val blocklistFile: File = File(cacheFile.parentFile, BLOCKLIST_FILE_NAME),
    private val readBundled: () -> String?,
) {
    private var loaded = false
    private var rules: RuleSet? = null
    private var blocklist: RuleSet? = null

    @Volatile
    private var current: RuleSet? = null

    /** Rules with the blocklist merged in; null only when no usable rules exist. */
    fun current(): RuleSet? = current ?: synchronized(this) {
        ensureLoaded()
        current
    }

    /** Returns the accepted rules, or null when [text] is invalid or not newer than the current rules. */
    @Synchronized
    fun offer(text: String): RuleSet? {
        ensureLoaded()
        val candidate = parseUsableRules(text) ?: return null
        if (!isNewer(candidate, rules) || !save(cacheFile, text)) return null
        rules = candidate
        current = merge(rules, blocklist)
        return candidate
    }

    /** Returns the accepted blocklist, or null when [text] is invalid or not newer than the cached one. */
    @Synchronized
    fun offerBlocklist(text: String): RuleSet? {
        ensureLoaded()
        val candidate = parseUsableBlocklist(text) ?: return null
        if (!isNewer(candidate, blocklist) || !save(blocklistFile, text)) return null
        blocklist = candidate
        current = merge(rules, blocklist)
        return candidate
    }

    /** Version of the cached blocklist, or null when none is cached. */
    fun blocklistVersion(): Int? = synchronized(this) {
        ensureLoaded()
        blocklist?.version
    }

    private fun ensureLoaded() {
        if (loaded) return
        val bundled = readBundled()?.let(::parseUsableRules)
        val cached = readFile(cacheFile)?.let(::parseUsableRules)
        // Ties keep the bundled copy.
        rules = listOfNotNull(bundled, cached).maxByOrNull { it.version }
        blocklist = readFile(blocklistFile)?.let(::parseUsableBlocklist)
        current = merge(rules, blocklist)
        loaded = true
    }

    private fun readFile(file: File): String? =
        try {
            if (file.exists()) file.readText() else null
        } catch (_: IOException) {
            null
        }

    private fun save(file: File, text: String): Boolean =
        try {
            val tmp = File(file.path + ".tmp")
            tmp.writeText(text)
            tmp.renameTo(file)
        } catch (_: IOException) {
            false
        }

    private fun isNewer(candidate: RuleSet, now: RuleSet?) = now == null || candidate.version > now.version

    private fun parseUsableRules(text: String): RuleSet? =
        RuleSet.parse(text)?.takeIf { it.version > 0 && (it.keywords.isNotEmpty() || it.blockDomains.isNotEmpty()) }

    private fun parseUsableBlocklist(text: String): RuleSet? =
        RuleSet.parse(text)?.takeIf { it.version > 0 && it.blockDomains.isNotEmpty() }

    companion object {
        const val FILE_NAME = "rules-cache.json"
        const val BLOCKLIST_FILE_NAME = "blocklist-165-cache.json"

        /** rules.blockDomains ∪ blocklist, minus any entry under an allowlisted domain. */
        internal fun merge(rules: RuleSet?, blocklist: RuleSet?): RuleSet? {
            if (rules == null || blocklist == null) return rules
            val extra = blocklist.blockDomains
                .map { it.trim().lowercase().trimEnd('.') }
                .filter { it.isNotEmpty() && !DomainUtils.isAllowlisted(it, rules.allowDomains) }
            return rules.copy(blockDomains = (rules.blockDomains + extra).distinct())
        }
    }
}
