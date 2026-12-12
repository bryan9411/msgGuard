package com.msgguard.listener

/** Apps whose notifications are scanned, with the zh-TW name shown in warnings. */
object AppAllowlist {
    private val apps = mapOf(
        "jp.naver.line.android" to "LINE",
        // SMS: Google Messages (T02 Findings), Samsung Messages (preinstalled), AOSP Messaging.
        "com.google.android.apps.messaging" to "簡訊",
        "com.samsung.android.messaging" to "簡訊",
        "com.android.mms" to "簡訊",
        "com.facebook.orca" to "Messenger",
        "com.whatsapp" to "WhatsApp",
        "com.whatsapp.w4b" to "WhatsApp Business",
        "com.google.android.gm" to "Gmail",
        "com.microsoft.office.outlook" to "Outlook",
        "com.yahoo.mobile.client.android.mail" to "Yahoo 信箱",
    )

    /** Names for display, each once. */
    val displayNames: List<String> = apps.values.distinct()

    fun isAllowed(packageName: String): Boolean = packageName in apps

    fun displayName(packageName: String): String = apps[packageName] ?: packageName
}
