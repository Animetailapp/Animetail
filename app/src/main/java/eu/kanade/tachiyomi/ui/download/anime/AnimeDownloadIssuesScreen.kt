package eu.kanade.tachiyomi.ui.download.anime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.util.relativeTimeSpanString
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadIssue
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadIssueLog
import kotlinx.collections.immutable.persistentListOf
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen

/**
 * The last anime download failures, newest first: each video that failed, and each download that
 * gave up, also after it left the queue.
 */
@Composable
fun AnimeDownloadIssuesScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<AnimeDownloadIssuesViewModel>()
    val issues by viewModel.issues.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(TLMR.strings.label_recent_download_issues),
                navigateUp = navigator::pop,
                actions = {
                    if (issues.isNotEmpty()) {
                        AppBarActions(
                            persistentListOf(
                                AppBar.OverflowAction(
                                    title = stringResource(TLMR.strings.action_clear_download_issues),
                                    onClick = viewModel::clear,
                                ),
                            ),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (issues.isEmpty()) {
            EmptyScreen(
                stringRes = TLMR.strings.download_issues_empty,
                modifier = Modifier.padding(contentPadding),
            )
        } else {
            LazyColumn(contentPadding = contentPadding) {
                itemsIndexed(issues) { index, issue ->
                    if (index > 0) HorizontalDivider()
                    DownloadIssueItem(issue)
                }
            }
        }
    }
}

@Composable
private fun DownloadIssueItem(issue: AnimeDownloadIssue) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Text(
            text = "${issue.animeTitle} - ${issue.episodeName}",
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
        // Shown like a failed download in the queue
        Text(
            text = issue.failure.reason,
            color = MaterialTheme.colorScheme.error,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
        if (issue.failure.failedVideos.isNotEmpty()) {
            Text(
                text = stringResource(TLMR.strings.download_failed_videos, issue.failure.failedVideos.joinToString()),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        val outcome = when (issue.outcome) {
            AnimeDownloadIssue.Outcome.NEXT_VIDEO -> TLMR.strings.download_issue_next_video
            AnimeDownloadIssue.Outcome.RETRIED -> TLMR.strings.download_issue_retried
            AnimeDownloadIssue.Outcome.FAILED -> TLMR.strings.download_issue_failed
        }
        Text(
            text = listOf(relativeTimeSpanString(issue.time), issue.sourceName, stringResource(outcome))
                .joinToString(" • "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class AnimeDownloadIssuesViewModel(
    private val issueLog: AnimeDownloadIssueLog,
) : ViewModel() {
    val issues = issueLog.issues

    fun clear() = issueLog.clear()
}
