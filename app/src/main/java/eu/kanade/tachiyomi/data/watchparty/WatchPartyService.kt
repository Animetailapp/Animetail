package eu.kanade.tachiyomi.data.watchparty

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.data.watchparty.connection.InvitationLink
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.watchparty.cast.CastWatchParty
import eu.kanade.tachiyomi.util.CastStreamLocks
import eu.kanade.tachiyomi.util.system.cancelNotification
import eu.kanade.tachiyomi.util.system.notify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.pluralStringResource
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.tail.TLMR

/** Keeps the room connected while the app is in the background or the screen is off, and tells who wants to join. */
class WatchPartyService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val locks by lazy { CastStreamLocks(this, "watch_party") }
    private val manager by lazy { applicationContext.appGraph.watchPartyManager }
    private var shownPeople = 0

    override fun onCreate() {
        super.onCreate()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }
        val notification = roomNotification(manager.state.value)
        ServiceCompat.startForeground(this, Notifications.ID_WATCH_PARTY, notification, type)
        scope.launch { manager.state.collect(::show) }
        scope.launch {
            combine(manager.state, manager.visibleRooms) { state, visibleRooms ->
                (state as? WatchPartyState.InRoom)?.requests?.firstOrNull()?.takeIf { visibleRooms == 0 }
            }.distinctUntilChanged().collectLatest(::showRequest)
        }
        scope.launch { CastWatchParty(applicationContext, scope).follow() }
    }

    private fun show(state: WatchPartyState) = when (state) {
        is WatchPartyState.InRoom -> showRoom(state)
        is WatchPartyState.Joining -> locks.acquire()
        is WatchPartyState.None, is WatchPartyState.Ended -> stopSelf()
    }

    private fun showRoom(state: WatchPartyState.InRoom) {
        // A room with nobody else has nothing to keep up with.
        if (state.others.any { it.isConnected } || !state.isHost) locks.acquire() else locks.release()
        // The state changes with every message, and the notification only when people come and go.
        val people = state.room.participants.size
        if (people != shownPeople) {
            shownPeople = people
            notify(Notifications.ID_WATCH_PARTY, roomNotification(state))
        }
    }

    /** @param request null when there is none, or it's already in sight. */
    private suspend fun showRequest(request: PartyRequest?) {
        if (request == null) {
            cancelNotification(Notifications.ID_WATCH_PARTY_REQUEST)
            return
        }
        // Turning the device hides the room for a moment.
        delay(SCREEN_CHANGE_MILLIS)
        notify(Notifications.ID_WATCH_PARTY_REQUEST, requestNotification(request))
    }

    private fun roomNotification(state: WatchPartyState): Notification {
        val inRoom = state as? WatchPartyState.InRoom
        val joining = state as? WatchPartyState.Joining
        val people = inRoom?.room?.participants?.size ?: 1
        val text = if (joining != null) {
            stringResource(TLMR.strings.watch_party_joining)
        } else {
            pluralStringResource(TLMR.plurals.watch_party_people, people, people)
        }
        return NotificationCompat.Builder(this, Notifications.CHANNEL_WATCH_PARTY)
            .setSmallIcon(R.drawable.ic_ani)
            .setContentTitle(inRoom?.room?.name ?: joining?.roomName ?: stringResource(TLMR.strings.watch_party))
            .setContentText(text)
            .setContentIntent(openRoom())
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, stringResource(TLMR.strings.watch_party_leave), action(ACTION_LEAVE))
            .build()
    }

    private fun requestNotification(request: PartyRequest): Notification {
        val text = when (request.kind) {
            RequestKind.Join -> TLMR.strings.watch_party_wants_to_join
            RequestKind.Video -> TLMR.strings.watch_party_wants_video
            RequestKind.Friend -> TLMR.strings.watch_party_wants_to_be_friends
        }
        return NotificationCompat.Builder(this, Notifications.CHANNEL_WATCH_PARTY_REQUESTS)
            .setSmallIcon(R.drawable.ic_ani)
            .setContentTitle(stringResource(text, request.name))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openRoom())
            .addAction(0, stringResource(TLMR.strings.watch_party_accept), action(ACTION_ACCEPT, request))
            .addAction(0, stringResource(TLMR.strings.watch_party_refuse), action(ACTION_REFUSE, request))
            .build()
    }

    private fun openRoom(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData("animetail://${InvitationLink.HOST}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(this, 0, intent, PENDING_FLAGS)
    }

    private fun action(name: String, request: PartyRequest? = null): PendingIntent {
        val intent = Intent(this, WatchPartyService::class.java).setAction(name)
            .putExtra(PARTICIPANT, request?.participantId)
            .putExtra(KIND, request?.kind?.name)
        return PendingIntent.getService(this, 0, intent, PENDING_FLAGS)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_LEAVE -> manager.leave()
            ACTION_ACCEPT -> answer(intent, accept = true)
            ACTION_REFUSE -> answer(intent, accept = false)
        }
        return START_NOT_STICKY
    }

    private fun answer(intent: Intent, accept: Boolean) {
        val participantId = intent.getStringExtra(PARTICIPANT) ?: return
        val kind = RequestKind.entries.find { it.name == intent.getStringExtra(KIND) } ?: return
        manager.answer(PartyRequest(participantId, name = "", kind), accept)
    }

    override fun onDestroy() {
        scope.cancel()
        locks.release()
        cancelNotification(Notifications.ID_WATCH_PARTY_REQUEST)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val ACTION_LEAVE = "eu.kanade.tachiyomi.WATCH_PARTY_LEAVE"
        private const val ACTION_ACCEPT = "eu.kanade.tachiyomi.WATCH_PARTY_ACCEPT"
        private const val ACTION_REFUSE = "eu.kanade.tachiyomi.WATCH_PARTY_REFUSE"
        private const val PARTICIPANT = "participant"
        private const val KIND = "kind"
        private const val SCREEN_CHANGE_MILLIS = 1_000L
        private const val PENDING_FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        /** The room still works without it, but the system may cut it in the background. */
        internal fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, WatchPartyService::class.java))
            }.onFailure { logcat(LogPriority.WARN, it) { "The watch party can't be kept in the background" } }
        }
    }
}
