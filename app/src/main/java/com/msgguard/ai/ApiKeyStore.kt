package com.msgguard.ai

import android.content.Context
import androidx.core.content.edit

/**
 * The OpenAI key entered on this device. Kept in app-private storage (other apps cannot read it;
 * allowBackup=false keeps it out of cloud backups) instead of being compiled into the APK.
 */
object ApiKeyStore {
    private const val PREFS = "ai_settings"
    private const val KEY_OPENAI = "openai_api_key"

    fun get(context: Context): String? =
        prefs(context).getString(KEY_OPENAI, null)?.takeIf { it.isNotBlank() }

    fun set(context: Context, key: String) = prefs(context).edit { putString(KEY_OPENAI, key) }

    fun clear(context: Context) = prefs(context).edit { remove(KEY_OPENAI) }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
