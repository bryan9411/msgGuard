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

/** Downloads the published rules.json once a day; [RuleRepository] decides whether to use it. */
class RuleUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val repo = MessageHandler.ruleRepository(applicationContext)
        val before = repo.current()?.version
        try {
            val text = http.newCall(Request.Builder().url(RULES_URL).build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "rules download http ${resp.code}; keeping v$before")
                    return@withContext Result.success()
                }
                val source = resp.body.source()
                source.request(MAX_BYTES + 1)
                if (source.buffer.size > MAX_BYTES) {
                    Log.w(TAG, "rules download too large; keeping v$before")
                    return@withContext Result.success()
                }
                source.buffer.readUtf8()
            }
            val accepted = repo.offer(text)
            if (accepted != null) {
                Log.i(TAG, "rules updated v$before -> v${accepted.version}")
            } else {
                Log.i(TAG, "rules download not newer or invalid; keeping v$before")
            }
            Result.success()
        } catch (e: IOException) {
            Log.w(TAG, "rules download failed; keeping v$before", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "MsgGuard"
        const val RULES_URL = "https://raw.githubusercontent.com/bryan9411/msgGuard/main/rules/rules.json"
        private const val MAX_BYTES = 1L shl 20
        private const val PERIODIC_NAME = "rule-update"
        private const val ONCE_NAME = "rule-update-now"

        private val http = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()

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
