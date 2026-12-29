package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import eu.kanade.tachiyomi.data.subtitle.SubtitleException.Reason
import eu.kanade.tachiyomi.data.subtitle.WyzieSubtitleProvider
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/**
 * Gets the user a Wyzie key of their own: opens the page that gives one, then takes it from the
 * clipboard. The key is only kept once Wyzie accepts it.
 */
@Composable
fun WyzieKeySetup(modifier: Modifier = Modifier, onSaved: () -> Unit = {}) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val onlineSubtitles = remember { context.appGraph.onlineSubtitles }
    val key by remember { context.appGraph.subtitlePreferences.wyzieApiKey() }.collectAsState()
    var isChecking by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<Reason?>(null) }

    fun paste() {
        isChecking = true
        failure = null
        scope.launch {
            try {
                val text = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                failure = onlineSubtitles.saveWyzieKey(text)
                if (failure == null) onSaved()
            } finally {
                isChecking = false
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        Text(stringResource(TLMR.strings.wyzie_setup_info))
        Button(
            onClick = { uriHandler.openUri(WyzieSubtitleProvider.KEY_URL) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(TLMR.strings.wyzie_setup_get_key))
        }
        OutlinedButton(onClick = ::paste, enabled = !isChecking, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(
                    if (isChecking) TLMR.strings.wyzie_setup_checking else TLMR.strings.wyzie_setup_paste_key,
                ),
            )
        }
        val currentFailure = failure
        when {
            currentFailure != null -> Text(
                text = stringResource(
                    when (currentFailure) {
                        Reason.INVALID_KEY -> TLMR.strings.wyzie_setup_invalid
                        Reason.RATE_LIMIT -> TLMR.strings.online_subtitles_error_rate_limit
                        else -> TLMR.strings.online_subtitles_error_unavailable
                    },
                ),
                color = MaterialTheme.colorScheme.error,
            )

            key.isNotBlank() && !isChecking -> Text(
                text = stringResource(TLMR.strings.wyzie_setup_saved),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
