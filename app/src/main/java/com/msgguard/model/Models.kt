package com.msgguard.model

import kotlinx.serialization.Serializable

/** A notification captured from an allowlisted app. Kept in memory only; never persisted. */
data class IncomingMessage(
    val sourcePackage: String,
    val title: String,
    val text: String,
    val urls: List<String>,
    val postedAt: Long,
    val hash: String,
)

data class PrefilterResult(
    val flagged: Boolean,
    val matchedRules: List<String>,
    /** Message has URLs and every one is under an allowDomain (T12 skips AI in that case). */
    val allUrlsAllowlisted: Boolean = false,
)

enum class VerdictLevel { SCAM, SUSPICIOUS, SAFE }

enum class VerdictSource { RULE, AI }

data class Verdict(
    val level: VerdictLevel,
    /** Short reason in Traditional Chinese. */
    val reason: String,
    val source: VerdictSource,
)

/** Stored on device for today only. Never contains message text. */
@Serializable
data class AlertRecord(
    val id: Long,
    val sourceApp: String,
    val time: Long,
    val level: VerdictLevel,
    val reason: String,
    val domain: String?,
    /** The user pressed "got it"; until then the bubble stays red. */
    val acknowledged: Boolean = false,
)
