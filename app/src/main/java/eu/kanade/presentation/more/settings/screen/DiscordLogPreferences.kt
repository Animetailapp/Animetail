package eu.kanade.presentation.more.settings.screen

import android.content.Context
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.tachiyomi.data.connections.discord.log.DiscordActivityLog
import eu.kanade.tachiyomi.data.connections.discord.log.DiscordLogEvent
import eu.kanade.tachiyomi.data.connections.discord.log.DiscordSummaryJob
import eu.kanade.tachiyomi.data.connections.discord.log.discordWebhookUrl
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.persistentListOf
import mihon.app.di.appGraph
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Settings of the log written to a Discord channel. */
@Composable
internal fun discordLogGroup(): Preference.PreferenceGroup {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { context.appGraph.connectionsPreferences }
    val webhook by preferences.discordLogWebhook().collectAsState()
    val isEnabled by preferences.discordLogEnabled().collectAsState()
    val isSetUp = webhook.isNotBlank()
    val isActive = isSetUp && isEnabled

    return Preference.PreferenceGroup(
        title = stringResource(TLMR.strings.pref_category_discord_log),
        preferenceItems = persistentListOf(
            Preference.PreferenceItem.EditTextInfoPreference(
                preference = preferences.discordLogWebhook(),
                dialogSubtitle = stringResource(TLMR.strings.pref_discord_log_webhook_help),
                validate = { it.isBlank() || discordWebhookUrl(it) != null },
                errorMessage = { stringResource(TLMR.strings.pref_discord_log_webhook_invalid) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                title = stringResource(TLMR.strings.pref_discord_log_webhook),
                subtitle = stringResource(
                    if (isSetUp) {
                        TLMR.strings.pref_discord_log_webhook_set
                    } else {
                        TLMR.strings.pref_discord_log_webhook_unset
                    },
                ),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.discordLogEnabled(),
                title = stringResource(TLMR.strings.pref_discord_log_enabled),
                subtitle = stringResource(TLMR.strings.pref_discord_log_enabled_summary),
                enabled = isSetUp,
                onValueChanged = { enabled ->
                    if (enabled) context.appGraph.discordActivityLog.onResumed()
                    true
                },
            ),
            Preference.PreferenceItem.MultiSelectListPreference(
                preference = preferences.discordLogEvents(),
                entries = DiscordLogEvent.entries.associate { it.name to stringResource(it.label) },
                title = stringResource(TLMR.strings.pref_discord_log_events),
                enabled = isActive,
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = preferences.discordLogWeeklySummary(),
                title = stringResource(TLMR.strings.pref_discord_log_weekly_summary),
                subtitle = stringResource(TLMR.strings.pref_discord_log_weekly_summary_summary),
                enabled = isActive,
                onValueChanged = {
                    DiscordSummaryJob.setupTask(context, enabled = it)
                    true
                },
            ),
            Preference.PreferenceItem.TextPreference(
                title = stringResource(TLMR.strings.pref_discord_log_summary_now),
                enabled = isActive,
                onClick = { scope.launchIO { sendMessage(context, DiscordActivityLog::sendSummaryNow) } },
            ),
            Preference.PreferenceItem.TextPreference(
                title = stringResource(TLMR.strings.pref_discord_log_test),
                enabled = isActive,
                onClick = { scope.launchIO { sendMessage(context, DiscordActivityLog::sendTest) } },
            ),
            Preference.PreferenceItem.InfoPreference(stringResource(TLMR.strings.pref_discord_log_privacy)),
        ),
    )
}

private suspend fun sendMessage(context: Context, send: suspend DiscordActivityLog.() -> Boolean) {
    val sent = context.appGraph.discordActivityLog.send()
    withUIContext {
        context.toast(if (sent) TLMR.strings.discord_log_test_sent else TLMR.strings.discord_log_test_failed)
    }
}
