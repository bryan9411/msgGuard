package com.msgguard.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
}
