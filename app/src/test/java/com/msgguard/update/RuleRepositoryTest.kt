package com.msgguard.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import com.msgguard.model.IncomingMessage
import com.msgguard.rules.prefilter
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RuleRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun rules(version: Int, keyword: String = "退稅通知") =
        """{"version": $version, "keywords": ["$keyword"]}"""

    private fun cacheFile() = File(tmp.root, RuleRepository.FILE_NAME)

    private fun blocklistFile() = File(tmp.root, RuleRepository.BLOCKLIST_FILE_NAME)

    private fun rulesWithDomains(version: Int) =
        """{"version": $version, "keywords": ["退稅通知"], "allowDomains": ["gov.tw", "line.me"], "blockDomains": ["evil.example"]}"""

    private fun blocklist(version: Int, vararg domains: String) =
        """{"version": $version, "updatedAt": "2026-12-10", "blockDomains": [${domains.joinToString { "\"$it\"" }}]}"""

    private fun repo(bundled: String? = rules(2)) = RuleRepository(cacheFile()) { bundled }

    @Test
    fun newerValidDownloadIsUsedAndPersisted() {
        val repo = repo()
        assertNotNull(repo.offer(rules(3, "新規則")))
        assertEquals(3, repo.current()?.version)
        assertEquals(listOf("新規則"), repo.current()?.keywords)
        // A fresh instance (next process start) picks the cached copy over the older bundled one.
        assertEquals(3, repo().current()?.version)
    }

    @Test
    fun olderOrSameVersionKeepsBundled() {
        val repo = repo()
        assertNull(repo.offer(rules(1, "舊")))
        assertNull(repo.offer(rules(2, "同版")))
        assertEquals(listOf("退稅通知"), repo.current()?.keywords)
        assertFalse(cacheFile().exists())
    }

    @Test
    fun invalidOrEmptyDownloadKeepsBundled() {
        val repo = repo()
        assertNull(repo.offer(""))
        assertNull(repo.offer("<html>404</html>"))
        assertNull(repo.offer("""{"version": 9}"""))
        assertEquals(2, repo.current()?.version)
        assertFalse(cacheFile().exists())
    }

    @Test
    fun corruptOrOlderCacheFallsBackToBundled() {
        cacheFile().writeText("{broken")
        assertEquals(2, repo().current()?.version)
        cacheFile().writeText(rules(1))
        assertEquals(2, repo().current()?.version)
    }

    @Test
    fun missingBundledStillUsesCache() {
        cacheFile().writeText(rules(5))
        assertEquals(5, repo(bundled = null).current()?.version)
    }

    @Test
    fun mergedContainsBothSourcesAndPersists() {
        val repo = repo(rulesWithDomains(2))
        assertNotNull(repo.offerBlocklist(blocklist(1, "scam165.shop", "fake-bank.com")))
        val merged = repo.current()!!
        assertEquals(2, merged.version)
        assertEquals(listOf("退稅通知"), merged.keywords)
        assertEquals(setOf("evil.example", "scam165.shop", "fake-bank.com"), merged.blockDomains.toSet())
        // Next process start reads the cached blocklist.
        assertEquals(merged.blockDomains.toSet(), repo(rulesWithDomains(2)).current()!!.blockDomains.toSet())
        // A newer rules.json keeps the blocklist merged in.
        assertNotNull(repo.offer(rulesWithDomains(3)))
        assertTrue("scam165.shop" in repo.current()!!.blockDomains)
    }

    @Test
    fun allowlistedDomainIsNeverBlocked() {
        val repo = repo(rulesWithDomains(2))
        assertNotNull(repo.offerBlocklist(blocklist(1, "www.gov.tw", "line.me", "scam165.shop")))
        val merged = repo.current()!!
        assertFalse("www.gov.tw" in merged.blockDomains)
        assertFalse("line.me" in merged.blockDomains)
        val msg = IncomingMessage(
            sourcePackage = "com.google.android.apps.messaging",
            title = "",
            text = "請至 https://line.me/x 或 https://www.gov.tw/a 查看",
            urls = emptyList(),
            postedAt = 0,
            hash = "h",
        )
        assertFalse(prefilter(msg, merged).flagged)
    }

    @Test
    fun blocklistDomainFlagsMessageWithoutKeyword() {
        val repo = repo(rulesWithDomains(2))
        repo.offerBlocklist(blocklist(1, "scam165.shop"))
        val msg = IncomingMessage(
            sourcePackage = "com.google.android.apps.messaging",
            title = "",
            text = "您的包裹在 https://pay.scam165.shop/x",
            urls = emptyList(),
            postedAt = 0,
            hash = "h",
        )
        val result = prefilter(msg, repo.current()!!)
        assertTrue(result.matchedRules.toString(), "block:pay.scam165.shop" in result.matchedRules)
    }

    @Test
    fun invalidOrOlderBlocklistIsIgnored() {
        val repo = repo(rulesWithDomains(2))
        assertNull(repo.offerBlocklist(""))
        assertNull(repo.offerBlocklist("<html>404</html>"))
        assertNull(repo.offerBlocklist(blocklist(0, "a.shop")))
        assertNull(repo.offerBlocklist("""{"version": 5, "blockDomains": []}"""))
        assertFalse(blocklistFile().exists())
        assertEquals(listOf("evil.example"), repo.current()!!.blockDomains)

        assertNotNull(repo.offerBlocklist(blocklist(2, "a.shop")))
        assertNull(repo.offerBlocklist(blocklist(2, "b.shop")))
        assertNull(repo.offerBlocklist(blocklist(1, "c.shop")))
        assertEquals(setOf("evil.example", "a.shop"), repo.current()!!.blockDomains.toSet())
    }

    @Test
    fun corruptBlocklistCacheIsIgnored() {
        blocklistFile().writeText("{broken")
        assertEquals(listOf("evil.example"), repo(rulesWithDomains(2)).current()!!.blockDomains)
    }
}
