package eu.kanade.tachiyomi.ui.watchparty.poll

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.data.watchparty.room.NewPoll
import eu.kanade.tachiyomi.ui.watchparty.components.ChoiceRow
import eu.kanade.tachiyomi.ui.watchparty.components.CollapsibleSection
import eu.kanade.tachiyomi.ui.watchparty.components.SectionTitle
import eu.kanade.tachiyomi.ui.watchparty.components.SwitchRow
import eu.kanade.tachiyomi.ui.watchparty.components.TwoPartSheet
import eu.kanade.tachiyomi.ui.watchparty.components.text
import eu.kanade.tachiyomi.ui.watchparty.picker.AnimePickerSheet
import eu.kanade.tachiyomi.ui.watchparty.picker.PickerSource
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** The questions to start from, and beside them or below the one that is being written. */
@Composable
internal fun NewPollSheet(onDismiss: () -> Unit, onCreate: (NewPoll) -> Unit) {
    val context = LocalContext.current
    val graph = context.appGraph
    val scope = rememberCoroutineScope()
    val draft = remember { PollDraft() }
    var isPicking by rememberSaveable { mutableStateOf(false) }
    TwoPartSheet(
        onDismissRequest = onDismiss,
        title = stringResource(TLMR.strings.watch_party_new_poll),
        footer = {
            Button(
                onClick = { onCreate(draft.toPoll()) },
                enabled = draft.canStart,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Poll, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Text(
                    text = stringResource(TLMR.strings.watch_party_start_poll),
                    modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                )
            }
        },
        first = { PollTemplates(chosen = draft.question, onUse = draft::use) },
        second = {
            SectionTitle(stringResource(TLMR.strings.watch_party_poll_own))
            PollQuestion(draft)
            PollAnswers(draft, onPickAnime = { isPicking = true })
            CollapsibleSection(
                title = stringResource(TLMR.strings.watch_party_poll_rules),
                summary = draft.rulesText(),
                icon = Icons.Outlined.Tune,
                color = MaterialTheme.colorScheme.surface,
            ) { Rules(draft) }
        },
    )
    if (isPicking) {
        AnimePickerSheet(
            title = stringResource(TLMR.strings.watch_party_poll_add_anime),
            onDismiss = { isPicking = false },
            onPick = {
                isPicking = false
                scope.launch {
                    val plan = graph.partyLibrary.plan(it.animeId)?.first
                    if (plan == null) {
                        context.toast(TLMR.strings.watch_party_cannot_tell)
                        return@launch
                    }
                    graph.partyCovers.remember(plan, it.cover)
                    draft.addAnime(plan)
                }
            },
            startsAt = PickerSource.Library,
        )
    }
}

@Composable
private fun Rules(draft: PollDraft) {
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_poll_allow_several),
        summary = stringResource(TLMR.strings.watch_party_poll_allow_several_summary),
        isChecked = draft.allowsSeveral,
        onChange = { draft.allowsSeveral = it },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_poll_allow_changes),
        summary = stringResource(TLMR.strings.watch_party_poll_allow_changes_summary),
        isChecked = draft.allowsChanges,
        onChange = { draft.allowsChanges = it },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_poll_ends_with_all),
        summary = stringResource(TLMR.strings.watch_party_poll_ends_with_all_summary),
        isChecked = draft.endsWhenAllVote,
        onChange = { draft.endsWhenAllVote = it },
    )
    ChoiceRow(
        title = stringResource(TLMR.strings.watch_party_poll_duration),
        options = PollDraft.DURATIONS,
        selected = draft.minutes,
        label = { durationText(it) },
        onSelect = { draft.minutes = it },
    )
}

@Composable
private fun PollDraft.rulesText() = listOf(
    stringResource(if (allowsSeveral) TLMR.strings.watch_party_poll_several else TLMR.strings.watch_party_poll_single),
    durationText(minutes),
).joinToString(" · ")

@Composable
private fun durationText(minutes: Int?) = if (minutes == null) {
    stringResource(TLMR.strings.watch_party_poll_no_limit)
} else {
    stringResource(TLMR.strings.watch_party_minutes, minutes)
}
