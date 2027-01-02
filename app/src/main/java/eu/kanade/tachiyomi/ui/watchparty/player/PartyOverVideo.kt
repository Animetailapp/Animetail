package eu.kanade.tachiyomi.ui.watchparty.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.ActivityLine
import eu.kanade.tachiyomi.data.watchparty.ChatLine
import eu.kanade.tachiyomi.data.watchparty.EndReason
import eu.kanade.tachiyomi.data.watchparty.FeedLine
import eu.kanade.tachiyomi.data.watchparty.Following
import eu.kanade.tachiyomi.data.watchparty.NewsOverVideo
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.watchparty.components.FloatingReactions
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.RequestCard
import eu.kanade.tachiyomi.ui.watchparty.components.episodeText
import eu.kanade.tachiyomi.ui.watchparty.components.icon
import eu.kanade.tachiyomi.ui.watchparty.components.message
import eu.kanade.tachiyomi.ui.watchparty.components.text
import eu.kanade.tachiyomi.ui.watchparty.room.RoomShown
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** What happens in the room, over the video and out of the way of its controls. */
@Composable
internal fun PartyOverVideo(
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    isPanelOpen: Boolean,
    onChangeServer: () -> Unit,
) {
    RoomShown(manager)
    val context = LocalContext.current
    val preferences = remember { context.appGraph.watchPartyPreferences }
    val shownNews by remember { preferences.newsOverVideo() }.collectAsState()
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(MaterialTheme.padding.medium)) {
        FloatingReactions(manager, Modifier.align(Alignment.BottomEnd))
        if (shownNews != NewsOverVideo.None && !isPanelOpen) {
            LatestNews(manager, shownNews, Modifier.align(Alignment.CenterStart))
        }
        if (!isPanelOpen) {
            RoomNotice(
                state = state,
                manager = manager,
                onChangeServer = onChangeServer,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = CONTROLS_HEIGHT),
            )
        }
    }
}

/** The video goes on alone when the room ends, so it has to say so. */
@Composable
internal fun RoomEndedNotice(reason: EndReason, onDismiss: () -> Unit) {
    val message = reason.message()
    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(top = CONTROLS_HEIGHT),
        contentAlignment = Alignment.TopCenter,
    ) {
        val text = "${stringResource(message.title)}. ${stringResource(message.text)}"
        NoticeCard(text = text, action = stringResource(MR.strings.action_ok), onAction = onDismiss)
    }
}

private enum class Notice { None, Request, Reconnecting, Private, OtherEpisode, OtherContent, Paused, SlowVideo }

private fun WatchPartyState.InRoom.notice(): Notice = when {
    requests.isNotEmpty() -> Notice.Request
    isReconnecting -> Notice.Reconnecting
    isHost && following == Following.Private -> Notice.Private
    isHost || room.content == null -> Notice.None
    following == Following.OtherContent && episode is PartyEpisode.Found -> Notice.OtherEpisode
    following == Following.OtherContent -> Notice.OtherContent
    following == Following.Paused -> Notice.Paused
    slowVideoHelp.isNotEmpty() -> Notice.SlowVideo
    else -> Notice.None
}

/** What needs an answer from the user, one at a time. */
@Composable
private fun RoomNotice(
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    onChangeServer: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    AnimatedContent(state.notice(), modifier, label = "notice") { notice ->
        when (notice) {
            Notice.None -> Unit

            Notice.Request -> state.requests.firstOrNull()?.let {
                RequestCard(it, manager, Modifier.widthIn(max = NOTICE_WIDTH))
            }

            Notice.Reconnecting -> NoticeCard(stringResource(TLMR.strings.watch_party_reconnecting))

            Notice.Private -> {
                var isUnderstood by rememberSaveable { mutableStateOf(false) }
                if (!isUnderstood) {
                    NoticeCard(
                        text = stringResource(TLMR.strings.watch_party_private),
                        action = stringResource(MR.strings.action_ok),
                        onAction = { isUnderstood = true },
                    )
                }
            }

            Notice.OtherEpisode -> NoticeCard(
                text = stringResource(
                    TLMR.strings.watch_party_host_watches,
                    state.hostName,
                    state.room.content?.let { "${it.fullTitle()} · ${it.episodeText()}" }.orEmpty(),
                ),
                action = stringResource(TLMR.strings.watch_party_go_there),
                onAction = {
                    val episode = state.episode as? PartyEpisode.Found ?: return@NoticeCard
                    scope.launch {
                        MainActivity.startPlayerActivity(context, episode.animeId, episode.episodeId, extPlayer = false)
                    }
                },
            )

            Notice.OtherContent -> NoticeCard(
                text = stringResource(
                    TLMR.strings.watch_party_host_watches,
                    state.hostName,
                    state.room.content?.let { "${it.fullTitle()} · ${it.episodeText()}" }.orEmpty(),
                ),
                action = stringResource(TLMR.strings.watch_party_follow_anyway),
                onAction = manager::followAnyway,
            )

            Notice.SlowVideo ->
                SlowVideoNotice(state.slowVideoHelp, manager, onChangeServer, Modifier.widthIn(max = NOTICE_WIDTH))

            Notice.Paused -> NoticeCard(
                text = stringResource(TLMR.strings.watch_party_paused_by_you),
                action = stringResource(TLMR.strings.watch_party_go_back),
                onAction = manager::resumeFollowing,
            )
        }
    }
}

@Composable
private fun NoticeCard(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.inverseSurface,
        modifier = Modifier.widthIn(max = NOTICE_WIDTH),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).padding(vertical = MaterialTheme.padding.mediumSmall),
            )
            if (action != null) {
                TextButton(onClick = onAction) {
                    Text(action, color = MaterialTheme.colorScheme.inversePrimary)
                }
            }
        }
    }
}

/** The last thing someone wrote or did, small and only for a few seconds. */
@Composable
private fun LatestNews(manager: WatchPartyManager, shown: NewsOverVideo, modifier: Modifier) {
    val context = LocalContext.current
    val seconds by remember { context.appGraph.watchPartyPreferences.newsSeconds() }.collectAsState()
    var line by remember { mutableStateOf<FeedLine?>(null) }
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(manager, shown, seconds) {
        manager.news.filter { shown == NewsOverVideo.All || it is ChatLine }.collectLatest {
            line = it
            isVisible = true
            delay(seconds * 1_000L)
            isVisible = false
        }
    }
    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter = fadeIn() + slideInHorizontally { -it / 4 },
        exit = fadeOut() + slideOutHorizontally { -it / 4 },
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = Color.Black.copy(alpha = .45f),
            contentColor = Color.White,
            modifier = Modifier.widthIn(max = 260.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                when (val news = line) {
                    null -> Unit

                    is ChatLine -> {
                        ParticipantAvatar(news.participantName, size = 24.dp)
                        Column {
                            Text(news.participantName, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            NewsText(news.text)
                        }
                    }

                    is ActivityLine -> {
                        Icon(news.activity.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                        NewsText(news.activity.text())
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

private val CONTROLS_HEIGHT = 56.dp
private val NOTICE_WIDTH = 440.dp
