package com.msgguard.ai

import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.model.Verdict

/**
 * Reads the key on every call so a key set (or cleared) on the device takes effect without restarting.
 * No key -> null, i.e. the caller keeps the rule verdict.
 */
class KeyedAiClient(
    private val keyProvider: () -> String?,
    private val factory: (String) -> AiClient = { OpenAiClient(apiKey = it) },
) : AiClient {
    @Volatile
    private var cached: Pair<String, AiClient>? = null

    override suspend fun judge(msg: IncomingMessage, prefilter: PrefilterResult): Verdict? {
        val key = keyProvider()?.takeIf { it.isNotBlank() } ?: return null
        val client = cached?.takeIf { it.first == key }?.second
            ?: factory(key).also { cached = key to it }
        return client.judge(msg, prefilter)
    }
}
