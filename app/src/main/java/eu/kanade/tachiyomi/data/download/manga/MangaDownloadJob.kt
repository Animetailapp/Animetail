package eu.kanade.tachiyomi.data.download.manga

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.lifecycle.asFlow
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.util.system.activeNetworkState
import eu.kanade.tachiyomi.util.system.notificationBuilder
import eu.kanade.tachiyomi.util.system.setForegroundSafely
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mihon.app.di.AppGraph
import mihon.core.metro.metroGraph
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.i18n.R
import kotlin.time.Duration.Companion.seconds

/**
 * This worker owns the lifecycle of the downloader: it starts the downloader and stops it when the
 * worker is stopped by the system or there's no suitable network available.
 */
class MangaDownloadJob(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var downloader: MangaDownloader

    @Inject private lateinit var downloadPreferences: DownloadPreferences

    init {
        graph.inject(this)
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = applicationContext.notificationBuilder(Notifications.CHANNEL_DOWNLOADER_PROGRESS) {
            setContentTitle(applicationContext.getString(R.string.download_notifier_downloader_title))
            setSmallIcon(android.R.drawable.stat_sys_download)
        }.build()
        return ForegroundInfo(
            Notifications.ID_DOWNLOAD_CHAPTER_PROGRESS,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }

    override suspend fun doWork(): Result {
        // After the app is updated or killed, WorkManager runs this job again before the queue is
        // restored. Starting with the queue still empty would end the job and leave it paused.
        downloader.awaitQueueRestored()

        var networkIssue = networkIssue()
        if (networkIssue != null) {
            downloader.stop(networkIssue)
            return Result.failure()
        }

        // Attached before starting, so a start requested meanwhile is left to this worker instead of replacing it
        val lease = supervision.attach()
        if (!downloader.startOrAdopt()) {
            supervision.detach(lease)
            return Result.failure()
        }

        try {
            setForegroundSafely()

            do {
                while (networkIssue == null && downloader.isRunning) {
                    delay(1.seconds)
                    networkIssue = networkIssue()
                }
            } while (networkIssue == null && !supervision.detachIfIdle(lease) { downloader.isRunning })
        } finally {
            // Once let go, the downloader may belong to the worker that replaced this one
            val stillSupervising = supervision.detach(lease)
            if (stillSupervising && downloader.isRunning && (networkIssue != null || isStopped)) {
                downloader.stop(networkIssue)
            }
        }

        return Result.success()
    }

    private fun networkIssue(): String? {
        val state = applicationContext.activeNetworkState()
        return when {
            !state.isOnline -> applicationContext.getString(R.string.download_notifier_no_network)

            downloadPreferences.downloadOnlyOverWifi.get() && !state.isWifi ->
                applicationContext.getString(R.string.download_notifier_text_only_wifi)

            else -> null
        }
    }

    companion object {
        /**
         * Starts the downloader, or takes over one that [MangaDownloadManager.startDownloads] started while this
         * worker was still starting up. Failing in that case would leave a running downloader without a worker.
         */
        internal fun MangaDownloader.startOrAdopt(): Boolean = start() || isRunning

        private const val TAG = "MangaDownloader"

        private val supervision = DownloadWorkerSupervision()

        /**
         * Starts [downloader] under the running worker, or enqueues a worker to start it. Replacing a worker that's
         * still supervising would let it stop the downloader the new one started.
         */
        fun start(context: Context, downloader: MangaDownloader) {
            if (!supervision.startSupervised { downloader.start() }) start(context)
        }

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<MangaDownloadJob>()
                .addTag(TAG)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(TAG, ExistingWorkPolicy.REPLACE, request)
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context)
                .cancelUniqueWork(TAG)
        }

        fun isRunning(context: Context): Boolean {
            return WorkManager.getInstance(context)
                .getWorkInfosForUniqueWork(TAG)
                .get()
                .let { list -> list.count { it.state == WorkInfo.State.RUNNING } == 1 }
        }

        fun isRunningFlow(context: Context): Flow<Boolean> {
            return WorkManager.getInstance(context)
                .getWorkInfosForUniqueWorkLiveData(TAG)
                .asFlow()
                .map { list -> list.count { it.state == WorkInfo.State.RUNNING } == 1 }
        }
    }
}
