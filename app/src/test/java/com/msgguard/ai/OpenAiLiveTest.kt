package com.msgguard.ai

import com.msgguard.BuildConfig
import com.msgguard.model.IncomingMessage
import com.msgguard.model.RuleSet
import com.msgguard.model.VerdictLevel
import com.msgguard.rules.UrlExtractor
import com.msgguard.rules.prefilter
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Hits the real OpenAI API. Runs only with:
 *   ./gradlew :app:testDebugUnitTest --tests "com.msgguard.ai.OpenAiLiveTest" -PliveAi [-PaiModel=<id>]
 * and OPENAI_API_KEY set in local.properties.
 */
class OpenAiLiveTest {
    @Test
    fun liveVerdictAccuracyAndLatency() {
        assumeTrue("set -PliveAi to run", System.getProperty("liveAi") == "true")
        assumeTrue("OPENAI_API_KEY missing", BuildConfig.OPENAI_API_KEY.isNotBlank())

        val model = System.getProperty("aiModel") ?: OpenAiClient.DEFAULT_MODEL
        val client = OpenAiClient(BuildConfig.OPENAI_API_KEY, model)

        val rules = RuleSet.parse(File("src/main/assets/rules.json").readText())!!
        val samples = LIVE_AI_SAMPLES
        var correct = 0
        val misses = mutableListOf<String>()
        var maxLatency = 0L
        var totalIn = 0
        var totalOut = 0
        for (s in samples) {
            // Same input the app sends: PromptBuilder over the prefilter result.
            val msg = IncomingMessage("live", "", s.text, UrlExtractor.extract(s.text), 0L, "")
            val r = client.judgeInput(PromptBuilder.build(msg, prefilter(msg, rules)))
            val predictedScam = r.verdict?.level?.let { it != VerdictLevel.SAFE }
            if (predictedScam == s.isScam) correct++ else misses += "expectScam=${s.isScam} got=${r.verdict} :: ${s.text}"
            maxLatency = maxOf(maxLatency, r.latencyMs)
            totalIn += r.usage?.inputTokens ?: 0
            totalOut += r.usage?.outputTokens ?: 0
            println("[$model] http=${r.httpCode} ${r.latencyMs}ms ${r.usage} expectScam=${s.isScam} -> ${r.verdict}")
        }
        println(
            "[$model] correct=$correct/${samples.size} maxLatency=${maxLatency}ms " +
                "avgIn=${totalIn / samples.size} avgOut=${totalOut / samples.size}",
        )
        misses.forEach { println("[$model] MISS $it") }
        // Scams must never be missed: require 100%.
        assertTrue("accuracy $correct/${samples.size}", correct == samples.size)
        assertTrue("max latency ${maxLatency}ms", maxLatency < 8_000)
    }
}
