package com.msgguard.update

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.msgguard.listener.MessageHandler
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Downloads the published rules.json and blocklist-165.json once a day; [RuleRepository] decides whether to use them. */
class RuleUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val repo = MessageHandler.ruleRepository(applicationContext)
        var retry = false

        val before = repo.current()?.version
        try {
            val text = download(RULES_URL, MAX_RULES_BYTES, "rules")
            when {
                text == null -> Log.i(TAG, "keeping rules v$before")
                repo.offer(text) != null -> Log.i(TAG, "rules updated v$before -> v${repo.current()?.version}")
                else -> Log.i(TAG, "rules download not newer or invalid; keeping v$before")
            }
        } catch (e: IOException) {
            Log.w(TAG, "rules download failed; keeping v$before", e)
            retry = true
        }

        val blockBefore = repo.blocklistVersion()
        try {
            val text = download(BLOCKLIST_URL, MAX_BLOCKLIST_BYTES, "blocklist")
            val accepted = text?.let(repo::offerBlocklist)
            when {
                text == null -> Log.i(TAG, "keeping blocklist v$blockBefore")
                accepted != null -> Log.i(
                    TAG,
                    "blocklist updated v$blockBefore -> v${accepted.version} " +
                        "(${accepted.blockDomains.size} domains, merged ${repo.current()?.blockDomains?.size})",
                )
                else -> Log.i(TAG, "blocklist download not newer or invalid; keeping v$blockBefore")
            }
        } catch (e: IOException) {
            Log.w(TAG, "blocklist download failed; keeping v$blockBefore", e)
            retry = true
        }

        if (retry) Result.retry() else Result.success()
    }

    /** Body text, or null on HTTP error / oversize (wait for the next daily run). Throws on network failure. */
    private fun download(url: String, maxBytes: Long, label: String): String? =
        http.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "$label download http ${resp.code}")
                return null
            }
            val source = resp.body.source()
            source.request(maxBytes + 1)
            if (source.buffer.size > maxBytes) {
                Log.w(TAG, "$label download too large")
                return null
            }
            source.buffer.readUtf8()
        }

    companion object {
        private const val TAG = "MsgGuard"
        const val RULES_URL = "https://raw.githubusercontent.com/bryan9411/msgGuard/main/rules/rules.json"
        const val BLOCKLIST_URL = "https://raw.githubusercontent.com/bryan9411/msgGuard/main/rules/blocklist-165.json"
        private const val MAX_RULES_BYTES = 1L shl 20
        private const val MAX_BLOCKLIST_BYTES = 8L shl 20
        private const val PERIODIC_NAME = "rule-update"
        private const val ONCE_NAME = "rule-update-now"

        private val http = OkHttpClient.Builder().callTimeout(120, TimeUnit.SECONDS).build()

        private val networkConstraint = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        /** Idempotent: keeps an already-scheduled daily job. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RuleUpdateWorker>(1, TimeUnit.DAYS)
                .setConstraints(networkConstraint)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        /** Runs one download as soon as the network allows (debug hook). */
        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<RuleUpdateWorker>()
                .setConstraints(networkConstraint)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(ONCE_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
