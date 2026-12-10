package com.msgguard.model

import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Rules shared by the bundled asset and the daily downloaded rules.json. */
@Serializable
data class RuleSet(
    val version: Int,
    val allowDomains: List<String> = emptyList(),
    val blockDomains: List<String> = emptyList(),
    val riskyTlds: List<String> = emptyList(),
    val shortenerDomains: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val updatedAt: String = "",
) {
    /** Normalised [blockDomains] for O(labels) lookup; not serialized (delegated property). */
    val blockDomainSet: Set<String> by lazy {
        blockDomains.mapTo(HashSet(blockDomains.size * 2)) { it.lowercase().trimEnd('.') }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Returns null when the JSON is malformed or `version` is missing. */
        fun parse(text: String): RuleSet? =
            try {
                json.decodeFromString(serializer(), text)
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}
