package com.msgguard.pipeline

import com.msgguard.ai.AiClient
import com.msgguard.model.AlertRecord
import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.model.Verdict
import com.msgguard.model.VerdictLevel
import com.msgguard.model.VerdictSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScanPipelineTest {
    private class FakeAi(private val answer: Verdict?) : AiClient {
        var calls = 0
        override suspend fun judge(msg: IncomingMessage, prefilter: PrefilterResult): Verdict? {
            calls++
            return answer
        }
    }

    private class FakeNotifier : Notifier {
        val shown = mutableListOf<Verdict>()
        override fun show(msg: IncomingMessage, verdict: Verdict): Boolean {
            shown += verdict
            return true
        }
    }

    private val msg = IncomingMessage(
        sourcePackage = "com.google.android.apps.messaging",
        title = "0912345678",
        text = "您的包裹地址有誤，請至 https://post-tw.top/x 更新",
        urls = listOf("https://post-tw.top/x"),
        postedAt = 0L,
        hash = "h",
    )

    private val flagged = PrefilterResult(
        flagged = true,
        matchedRules = listOf("riskyTld:post-tw.top", "keyword:包裹地址有誤"),
    )

    private val aiScam = Verdict(VerdictLevel.SCAM, "冒充郵局要求點連結", VerdictSource.AI)

    private fun run(ai: FakeAi, prefilter: PrefilterResult): Pair<Verdict?, FakeNotifier> {
        val notifier = FakeNotifier()
        val result = runBlocking { ScanPipeline(ai, notifier).process(msg, prefilter) }
        return result to notifier
    }

    @Test
    fun notFlagged_stopsWithoutAi() {
        val ai = FakeAi(aiScam)
        val (result, notifier) = run(ai, PrefilterResult(flagged = false, matchedRules = emptyList()))
        assertNull(result)
        assertEquals(0, ai.calls)
        assertEquals(0, notifier.shown.size)
    }

    @Test
    fun allowlistedUrlsWithoutKeyword_stopsWithoutAi() {
        val ai = FakeAi(aiScam)
        val prefilter = PrefilterResult(
            flagged = true,
            matchedRules = listOf("shortener:reurl.cc"),
            allUrlsAllowlisted = true,
        )
        val (result, notifier) = run(ai, prefilter)
        assertNull(result)
        assertEquals(0, ai.calls)
        assertEquals(0, notifier.shown.size)
    }

    @Test
    fun allowlistedUrlsWithKeyword_stillAsksAi() {
        val ai = FakeAi(aiScam)
        val prefilter = PrefilterResult(
            flagged = true,
            matchedRules = listOf("keyword:帳戶異常"),
            allUrlsAllowlisted = true,
        )
        val (result, notifier) = run(ai, prefilter)
        assertEquals(aiScam, result)
        assertEquals(1, ai.calls)
        assertEquals(listOf(aiScam), notifier.shown)
    }

    @Test
    fun aiSafe_noNotification() {
        val ai = FakeAi(Verdict(VerdictLevel.SAFE, "官方宣導訊息", VerdictSource.AI))
        val (result, notifier) = run(ai, flagged)
        assertNull(result)
        assertEquals(1, ai.calls)
        assertEquals(0, notifier.shown.size)
    }

    @Test
    fun aiNull_notifiesRuleVerdictAsSuspicious() {
        val ai = FakeAi(null)
        val (result, notifier) = run(ai, flagged)
        assertEquals(1, ai.calls)
        assertEquals(1, notifier.shown.size)
        val shown = notifier.shown.single()
        assertEquals(VerdictLevel.SUSPICIOUS, shown.level)
        assertEquals(VerdictSource.RULE, shown.source)
        assertEquals("網址 post-tw.top 使用詐騙常見網域；含詐騙常見用語「包裹地址有誤」", shown.reason)
        assertEquals(shown, result)
    }

    @Test
    fun aiScam_notifiesWithAiReason() {
        val ai = FakeAi(aiScam)
        val (result, notifier) = run(ai, flagged)
        assertEquals(1, ai.calls)
        assertEquals(listOf(aiScam), notifier.shown)
        assertEquals(aiScam, result)
    }

    @Test
    fun shownWarning_isRecordedWithoutText_skippedOnesAreNot() {
        val recorded = mutableListOf<AlertRecord>()
        val notifier = FakeNotifier()
        runBlocking {
            ScanPipeline(FakeAi(aiScam), notifier) { recorded += it }.process(msg, flagged)
            ScanPipeline(FakeAi(Verdict(VerdictLevel.SAFE, "ok", VerdictSource.AI)), notifier) { recorded += it }
                .process(msg, flagged)
        }
        val alert = recorded.single()
        assertEquals(msg.sourcePackage, alert.sourceApp)
        assertEquals(msg.postedAt, alert.time)
        assertEquals(VerdictLevel.SCAM, alert.level)
        assertEquals(aiScam.reason, alert.reason)
        assertEquals("post-tw.top", alert.domain)
    }
}
