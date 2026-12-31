package eu.kanade.tachiyomi.ui.watchparty.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.NewsOverVideo
import eu.kanade.tachiyomi.data.watchparty.WatchPartyPreferences
import eu.kanade.tachiyomi.ui.watchparty.components.ChoiceRow
import eu.kanade.tachiyomi.ui.watchparty.components.SwitchRow
import eu.kanade.tachiyomi.ui.watchparty.components.text
import eu.kanade.tachiyomi.ui.watchparty.room.KeepUpSwitch
import mihon.app.di.appGraph
import tachiyomi.core.common.preference.Preference
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** @param isHost null outside of a room, where what is only for the host or for the others is shown too. */
@Composable
internal fun PlaybackSettings(isHost: Boolean?) {
    val preferences = rememberPartyPreferences()
    if (isHost != true) {
        KeepUpSwitch()
        PreferenceSwitch(
            preference = remember { preferences.suggestWhenSlow() },
            title = TLMR.strings.watch_party_suggest_when_slow,
            summary = TLMR.strings.watch_party_suggest_when_slow_summary,
        )
    }
    PreferenceSwitch(
        preference = remember { preferences.followEpisodes() },
        title = TLMR.strings.watch_party_follow_episodes,
        summary = TLMR.strings.watch_party_follow_episodes_summary,
    )
    PreferenceSwitch(
        preference = remember { preferences.syncCast() },
        title = TLMR.strings.watch_party_sync_cast,
        summary = TLMR.strings.watch_party_sync_cast_summary,
    )
    PreferenceSwitch(
        preference = remember { preferences.tellOtherContent() },
        title = TLMR.strings.watch_party_tell_other_content,
        summary = TLMR.strings.watch_party_tell_other_content_summary,
    )
    if (isHost != false) {
        PreferenceSwitch(
            preference = remember { preferences.shareVideo() },
            title = TLMR.strings.watch_party_share_video,
            summary = TLMR.strings.watch_party_share_video_summary,
        )
    }
}

@Composable
internal fun ChatSettings() {
    val preferences = rememberPartyPreferences()
    PreferenceSwitch(
        preference = remember { preferences.enterSends() },
        title = TLMR.strings.watch_party_enter_sends,
        summary = TLMR.strings.watch_party_enter_sends_summary,
    )
    val showsReactions = remember { preferences.showReactions() }
    PreferenceSwitch(
        preference = showsReactions,
        title = TLMR.strings.watch_party_show_reactions,
        summary = TLMR.strings.watch_party_show_reactions_summary,
    )
    if (showsReactions.collectAsState().value) {
        SecondsChoice(
            preference = remember { preferences.reactionSeconds() },
            options = REACTION_SECONDS,
            title = TLMR.strings.watch_party_reaction_seconds,
            summary = TLMR.strings.watch_party_reaction_seconds_summary,
        )
    }
}

@Composable
internal fun OverVideoSettings() {
    val preferences = rememberPartyPreferences()
    val news = remember { preferences.newsOverVideo() }
    val shown by news.collectAsState()
    ChoiceRow(
        title = stringResource(TLMR.strings.watch_party_news_over_video),
        summary = stringResource(TLMR.strings.watch_party_news_over_video_summary),
        options = NewsOverVideo.entries,
        selected = shown,
        label = { stringResource(it.text) },
        onSelect = news::set,
    )
    if (shown != NewsOverVideo.None) {
        SecondsChoice(
            preference = remember { preferences.newsSeconds() },
            options = NEWS_SECONDS,
            title = TLMR.strings.watch_party_news_seconds,
            summary = TLMR.strings.watch_party_news_seconds_summary,
        )
    }
}

private val NewsOverVideo.text: StringResource
    get() = when (this) {
        NewsOverVideo.All -> TLMR.strings.watch_party_news_all
        NewsOverVideo.OnlyMessages -> TLMR.strings.watch_party_news_messages
        NewsOverVideo.None -> TLMR.strings.watch_party_news_none
    }

@Composable
private fun rememberPartyPreferences(): WatchPartyPreferences {
    val context = LocalContext.current
    return remember { context.appGraph.watchPartyPreferences }
}

@Composable
internal fun PreferenceSwitch(preference: Preference<Boolean>, title: StringResource, summary: StringResource) {
    SwitchRow(
        title = stringResource(title),
        summary = stringResource(summary),
        isChecked = preference.collectAsState().value,
        onChange = preference::set,
    )
}

@Composable
private fun SecondsChoice(
    preference: Preference<Int>,
    options: List<Int>,
    title: StringResource,
    summary: StringResource,
) {
    ChoiceRow(
        title = stringResource(title),
        summary = stringResource(summary),
        options = options,
        selected = preference.collectAsState().value,
        label = { stringResource(TLMR.strings.watch_party_seconds, it) },
        onSelect = preference::set,
    )
}

private val REACTION_SECONDS = listOf(2, 3, 5, 8, 12)
private val NEWS_SECONDS = listOf(2, 4, 6, 10)
