package com.msgguard.ai

import com.msgguard.model.Verdict
import com.msgguard.model.VerdictLevel
import com.msgguard.model.VerdictSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class TokenUsage(val inputTokens: Int, val outputTokens: Int)

/** Pure parsing of an OpenAI Responses API body. Never throws. */
object VerdictParser {
    private val json = Json { ignoreUnknownKeys = true }

    /** Full Responses API body -> Verdict, or null if missing/invalid. */
    fun parse(responseBody: String): Verdict? {
        val root = parseObject(responseBody) ?: return null
        val text = outputText(root) ?: return null
        return parseVerdictJson(text)
    }

    /** The model's structured output `{"level": "...", "reason": "..."}` -> Verdict. */
    fun parseVerdictJson(text: String): Verdict? {
        val obj = parseObject(text) ?: return null
        val levelName = obj["level"]?.primitiveOrNull() ?: return null
        val level = VerdictLevel.entries.firstOrNull { it.name == levelName } ?: return null
        val reason = obj["reason"]?.primitiveOrNull()?.trim().orEmpty()
        if (reason.isEmpty()) return null
        return Verdict(level = level, reason = reason, source = VerdictSource.AI)
    }

    fun parseUsage(responseBody: String): TokenUsage? {
        val usage = parseObject(responseBody)?.get("usage") as? JsonObject ?: return null
        val input = usage["input_tokens"]?.jsonPrimitive?.intOrNull ?: return null
        val output = usage["output_tokens"]?.jsonPrimitive?.intOrNull ?: return null
        return TokenUsage(input, output)
    }

    private fun outputText(root: JsonObject): String? {
        val output = root["output"] as? JsonArray ?: return null
        for (item in output) {
            val obj = item as? JsonObject ?: continue
            if (obj["type"]?.primitiveOrNull() != "message") continue
            val content = obj["content"] as? JsonArray ?: continue
            for (part in content) {
                val p = part as? JsonObject ?: continue
                if (p["type"]?.primitiveOrNull() == "output_text") {
                    return p["text"]?.primitiveOrNull()
                }
            }
        }
        return null
    }

    private fun parseObject(text: String): JsonObject? =
        runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()

    private fun kotlinx.serialization.json.JsonElement.primitiveOrNull(): String? =
        runCatching { jsonPrimitive.contentOrNull }.getOrNull()
}
