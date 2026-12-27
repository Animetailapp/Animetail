// AM (DISCORD) -->

// Taken from Animiru. Thank you Quickdev for permission!

package eu.kanade.tachiyomi.data.connections.discord

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.notification.NotificationReceiver
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.util.system.notificationBuilder
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Job
import mihon.app.di.appGraph
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.category.model.Category
import kotlin.math.ceil
import kotlin.math.floor

class DiscordRPCService : Service() {

    private val appGraph by lazy { applicationContext.appGraph }
    private val scope get() = appGraph.coroutineScope
    private var connectionJob: Job? = null

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        isRunning = true
        // Initialize the native SDK if not already done
        if (!DiscordRpcManager.isInitialized()) {
            DiscordRpcManager.init(applicationContext)
        }

        // Get stored OAuth token for the native SDK
        val effectiveToken = DiscordTokenStore.retrieve()
        val effectiveRefreshToken = DiscordTokenStore.retrieveRefreshToken()

        val hasSession = !effectiveToken.isNullOrBlank() || !effectiveRefreshToken.isNullOrBlank()

        if (hasSession || DiscordRpcManager.canUseDiscordApp(this)) {
            if (!hasSession) {
                DiscordRpcManager.useDiscordApp()
            } else if (!DiscordRpcManager.isAuthorized()) {
                DiscordRpcManager.reconnectWithToken(effectiveToken ?: "")
            }

            // Listen for connection ready state and update RPC automatically when established
            connectionJob = scope.launchIO {
                DiscordRpcManager.connectionStatus.collect { status ->
                    if (status == DiscordRpcManager.Status.Connected) {
                        try {
                            when (currentScreen) {
                                DiscordScreen.VIDEO -> {
                                    val data = activePlayerData ?: PlayerData()
                                    setAnimeScreen(this@DiscordRPCService, currentScreen, data)
                                }

                                DiscordScreen.MANGA -> {
                                    val data = activeReaderData ?: ReaderData()
                                    setMangaScreen(this@DiscordRPCService, currentScreen, data)
                                }

                                else -> {
                                    setScreen(this@DiscordRPCService, currentScreen)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error updating presence on connection ready: ${e.message}", e)
                        }
                    } else if (status == DiscordRpcManager.Status.Disconnected) {
                        ensureTokenValid()
                    }
                }
            }
            notification(this)
        } else {
            appGraph.connectionsPreferences.enableDiscordRPC().set(false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val effectiveToken = DiscordTokenStore.retrieve()
        val effectiveRefreshToken = DiscordTokenStore.retrieveRefreshToken()
        if (!effectiveToken.isNullOrBlank() || !effectiveRefreshToken.isNullOrBlank()) {
            if (!DiscordRpcManager.isAuthorized() || DiscordTokenStore.isExpired()) {
                DiscordRpcManager.reconnectWithToken(effectiveToken ?: "")
            }
        }
        // App starts it again when it comes to the foreground. The system would do it in the background, where a
        // foreground service isn't allowed to start.
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        connectionJob?.cancel()
        NotificationReceiver.dismissNotification(this, Notifications.ID_DISCORD_RPC)
        DiscordRpcManager.destroy()
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? {
        return null
    }

    private fun notification(context: Context) {
        val builder = context.notificationBuilder(Notifications.CHANNEL_DISCORD_RPC) {
            setLargeIcon(BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher))
            setSmallIcon(R.drawable.ic_discord_24dp)
            setContentText(context.resources.getString(R.string.pref_discord_rpc))
            setAutoCancel(false)
            setOngoing(true)
            setUsesChronometer(true)
        }

        try {
            startForeground(Notifications.ID_DISCORD_RPC, builder.build())
        } catch (e: IllegalStateException) {
            // The app went to the background before the service was created
            Log.w(TAG, "Not allowed to start in the foreground", e)
            stopSelf()
        }
    }

    companion object {

        private val handler = Handler(Looper.getMainLooper())

        @Volatile
        private var isRunning = false

        private val playbackScreens = setOf(DiscordScreen.VIDEO, DiscordScreen.MANGA)

        fun start(context: Context) {
            if (isIdleHidden(context, currentScreen)) return
            handler.removeCallbacksAndMessages(null)
            if (context.appGraph.connectionsPreferences.enableDiscordRPC().get()) {
                since = System.currentTimeMillis()
                context.startService(Intent(context, DiscordRPCService::class.java))
            }
        }

        fun stop(context: Context, delay: Long = 30000L) {
            handler.postDelayed(
                { context.stopService(Intent(context, DiscordRPCService::class.java)) },
                delay,
            )
        }

        /** Whether [screen] stays out of Discord because the user only wants to show what they watch or read. */
        private fun isIdleHidden(context: Context, screen: DiscordScreen): Boolean {
            return screen !in playbackScreens &&
                context.appGraph.connectionsPreferences.discordOnlyDuringPlayback().get()
        }

        private fun isHiddenOn(context: Context, screen: DiscordScreen, incognito: Boolean = false): Boolean {
            val preferences = context.appGraph.connectionsPreferences
            val showsMedia = when (screen) {
                DiscordScreen.VIDEO -> !isHiddenByPause && preferences.discordShowAnime().get()
                DiscordScreen.MANGA -> preferences.discordShowManga().get()
                else -> return isIdleHidden(context, screen)
            }
            return !showsMedia || (incognito && preferences.discordHideIncognitoActivity().get())
        }

        private fun startForPlayback(context: Context) {
            if (isRunning) handler.removeCallbacksAndMessages(null) else start(context)
        }

        // Kept so that a reconnection doesn't show the activity again while the video is still paused
        private var isHiddenByPause = false

        /** Hides the activity of a video paused for a while. The next [setPlayerActivity] shows it again. */
        internal fun hideWhilePaused(context: Context) {
            isHiddenByPause = true
            hidePresence(context)
        }

        private fun hidePresence(context: Context) {
            DiscordRpcManager.clear()
            // Otherwise it stays connected, to show the menus again when the player or the reader closes
            if (context.appGraph.connectionsPreferences.discordOnlyDuringPlayback().get()) stop(context)
        }

        private var since = 0L

        internal var lastUsedScreen = DiscordScreen.APP
            set(value) {
                field = if ((
                        value == DiscordScreen.VIDEO ||
                            value == DiscordScreen.MANGA
                        ) ||
                    value == DiscordScreen.WEBVIEW
                ) {
                    field
                } else {
                    value
                }
            }

        internal var currentScreen = DiscordScreen.APP

        private var activePlayerData: PlayerData? = null
        private var activeReaderData: ReaderData? = null

        private const val MP_PREFIX = "mp:"
        private const val TAG = "DiscordRPCService"
        private var lastRefreshAttempt = 0L

        internal suspend fun ensureTokenValid() {
            if (DiscordTokenStore.isExpired() && !DiscordTokenStore.retrieveRefreshToken().isNullOrBlank()) {
                val now = System.currentTimeMillis()
                if (now - lastRefreshAttempt > 60_000L) {
                    lastRefreshAttempt = now
                    Log.i(TAG, "Token is expired or close to expiry, attempting refresh in background...")
                    withIOContext {
                        if (DiscordRpcManager.refreshAccessTokenSync()) {
                            val newToken = DiscordRpcManager.getAccessToken()
                            if (newToken != null) {
                                DiscordRpcManager.reconnectWithToken(newToken)
                            }
                        }
                    }
                }
            }
        }

        /**
         * Sets the appropriate screen (anime or manga) based on the last used screen context
         */
        internal suspend fun setScreen(context: Context, discordScreen: DiscordScreen) {
            if (!context.appGraph.connectionsPreferences.enableDiscordRPC().get()) return
            ensureTokenValid()
            currentScreen = discordScreen
            if (discordScreen != DiscordScreen.VIDEO && discordScreen != DiscordScreen.MANGA &&
                discordScreen != DiscordScreen.WEBVIEW
            ) {
                lastUsedScreen = discordScreen
                activePlayerData = null
                activeReaderData = null
            }
            if (isHiddenOn(context, discordScreen)) return hidePresence(context)
            if (!DiscordRpcManager.isReady()) return
            when (lastUsedScreen) {
                DiscordScreen.VIDEO -> {
                    setAnimeScreen(context, discordScreen)
                }

                DiscordScreen.MANGA -> {
                    setMangaScreen(context, discordScreen)
                }

                else -> {
                    setAnimeScreen(context, discordScreen)
                }
            }
        }

        internal suspend fun setAnimeScreen(
            context: Context,
            discordScreen: DiscordScreen,
            playerData: PlayerData = PlayerData(),
        ) {
            if (!context.appGraph.connectionsPreferences.enableDiscordRPC().get()) return
            ensureTokenValid()
            currentScreen = discordScreen
            if (discordScreen == DiscordScreen.VIDEO) {
                activePlayerData = playerData
                activeReaderData = null
            } else if (discordScreen != DiscordScreen.MANGA && discordScreen != DiscordScreen.WEBVIEW) {
                lastUsedScreen = discordScreen
                activePlayerData = null
                activeReaderData = null
            }

            if (isHiddenOn(context, discordScreen, playerData.incognitoMode)) return hidePresence(context)
            if (!DiscordRpcManager.isReady()) return
            updateDiscordRPC(context, playerData, discordScreen)
        }

        private suspend fun updateDiscordRPC(
            context: Context,
            playerData: PlayerData,
            discordScreen: DiscordScreen,
            sinceTime: Long = since,
        ) {
            val appName = context.getString(R.string.app_name)

            val connectionsPreferences = context.appGraph.connectionsPreferences
            val customMessage = connectionsPreferences.discordCustomMessage().get()
            val showProgress = connectionsPreferences.discordShowProgress().get()
            val showTimestamp = connectionsPreferences.discordShowTimestamp().get()
            val showButtons = connectionsPreferences.discordShowButtons().get()
            val showDownloadButton = connectionsPreferences.discordShowDownloadButton().get()
            val showDiscordButton = connectionsPreferences.discordShowDiscordButton().get()

            val isPaused = playerData.pausedAt != null
            val name = appName
            val details = sanitizeField(
                when {
                    customMessage.isNotBlank() -> customMessage
                    playerData.animeTitle != null -> playerData.animeTitle
                    else -> context.getString(discordScreen.details)
                },
            )

            val state = sanitizeField(
                when {
                    !showProgress -> null
                    playerData.episodeNumber != null -> playerData.episodeNumber
                    else -> context.getString(discordScreen.text)
                }.withPause(context, playerData.pausedAt.takeIf { showTimestamp }, isPaused),
            )

            val imageUrl = playerData.thumbnailUrl.takeUnless { it.isNullOrBlank() } ?: discordScreen.imageUrl

            val startTimestamp = if (showTimestamp && !isPaused) {
                (playerData.startTimestamp ?: since) / 1000L
            } else {
                0L
            }

            val endTimestamp = if (showTimestamp && !isPaused) {
                playerData.endTimestamp?.let { it / 1000L }
            } else {
                null
            }

            val trackerLink = playerData.trackerLink.takeIf { showButtons }
            val button1Label = trackerLink?.label(context)
                ?: DOWNLOAD_BUTTON_LABEL.takeIf { showButtons && showDownloadButton }
            val button1Url = trackerLink?.url
                ?: DOWNLOAD_BUTTON_URL.takeIf { showButtons && showDownloadButton }
            val button2Label = if (showButtons && showDiscordButton) DISCORD_BUTTON_LABEL else null
            val button2Url = if (showButtons && showDiscordButton) DISCORD_BUTTON_URL else null

            val largeImage = imageUrl
            val smallImage = DiscordScreen.APP.imageUrl

            DiscordRpcManager.setActivity(
                DiscordNativeActivity(
                    activityType = DiscordNativeActivity.TYPE_WATCHING,
                    name = name,
                    details = details,
                    state = state,
                    startTimestamp = startTimestamp,
                    endTimestamp = endTimestamp,
                    showDetailsInStatus = playerData.animeTitle != null &&
                        connectionsPreferences.discordTitleInStatus().get(),
                    largeImage = largeImage,
                    largeText = name,
                    smallImage = smallImage,
                    smallText = context.getString(DiscordScreen.APP.text),
                    button1Label = button1Label,
                    button1Url = button1Url,
                    button2Label = button2Label,
                    button2Url = button2Url,
                ),
            )
        }

        internal suspend fun setMangaScreen(
            context: Context,
            discordScreen: DiscordScreen,
            readerData: ReaderData = ReaderData(),
        ) {
            if (!context.appGraph.connectionsPreferences.enableDiscordRPC().get()) return
            ensureTokenValid()
            currentScreen = discordScreen
            if (discordScreen == DiscordScreen.MANGA) {
                activeReaderData = readerData
                activePlayerData = null
            } else if (discordScreen != DiscordScreen.VIDEO && discordScreen != DiscordScreen.WEBVIEW) {
                lastUsedScreen = discordScreen
                activeReaderData = null
                activePlayerData = null
            }
            if (isHiddenOn(context, discordScreen, readerData.incognitoMode)) return hidePresence(context)
            if (!DiscordRpcManager.isReady()) return
            updateDiscordRPC(context, readerData, discordScreen)
        }

        private suspend fun updateDiscordRPC(
            context: Context,
            readerData: ReaderData,
            discordScreen: DiscordScreen,
            sinceTime: Long = since,
        ) {
            val appName = context.getString(R.string.app_name)
            val connectionsPreferences = context.appGraph.connectionsPreferences
            val name = appName
            val details = sanitizeField(readerData.mangaTitle ?: context.getString(discordScreen.details))
            val state = sanitizeField(readerData.chapterNumber ?: context.getString(discordScreen.text))
            val imageUrl = readerData.thumbnailUrl.takeUnless { it.isNullOrBlank() } ?: discordScreen.imageUrl

            val showTimestamp = connectionsPreferences.discordShowTimestamp().get()
            val showButtons = connectionsPreferences.discordShowButtons().get()
            val showDownloadButton = connectionsPreferences.discordShowDownloadButton().get()
            val showDiscordButton = connectionsPreferences.discordShowDiscordButton().get()

            val trackerLink = readerData.trackerLink.takeIf { showButtons }
            val button1Label = trackerLink?.label(context)
                ?: DOWNLOAD_BUTTON_LABEL.takeIf { showButtons && showDownloadButton }
            val button1Url = trackerLink?.url
                ?: DOWNLOAD_BUTTON_URL.takeIf { showButtons && showDownloadButton }
            val button2Label = if (showButtons && showDiscordButton) DISCORD_BUTTON_LABEL else null
            val button2Url = if (showButtons && showDiscordButton) DISCORD_BUTTON_URL else null

            val largeImage = imageUrl
            val smallImage = DiscordScreen.APP.imageUrl

            DiscordRpcManager.setActivity(
                DiscordNativeActivity(
                    activityType = DiscordNativeActivity.TYPE_WATCHING,
                    name = name,
                    details = details,
                    state = state,
                    startTimestamp = if (showTimestamp) sinceTime / 1000L else 0L,
                    showDetailsInStatus = readerData.mangaTitle != null &&
                        connectionsPreferences.discordTitleInStatus().get(),
                    largeImage = largeImage,
                    largeText = name,
                    smallImage = smallImage,
                    smallText = context.getString(DiscordScreen.APP.text),
                    button1Label = button1Label,
                    button1Url = button1Url,
                    button2Label = button2Label,
                    button2Url = button2Url,
                ),
            )
        }

        @Suppress("SwallowedException", "TooGenericExceptionCaught", "CyclomaticComplexMethod")
        internal suspend fun setPlayerActivity(
            context: Context,
            playerData: PlayerData = PlayerData(),
        ) {
            if (!context.appGraph.connectionsPreferences.enableDiscordRPC().get()) return
            if (playerData.animeId == null) return
            isHiddenByPause = false

            try {
                val categories = getAnimeCategories(context, playerData.animeId)
                val discordIncognito = isIncognito(context, categories, playerData.incognitoMode)

                val animeTitle = playerData.animeTitle.takeUnless { discordIncognito }
                val episodeNumber = getFormattedEpisodeNumber(context, playerData, discordIncognito)
                val (startTime, end) = getTimestamps(playerData)
                val animeThumbnail = if (discordIncognito) {
                    null
                } else {
                    playerData.thumbnailUrl.takeUnless {
                        it.isNullOrBlank()
                    }
                }

                val data = PlayerData(
                    incognitoMode = discordIncognito,
                    animeId = playerData.animeId,
                    animeTitle = animeTitle,
                    episodeNumber = episodeNumber,
                    thumbnailUrl = animeThumbnail,
                    startTimestamp = startTime,
                    endTimestamp = end,
                    pausedAt = playerData.pausedAt,
                    trackerLink = if (discordIncognito) null else getAnimeTrackerLink(context, playerData.animeId),
                )

                // Update current state
                currentScreen = DiscordScreen.VIDEO
                activePlayerData = data
                activeReaderData = null
                if (!isHiddenOn(context, DiscordScreen.VIDEO, data.incognitoMode)) startForPlayback(context)

                if (!DiscordRpcManager.isReady()) return

                withIOContext {
                    setAnimeScreen(
                        context = context,
                        discordScreen = DiscordScreen.VIDEO,
                        playerData = data,
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error setting player activity: ${e.message}", e)
            }
        }

        @Suppress("SwallowedException", "TooGenericExceptionCaught", "CyclomaticComplexMethod")
        internal suspend fun setReaderActivity(
            context: Context,
            readerData: ReaderData = ReaderData(),
        ) {
            if (!context.appGraph.connectionsPreferences.enableDiscordRPC().get()) return
            if (readerData.mangaId == null) return
            try {
                val categories = getMangaCategories(context, readerData.mangaId)
                val discordIncognito = isIncognito(context, categories, readerData.incognitoMode)

                val mangaTitle = readerData.mangaTitle.takeUnless { discordIncognito }
                val chapterNumber = getFormattedChapterNumber(context, readerData, discordIncognito)
                val mangaThumbnail = if (discordIncognito) {
                    null
                } else {
                    readerData.thumbnailUrl.takeUnless {
                        it.isNullOrBlank()
                    }
                }

                val data = ReaderData(
                    incognitoMode = discordIncognito,
                    mangaId = readerData.mangaId,
                    mangaTitle = mangaTitle,
                    chapterProgress = readerData.chapterProgress,
                    chapterNumber = chapterNumber,
                    thumbnailUrl = mangaThumbnail,
                    trackerLink = if (discordIncognito) null else getMangaTrackerLink(context, readerData.mangaId),
                )

                // Update current state
                currentScreen = DiscordScreen.MANGA
                activeReaderData = data
                activePlayerData = null
                if (!isHiddenOn(context, DiscordScreen.MANGA, data.incognitoMode)) startForPlayback(context)

                if (!DiscordRpcManager.isReady()) return

                withIOContext {
                    setMangaScreen(
                        context = context,
                        discordScreen = DiscordScreen.MANGA,
                        readerData = data,
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error setting reader activity: ${e.message}", e)
            }
        }

        // Helper functions

        private fun sanitizeField(value: String?): String? {
            if (value == null) return null
            val trimmed = value.trim()
            if (trimmed.isEmpty()) return null
            if (trimmed.length < 2) return "$trimmed " // Pad with space to satisfy length >= 2
            if (trimmed.length > 128) return trimmed.take(128)
            return trimmed
        }

        /** Discord always counts the time by itself, so a paused video is told with text. */
        private fun String?.withPause(context: Context, position: String?, isPaused: Boolean): String? {
            if (!isPaused) return this
            val paused = position?.let { context.getString(R.string.discord_paused_at, it) }
                ?: context.getString(R.string.paused)
            return listOfNotNull(this, paused).joinToString(" · ")
        }

        private suspend fun getAnimeTrackerLink(context: Context, animeId: Long): TrackerLink? {
            val graph = context.appGraph
            if (!graph.connectionsPreferences.discordShowTrackerButton().get()) return null
            return graph.getAnimeTracks.await(animeId).animeTrackerLink(graph.trackerManager)
        }

        private suspend fun getMangaTrackerLink(context: Context, mangaId: Long): TrackerLink? {
            val graph = context.appGraph
            if (!graph.connectionsPreferences.discordShowTrackerButton().get()) return null
            return graph.getMangaTracks.await(mangaId).mangaTrackerLink(graph.trackerManager)
        }

        /** A season isn't filed in categories itself, it's in those of the anime it belongs to. */
        private suspend fun getAnimeCategories(context: Context, id: Long): List<Category> {
            val parentId = context.appGraph.getAnime.await(id)?.parentId
            return listOfNotNull(id, parentId).flatMap { context.appGraph.getAnimeCategories.await(it) }
        }

        private suspend fun getMangaCategories(context: Context, id: Long): List<Category> {
            return context.appGraph.getMangaCategories.await(id)
        }

        /** Entries in a secret category are never named, whatever the Discord settings say. */
        private fun isIncognito(context: Context, categories: List<Category>, incognitoMode: Boolean): Boolean {
            val connectionsPreferences = context.appGraph.connectionsPreferences
            val discordIncognitoMode = connectionsPreferences.discordRPCIncognito().get()
            val incognitoCategories = connectionsPreferences.discordRPCIncognitoCategories().get()
            return discordIncognitoMode || incognitoMode || categories.areHidden(incognitoCategories)
        }

        private fun getFormattedEpisodeNumber(
            context: Context,
            playerData: PlayerData,
            discordIncognito: Boolean,
        ): String? {
            val episodeNumber = playerData.episodeNumber ?: return null
            if (discordIncognito) return null
            val connectionsPreferences = context.appGraph.connectionsPreferences

            val isSpanish = java.util.Locale.getDefault().language == "es"
            val movieText = if (isSpanish) "Película" else "Movie"
            val episodeText = if (isSpanish) "Episodio" else "Episode"

            val progress = playerData.episodeProgress
            if (progress != null) {
                val current = progress.first
                val total = progress.second
                if (total == 1) {
                    // It's a Movie
                    return if (connectionsPreferences.useChapterTitles().get()) {
                        episodeNumber
                    } else {
                        movieText
                    }
                } else {
                    // It's a Series / Episode
                    val progressText = "$current/$total"
                    return if (connectionsPreferences.useChapterTitles().get()) {
                        "$episodeNumber ($progressText)"
                    } else {
                        val doubleVal = episodeNumber.toDoubleOrNull()
                        val epNumText = if (doubleVal != null) {
                            if (ceil(doubleVal) ==
                                floor(doubleVal)
                            ) {
                                doubleVal.toInt().toString()
                            } else {
                                doubleVal.toString()
                            }
                        } else {
                            episodeNumber
                        }
                        "$episodeText $epNumText ($progressText)"
                    }
                }
            } else {
                // Fallback (e.g. from External Intents)
                if (connectionsPreferences.useChapterTitles().get()) {
                    return episodeNumber
                }
                val doubleVal = episodeNumber.toDoubleOrNull()
                return if (doubleVal != null) {
                    if (ceil(doubleVal) == floor(doubleVal)) {
                        "$episodeText ${doubleVal.toInt()}"
                    } else {
                        "$episodeText $doubleVal"
                    }
                } else {
                    "$episodeText $episodeNumber"
                }
            }
        }

        private fun getFormattedChapterNumber(
            context: Context,
            readerData: ReaderData,
            discordIncognito: Boolean,
        ): String? {
            val chapterNumber = readerData.chapterNumber ?: return null
            val chapterProgress = readerData.chapterProgress
            if (discordIncognito) return null
            val connectionsPreferences = context.appGraph.connectionsPreferences

            val isSpanish = java.util.Locale.getDefault().language == "es"
            val chapterText = if (isSpanish) "Capítulo" else "Chapter"
            val pageProgress = if (isSpanish) {
                "Pág. ${chapterProgress.first}/${chapterProgress.second}"
            } else {
                "Page ${chapterProgress.first}/${chapterProgress.second}"
            }

            if (connectionsPreferences.useChapterTitles().get()) {
                return "$chapterNumber ($pageProgress)"
            }

            val doubleVal = chapterNumber.toDoubleOrNull()
            return if (doubleVal != null) {
                val chapNumText = if (ceil(doubleVal) ==
                    floor(doubleVal)
                ) {
                    doubleVal.toInt().toString()
                } else {
                    doubleVal.toString()
                }
                "$chapterText $chapNumText ($pageProgress)"
            } else {
                "$chapterText $chapterNumber ($pageProgress)"
            }
        }

        private fun getTimestamps(playerData: PlayerData): Pair<Long?, Long?> {
            val startTime = playerData.startTimestamp ?: System.currentTimeMillis()
            val end = playerData.endTimestamp
            return Pair(startTime, end)
        }
    }
}
// <-- AM (DISCORD)
