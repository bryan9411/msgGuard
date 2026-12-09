package com.msgguard.listener

import android.app.Notification
import android.os.Bundle

/** Title and body text pulled from a notification's extras. */
data class ExtractedText(val title: String, val text: String)

object NotificationTextExtractor {

    fun extract(notification: Notification): ExtractedText {
        val extras = notification.extras ?: return ExtractedText("", "")
        return combine(
            title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
            messages = messagingStyleTexts(extras),
        )
    }

    /** MessagingStyle stores each message as a Bundle with a "text" CharSequence. */
    private fun messagingStyleTexts(extras: Bundle): List<String> {
        @Suppress("DEPRECATION")
        val raw = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return emptyList()
        return raw.mapNotNull { (it as? Bundle)?.getCharSequence("text")?.toString() }
    }

    /**
     * Picks the most complete body: latest MessagingStyle message, then bigText, then text.
     * MessagingStyle carries the conversation history, so only the last message is new.
     * bigText usually holds the untruncated body; text may be cut off.
     */
    fun combine(
        title: String?,
        text: String?,
        bigText: String?,
        messages: List<String>,
    ): ExtractedText {
        val latestMessage = messages.lastOrNull { it.isNotBlank() }
        val body = when {
            latestMessage != null -> latestMessage
            !bigText.isNullOrBlank() -> bigText
            else -> text.orEmpty()
        }
        return ExtractedText(title = title.orEmpty().trim(), text = body.trim())
    }
}
