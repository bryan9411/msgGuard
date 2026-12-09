package com.msgguard.ai

import com.msgguard.model.Verdict
import com.msgguard.model.VerdictLevel
import com.msgguard.model.VerdictSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VerdictParserTest {
    private fun responseWith(outputText: String): String {
        val escaped = outputText.replace("\\", "\\\\").replace("\"", "\\\"")
        return """
            {
              "id": "resp_1",
              "object": "response",
              "output": [
                {"type": "reasoning", "id": "rs_1", "summary": []},
                {"type": "message", "role": "assistant", "content": [
                  {"type": "output_text", "text": "$escaped", "annotations": []}
                ]}
              ],
              "usage": {"input_tokens": 312, "output_tokens": 45, "total_tokens": 357}
            }
        """.trimIndent()
    }

    @Test
    fun scamVerdictParses() {
        val body = responseWith("""{"level":"SCAM","reason":"假冒物流要求點連結"}""")
        assertEquals(
            Verdict(VerdictLevel.SCAM, "假冒物流要求點連結", VerdictSource.AI),
            VerdictParser.parse(body),
        )
    }

    @Test
    fun usageParses() {
        val body = responseWith("""{"level":"SAFE","reason":"一般對話"}""")
        assertEquals(TokenUsage(312, 45), VerdictParser.parseUsage(body))
    }

    @Test
    fun unknownLevelReturnsNull() {
        assertNull(VerdictParser.parse(responseWith("""{"level":"DANGER","reason":"x"}""")))
    }

    @Test
    fun blankReasonReturnsNull() {
        assertNull(VerdictParser.parse(responseWith("""{"level":"SAFE","reason":"  "}""")))
    }

    @Test
    fun nonJsonOutputTextReturnsNull() {
        assertNull(VerdictParser.parse(responseWith("I cannot help with that")))
    }

    @Test
    fun missingMessageOutputReturnsNull() {
        assertNull(VerdictParser.parse("""{"output":[{"type":"reasoning","summary":[]}]}"""))
    }

    @Test
    fun malformedBodyReturnsNull() {
        assertNull(VerdictParser.parse("not json"))
        assertNull(VerdictParser.parse("[]"))
        assertNull(VerdictParser.parseUsage("{}"))
    }
}
