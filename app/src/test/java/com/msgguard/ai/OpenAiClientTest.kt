package com.msgguard.ai

import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.model.VerdictLevel
import com.msgguard.model.VerdictSource
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class OpenAiClientTest {
    private val msg = IncomingMessage(
        sourcePackage = "com.google.android.apps.messaging",
        title = "王小明",
        text = "您的包裹地址有誤，請至 https://post-tw.top 更新",
        urls = listOf("https://post-tw.top"),
        postedAt = 0L,
        hash = "h",
    )
    private val prefilter = PrefilterResult(true, listOf("riskyTld:post-tw.top"))

    private fun client(timeoutMs: Long = 8_000L, interceptor: Interceptor) = OpenAiClient(
        apiKey = "test-key",
        timeoutMs = timeoutMs,
        http = OkHttpClient.Builder().addInterceptor(interceptor).build(),
    )

    private fun respond(code: Int, body: String) = Interceptor { chain ->
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("fake")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun okBody(verdictJson: String) = buildJsonObject {
        put("output", buildJsonArray {
            add(buildJsonObject {
                put("type", "message")
                put("content", buildJsonArray {
                    add(buildJsonObject {
                        put("type", "output_text")
                        put("text", verdictJson)
                    })
                })
            })
        })
    }.toString()

    @Test
    fun validResponseGivesAiVerdict() = runBlocking {
        val v = client(interceptor = respond(200, okBody("""{"level":"SCAM","reason":"假冒郵局要求點連結"}""")))
            .judge(msg, prefilter)
        assertEquals(VerdictLevel.SCAM, v?.level)
        assertEquals(VerdictSource.AI, v?.source)
        assertEquals("假冒郵局要求點連結", v?.reason)
    }

    @Test
    fun serverErrorGivesNull() = runBlocking {
        assertNull(client(interceptor = respond(500, """{"error":"boom"}""")).judge(msg, prefilter))
    }

    @Test
    fun malformedBodyGivesNull() = runBlocking {
        assertNull(client(interceptor = respond(200, "not json")).judge(msg, prefilter))
        assertNull(client(interceptor = respond(200, okBody("""{"level":"MAYBE","reason":"x"}"""))).judge(msg, prefilter))
    }

    @Test
    fun networkTimeoutGivesNull() = runBlocking {
        assertNull(client(interceptor = { throw SocketTimeoutException("timeout") }).judge(msg, prefilter))
    }

    @Test
    fun slowServerIsAbandonedAtTotalTimeout() = runBlocking {
        val slow = Interceptor { chain ->
            Thread.sleep(3_000)
            respond(200, okBody("""{"level":"SAFE","reason":"ok"}""")).intercept(chain)
        }
        val start = System.nanoTime()
        val v = client(timeoutMs = 200, interceptor = slow).judge(msg, prefilter)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000
        assertNull(v)
        assertTrue("took ${elapsedMs}ms", elapsedMs < 2_000)
    }

    @Test
    fun requestCarriesPromptButNotSender() = runBlocking {
        var sent = ""
        val capture = Interceptor { chain ->
            sent = Buffer().also { chain.request().body!!.writeTo(it) }.readUtf8()
            respond(200, okBody("""{"level":"SAFE","reason":"ok"}""")).intercept(chain)
        }
        client(interceptor = capture).judge(msg, prefilter)
        val input = Json.parseToJsonElement(sent).let { (it as kotlinx.serialization.json.JsonObject)["input"].toString() }
        assertTrue(input.contains("您的包裹地址有誤"))
        assertFalse(sent.contains("王小明"))
        assertTrue(sent.contains("\"store\":false"))
    }

    @Test
    fun defaultTimeoutIsEightSeconds() {
        assertEquals(8_000L, OpenAiClient.TIMEOUT_MS)
    }
}
