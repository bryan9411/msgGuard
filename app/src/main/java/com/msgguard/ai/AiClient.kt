package com.msgguard.ai

import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.model.Verdict

/** AI second opinion on a message. Returns null on any failure so the caller falls back to the rule verdict. */
interface AiClient {
    suspend fun judge(msg: IncomingMessage, prefilter: PrefilterResult): Verdict?
}
