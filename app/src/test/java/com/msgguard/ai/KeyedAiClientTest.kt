package com.msgguard.ai

import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.model.Verdict
import com.msgguard.model.VerdictLevel
import com.msgguard.model.VerdictSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyedAiClientTest {
    private val msg = IncomingMessage("pkg", "", "text", emptyList(), 0L, "h")
    private val pre = PrefilterResult(flagged = true, matchedRules = emptyList())

    private class Fake(val key: String) : AiClient {
        override suspend fun judge(msg: IncomingMessage, prefilter: PrefilterResult) =
            Verdict(VerdictLevel.SCAM, key, VerdictSource.AI)
    }

    @Test
    fun noKeyMeansNoAiCall() = runBlocking {
        var created = 0
        val client = KeyedAiClient({ null }, { created++; Fake(it) })
        assertNull(client.judge(msg, pre))
        assertEquals(0, created)
    }

    @Test
    fun reusesClientUntilKeyChanges() = runBlocking {
        var key: String? = "sk-a"
        val made = mutableListOf<String>()
        val client = KeyedAiClient({ key }, { made += it; Fake(it) })

        assertEquals("sk-a", client.judge(msg, pre)?.reason)
        assertEquals("sk-a", client.judge(msg, pre)?.reason)
        key = "sk-b"
        assertEquals("sk-b", client.judge(msg, pre)?.reason)
        key = null
        assertNull(client.judge(msg, pre))
        assertEquals(listOf("sk-a", "sk-b"), made)
    }
}
