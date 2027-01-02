package eu.kanade.tachiyomi.data.download.anime

import android.app.PendingIntent
import android.content.Context
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.security.SecurityPreferences
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.notification.NotificationHandler
import eu.kanade.tachiyomi.data.notification.NotificationReceiver
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.util.lang.chop
import eu.kanade.tachiyomi.util.system.notificationBuilder
import eu.kanade.tachiyomi.util.system.notificationManager
import eu.kanade.tachiyomi.util.system.notify
import eu.kanade.tachiyomi.util.toSize
import tachiyomi.core.common.i18n.pluralStringResource
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import java.util.regex.Pattern

/**
 * DownloadNotifier is used to show notifications when downloading one or multiple chapters.
 *
 * Parallel downloads report from several threads while the builders are shared, so every method
 * that changes a builder is synchronized: building one mid-change threw and failed the download.
 *
 * @param context context of application
 */
@Inject
class AnimeDownloadNotifier(
    private val context: Context,
    private val preferences: SecurityPreferences,
) {

    private val progressNotificationBuilder by lazy {
        context.notificationBuilder(Notifications.CHANNEL_DOWNLOADER_PROGRESS) {
            setLargeIcon(BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher))
            setAutoCancel(false)
            setOnlyAlertOnce(true)
        }
    }

    private val errorNotificationBuilder by lazy {
        context.notificationBuilder(Notifications.CHANNEL_DOWNLOADER_ERROR) {
            setAutoCancel(false)
        }
    }

    /**
     * Status of download. Used for correct notification icon.
     */
    private var isDownloading = false

    /**
     * Shows a notification from this builder.
     *
     * @param id the id of the notification.
     */
    private fun NotificationCompat.Builder.show(id: Int) {
        context.notify(id, build())
    }

    /**
     * Dismiss the downloader's notification. Downloader error notifications use a different id, so
     * those can only be dismissed by the user.
     */
    fun dismissProgress() {
        context.notificationManager.cancel(Notifications.ID_DOWNLOAD_EPISODE_PROGRESS)
    }

    /**
     * Called when download progress changes.
     *
     * @param download download object containing download information.
     */
    @Synchronized
    fun onProgressChange(download: AnimeDownload) {
        with(progressNotificationBuilder) {
            if (!isDownloading) {
                setSmallIcon(android.R.drawable.stat_sys_download)
                clearActions()
                // Open download manager when clicked
                setContentIntent(
                    NotificationHandler.openAnimeDownloadManagerPendingActivity(context),
                )
                isDownloading = true
                // Pause action
                addAction(
                    R.drawable.ic_pause_24dp,
                    context.stringResource(AYMR.strings.action_stop),
                    NotificationReceiver.pauseAnimeDownloadsPendingBroadcast(context),
                )
                addAction(
                    R.drawable.ic_book_24dp,
                    context.stringResource(AYMR.strings.action_show_anime),
                    NotificationReceiver.openAnimeEntryPendingActivity(context, download.anime.id),
                )
            }

            val conversion = download.conversion
            val downloadingProgressText = if (conversion != null) {
                context.stringResource(TLMR.strings.download_converting_progress, (conversion * 100).toInt())
            } else if (download.progress == 0) {
                context.stringResource(AYMR.strings.downloading)
            } else {
                context.stringResource(AYMR.strings.episode_downloading_progress, download.progress)
            }

            if (preferences.hideNotificationContent().get()) {
                setContentTitle(downloadingProgressText)
                setContentText(null)
            } else {
                val title = download.anime.title.chop(15)
                val quotedTitle = Pattern.quote(title)
                val episode = download.episode.name.replaceFirst(
                    "$quotedTitle[\\s]*[-]*[\\s]*".toRegex(RegexOption.IGNORE_CASE),
                    "",
                )
                setContentTitle("$title - $episode".chop(30))
                setContentText(downloadingProgressText)
            }
            if (conversion != null) {
                setProgress(100, (conversion * 100).toInt(), false)
            } else if (download.progress == 0) {
                setProgress(100, download.progress, true)
            } else {
                setProgress(100, download.progress, false)
            }
            setOngoing(true)

            show(Notifications.ID_DOWNLOAD_EPISODE_PROGRESS)
        }
    }

    /**
     * Show notification when download is paused.
     */
    @Synchronized
    fun onPaused() {
        with(progressNotificationBuilder) {
            setContentTitle(context.stringResource(AYMR.strings.download_paused))
            setContentText(context.stringResource(AYMR.strings.download_notifier_download_paused_episodes))
            setSmallIcon(R.drawable.ic_pause_24dp)
            setProgress(0, 0, false)
            setOngoing(false)
            clearActions()
            // Open download manager when clicked
            setContentIntent(NotificationHandler.openAnimeDownloadManagerPendingActivity(context))
            // Resume action
            addAction(
                R.drawable.ic_play_arrow_24dp,
                context.stringResource(MR.strings.action_resume),
                NotificationReceiver.resumeAnimeDownloadsPendingBroadcast(context),
            )
            // Clear action
            addAction(
                R.drawable.ic_close_24dp,
                context.stringResource(MR.strings.action_cancel_all),
                NotificationReceiver.clearAnimeDownloadsPendingBroadcast(context),
            )

            show(Notifications.ID_DOWNLOAD_EPISODE_PROGRESS)
        }

        // Reset initial values
        isDownloading = false
    }

    /**
     *  Resets the state once downloads are completed.
     */
    @Synchronized
    fun onComplete() {
        dismissProgress()

        // Reset states to default
        isDownloading = false
    }

    /**
     * Lists the new episodes the library update queued once they have downloaded.
     *
     * @param downloads the downloaded episodes, in the order they finished.
     */
    @Synchronized
    fun onAutomaticDownloadsFinished(downloads: List<AnimeDownload>) {
        if (downloads.isEmpty()) return
        val hideContent = preferences.hideNotificationContent().get()
        val title = context.pluralStringResource(
            TLMR.plurals.notification_new_episodes_downloaded,
            downloads.size,
            downloads.size,
        )
        val lines = downloads.map {
            "${it.anime.title.chop(NOTIF_TITLE_MAX_LEN)} - ${it.episode.name.chop(NOTIF_EPISODE_MAX_LEN)}"
        }
        val anime = downloads.map { it.anime.id }.distinct().singleOrNull()

        context.notify(
            Notifications.ID_DOWNLOAD_EPISODE_AUTOMATIC_COMPLETE,
            Notifications.CHANNEL_NEW_CHAPTERS_EPISODES,
        ) {
            setContentTitle(title)
            setSmallIcon(android.R.drawable.stat_sys_download_done)
            if (!hideContent) {
                setContentText(lines.joinToString())
                setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            }
            setContentIntent(
                if (anime != null && !hideContent) {
                    NotificationReceiver.openAnimeEntryPendingActivity(context, anime)
                } else {
                    NotificationHandler.openAnimeDownloadManagerPendingActivity(context)
                },
            )
            setAutoCancel(true)
        }
    }

    /**
     * Called when the downloader receives a warning.
     *
     * @param reason the text to show.
     * @param timeout duration after which to automatically dismiss the notification.
     * @param animeId the id of the entry being warned about
     */
    @Synchronized
    fun onWarning(reason: String, timeout: Long? = null, contentIntent: PendingIntent? = null, animeId: Long? = null) {
        with(errorNotificationBuilder) {
            setContentTitle(context.stringResource(MR.strings.download_notifier_downloader_title))
            setStyle(NotificationCompat.BigTextStyle().bigText(reason))
            setSmallIcon(R.drawable.ic_warning_white_24dp)
            setAutoCancel(true)
            clearActions()
            setContentIntent(NotificationHandler.openAnimeDownloadManagerPendingActivity(context))
            if (animeId != null) {
                addAction(
                    R.drawable.ic_book_24dp,
                    context.stringResource(AYMR.strings.action_show_anime),
                    NotificationReceiver.openAnimeEntryPendingActivity(context, animeId),
                )
            }
            setProgress(0, 0, false)
            timeout?.let { setTimeoutAfter(it) }
            contentIntent?.let { setContentIntent(it) }

            show(Notifications.ID_DOWNLOAD_EPISODE_ERROR)
        }

        // Reset download information
        isDownloading = false
    }

    /**
     * Called when the downloader paused because the download storage is almost full.
     *
     * @param freeBytes the space left on the download storage.
     */
    @Synchronized
    fun onLowStorage(freeBytes: Long) {
        dismissProgress()
        with(errorNotificationBuilder) {
            setContentTitle(context.stringResource(TLMR.strings.download_low_storage_title))
            setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(context.stringResource(TLMR.strings.download_low_storage, freeBytes.toSize())),
            )
            setContentText(context.stringResource(TLMR.strings.download_low_storage, freeBytes.toSize()))
            setSmallIcon(R.drawable.ic_warning_white_24dp)
            setAutoCancel(true)
            clearActions()
            setProgress(0, 0, false)
            setContentIntent(NotificationHandler.openAnimeStoragePendingActivity(context))
            addAction(
                R.drawable.ic_play_arrow_24dp,
                context.stringResource(MR.strings.action_resume),
                NotificationReceiver.resumeAnimeDownloadsPendingBroadcast(context),
            )

            // Its own id, so that it can be dismissed once the downloads start again: tapping
            // Resume doesn't dismiss it like tapping the notification does
            show(Notifications.ID_DOWNLOAD_EPISODE_LOW_STORAGE)
        }

        isDownloading = false
    }

    /**
     * Dismisses the notification of [onLowStorage].
     */
    fun dismissLowStorage() {
        context.notificationManager.cancel(Notifications.ID_DOWNLOAD_EPISODE_LOW_STORAGE)
    }

    /**
     * Called when the downloader receives an error. It's shown as a separate notification to avoid
     * being overwritten.
     *
     * @param error string containing error information.
     * @param episode string containing episode title.
     * @param animeId the id of the entry that the error occurred on
     */
    @Synchronized
    fun onError(error: String? = null, episode: String? = null, animeTitle: String? = null, animeId: Long? = null) {
        // Create notification
        with(errorNotificationBuilder) {
            setContentTitle(
                animeTitle?.plus(": $episode") ?: context.stringResource(
                    MR.strings.download_notifier_downloader_title,
                ),
            )
            setContentText(error ?: context.stringResource(MR.strings.download_notifier_unknown_error))
            setSmallIcon(R.drawable.ic_warning_white_24dp)
            clearActions()
            setContentIntent(NotificationHandler.openAnimeDownloadManagerPendingActivity(context))
            if (animeId != null) {
                addAction(
                    R.drawable.ic_book_24dp,
                    context.stringResource(AYMR.strings.action_show_anime),
                    NotificationReceiver.openAnimeEntryPendingActivity(context, animeId),
                )
            }
            setProgress(0, 0, false)

            show(Notifications.ID_DOWNLOAD_EPISODE_ERROR)
        }

        // Reset download information
        isDownloading = false
    }
}

private const val NOTIF_TITLE_MAX_LEN = 45
private const val NOTIF_EPISODE_MAX_LEN = 30
