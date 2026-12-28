package eu.kanade.tachiyomi.data.connections.discord.log

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.util.system.workManager
import mihon.app.di.appGraph
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** Sends the summary of the week to the Discord channel every Sunday. */
class DiscordSummaryJob(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val sent = applicationContext.appGraph.discordActivityLog.sendWeeklySummary()
        return if (sent || runAttemptCount >= MAX_RETRIES) Result.success() else Result.retry()
    }

    companion object {
        private const val TAG = "DiscordSummary"
        private const val MAX_RETRIES = 3

        fun setupTask(context: Context, enabled: Boolean) {
            if (!enabled) {
                context.workManager.cancelUniqueWork(TAG)
                return
            }
            val request = PeriodicWorkRequestBuilder<DiscordSummaryJob>(7, TimeUnit.DAYS)
                .setInitialDelay(timeUntilNextSummary(ZonedDateTime.now()).toMinutes(), TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .addTag(TAG)
                .build()
            context.workManager
                .enqueueUniquePeriodicWork(TAG, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
        }
    }
}
