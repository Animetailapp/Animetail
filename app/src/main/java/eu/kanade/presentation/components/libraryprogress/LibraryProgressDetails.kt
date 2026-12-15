package eu.kanade.presentation.components.libraryprogress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.library.LibraryJobKind
import eu.kanade.tachiyomi.data.library.LibraryJobState
import eu.kanade.tachiyomi.data.library.LibraryUpdateProgress
import eu.kanade.tachiyomi.data.library.RestoreProgress
import kotlinx.coroutines.delay
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Duration.Companion.milliseconds

/**
 * A section per running job. With one job the banner's header and bar already name it, so its
 * section shows only the details; with several, each gets a title and bar. Wide screens lay the
 * sections side by side.
 */
@Composable
internal fun LibraryProgressDetails(
    state: LibraryJobState,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val sections = sectionsOf(state)
    val titled = sections.size > 1
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= SIDE_BY_SIDE_MIN_WIDTH && titled) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                sections.forEach { section ->
                    Column(modifier = Modifier.weight(1f)) { SectionContent(section, state, contentColor, titled) }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                sections.forEach { SectionContent(it, state, contentColor, titled) }
            }
        }
    }
}

private sealed interface Section {
    data class Update(val label: StringResource, val progress: LibraryUpdateProgress) : Section
    data class Restore(val progress: RestoreProgress) : Section
    data class Running(val kind: LibraryJobKind) : Section
}

private fun sectionsOf(state: LibraryJobState): List<Section> = state.running.flatMap { kind ->
    when (kind) {
        LibraryJobKind.RESTORE -> listOfNotNull(state.restore?.let(Section::Restore))

        LibraryJobKind.UPDATE -> listOfNotNull(
            state.animeUpdate?.let { Section.Update(MR.strings.label_anime, it) },
            state.mangaUpdate?.let { Section.Update(MR.strings.label_manga, it) },
        )

        LibraryJobKind.BACKUP, LibraryJobKind.SYNC -> listOf(Section.Running(kind))
    }
}

@Composable
private fun SectionContent(section: Section, state: LibraryJobState, contentColor: Color, titled: Boolean) {
    when (section) {
        is Section.Update -> UpdateSection(section.label, section.progress, contentColor, titled)

        is Section.Restore -> JobSection(
            contentColor = contentColor,
            title = stringResource(state.titleOf(LibraryJobKind.RESTORE)).takeIf { titled },
            fraction = section.progress.fraction,
            tiles = listOfNotNull(
                section.progress.fraction?.let {
                    StatTile(
                        value = "${section.progress.current}/${section.progress.total}",
                        label = stringResource(state.titleOf(LibraryJobKind.RESTORE)),
                        color = contentColor,
                    )
                },
            ),
            workingOn = listOfNotNull(section.progress.item.takeIf { it.isNotBlank() }),
        )

        // Nothing to add when it runs alone: the header already says what it is.
        is Section.Running -> if (titled) {
            JobSection(contentColor = contentColor, title = stringResource(state.titleOf(section.kind)))
        }
    }
}

@Composable
private fun UpdateSection(
    label: StringResource,
    progress: LibraryUpdateProgress,
    contentColor: Color,
    titled: Boolean,
) {
    val errorColor = MaterialTheme.colorScheme.error
    val remaining = remainingText(progress)
    val tiles = buildList {
        add(
            StatTile(
                value = "${progress.completed}/${progress.total}",
                label = stringResource(TLMR.strings.progress_banner_tile_checked),
                color = contentColor,
            ),
        )
        if (progress.withNewItems > 0) {
            add(
                StatTile(
                    value = progress.withNewItems.toString(),
                    label = stringResource(TLMR.strings.progress_banner_tile_updates),
                    color = contentColor,
                ),
            )
        }
        if (progress.failed > 0) {
            add(
                StatTile(
                    value = progress.failed.toString(),
                    label = stringResource(TLMR.strings.progress_banner_tile_failed),
                    color = errorColor,
                ),
            )
        }
        remaining?.let {
            add(
                StatTile(
                    value = it,
                    label = stringResource(TLMR.strings.progress_banner_tile_left),
                    color = contentColor,
                ),
            )
        }
    }
    JobSection(
        contentColor = contentColor,
        title = stringResource(label).takeIf { titled },
        fraction = progress.fraction,
        tiles = tiles,
        workingOnLabel = stringResource(TLMR.strings.progress_banner_checking_label),
        workingOn = progress.updatingTitles,
    )
}

/** Counts down every second between progress reports. */
@Composable
private fun remainingText(progress: LibraryUpdateProgress): String? {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1_000)
            value = System.currentTimeMillis()
        }
    }
    if (progress.isOverdue(now)) return stringResource(TLMR.strings.progress_banner_calculating)
    val remaining = progress.remainingMillis(now)?.milliseconds ?: return null
    return if (remaining.inWholeMinutes < 1) {
        stringResource(TLMR.strings.progress_banner_seconds, remaining.inWholeSeconds.toInt().coerceAtLeast(1))
    } else {
        stringResource(TLMR.strings.progress_banner_minutes, remaining.inWholeMinutes.toInt())
    }
}

private val SIDE_BY_SIDE_MIN_WIDTH = 600.dp
