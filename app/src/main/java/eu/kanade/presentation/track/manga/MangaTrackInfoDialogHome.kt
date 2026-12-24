package eu.kanade.presentation.track.manga

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.track.components.TrackLogoIcon
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.ui.entries.manga.track.MangaTrackItem
import eu.kanade.tachiyomi.util.lang.toJavaLocalDate
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.VisibilityOff
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleGroupedCard
import tachiyomi.presentation.core.apple.AppleInsetDivider
import tachiyomi.presentation.core.apple.ApplePillButton
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.applePressable
import tachiyomi.presentation.core.apple.appleSpring
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter

@Composable
fun MangaTrackInfoDialogHome(
    trackItems: List<MangaTrackItem>?,
    dateFormat: DateTimeFormatter,
    onStatusClick: (MangaTrackItem) -> Unit,
    onChapterClick: (MangaTrackItem) -> Unit,
    onScoreClick: (MangaTrackItem) -> Unit,
    onStartDateEdit: (MangaTrackItem) -> Unit,
    onEndDateEdit: (MangaTrackItem) -> Unit,
    onNewSearch: (MangaTrackItem) -> Unit,
    onOpenInBrowser: (MangaTrackItem) -> Unit,
    onRemoved: (MangaTrackItem) -> Unit,
    onCopyLink: (MangaTrackItem) -> Unit,
    onTogglePrivate: (MangaTrackItem) -> Unit,
) {
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion

    Column(
        modifier = Modifier
            .animateContentSize(
                animationSpec = if (reduceMotion) snap() else appleSpring(response = 0.35f, damping = 1.0f),
            )
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .windowInsetsPadding(WindowInsets.systemBars),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            trackItems == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            trackItems.isEmpty() -> Text(text = stringResource(TLMR.strings.track_no_services_available))
        }
        trackItems?.forEach { item ->
            if (item.track != null) {
                val supportsScoring = item.tracker.mangaService.getScoreList().isNotEmpty()
                val supportsReadingDates = item.tracker.supportsReadingDates
                val supportsPrivate = item.tracker.supportsPrivateTracking
                TrackInfoItem(
                    title = item.track.title,
                    tracker = item.tracker,
                    status = (item.tracker as? MangaTracker)?.getStatusForManga(item.track.status),
                    onStatusClick = { onStatusClick(item) },
                    chapters = "${item.track.lastChapterRead.toInt()}".let {
                        val totalChapters = item.track.totalChapters
                        if (totalChapters > 0) {
                            // Add known total chapter count
                            "$it / $totalChapters"
                        } else {
                            it
                        }
                    },
                    onChaptersClick = { onChapterClick(item) },
                    score = item.tracker.mangaService.displayScore(item.track)
                        .takeIf { supportsScoring && item.track.score != 0.0 },
                    onScoreClick = { onScoreClick(item) }
                        .takeIf { supportsScoring },
                    startDate = remember(item.track.startDate) {
                        dateFormat.format(item.track.startDate.toJavaLocalDate())
                    }
                        .takeIf { supportsReadingDates && item.track.startDate != 0L },
                    onStartDateClick = { onStartDateEdit(item) }
                        .takeIf { supportsReadingDates },
                    endDate = dateFormat.format(item.track.finishDate.toJavaLocalDate())
                        .takeIf { supportsReadingDates && item.track.finishDate != 0L },
                    onEndDateClick = { onEndDateEdit(item) }
                        .takeIf { supportsReadingDates },
                    onNewSearch = { onNewSearch(item) },
                    onOpenInBrowser = { onOpenInBrowser(item) },
                    onRemoved = { onRemoved(item) },
                    onCopyLink = { onCopyLink(item) },
                    private = item.track.private,
                    onTogglePrivate = { onTogglePrivate(item) }
                        .takeIf { supportsPrivate },
                )
            } else {
                TrackInfoItemEmpty(
                    tracker = item.tracker,
                    onNewSearch = { onNewSearch(item) },
                )
            }
        }
    }
}

@Composable
private fun TrackInfoItem(
    title: String,
    tracker: Tracker,
    status: StringResource?,
    onStatusClick: () -> Unit,
    chapters: String,
    onChaptersClick: () -> Unit,
    score: String?,
    onScoreClick: (() -> Unit)?,
    startDate: String?,
    onStartDateClick: (() -> Unit)?,
    endDate: String?,
    onEndDateClick: (() -> Unit)?,
    onNewSearch: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onRemoved: () -> Unit,
    onCopyLink: () -> Unit,
    private: Boolean,
    onTogglePrivate: (() -> Unit)?,
) {
    val context = LocalContext.current
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    val cardColor = if (appleColors.isDark) {
        appleColors.tertiaryGroupedBackground
    } else {
        appleColors.groupedBackground
    }

    AppleGroupedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = AppleShapes.Medium,
        containerColor = cardColor,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BadgedBox(
                    badge = {
                        if (private) {
                            Badge(
                                containerColor = appleColors.accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.absoluteOffset(x = (-5).dp),
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.VisibilityOff,
                                    contentDescription = stringResource(MR.strings.tracked_privately),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    },
                ) {
                    TrackLogoIcon(
                        tracker = tracker,
                        onClick = onOpenInBrowser,
                        onLongClick = onCopyLink,
                    )
                }
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .weight(1f)
                        .combinedClickable(
                            onClick = {
                                haptics.lightImpact()
                                onNewSearch()
                            },
                            onLongClick = {
                                haptics.contextClick()
                                context.copyToClipboard(title, title)
                            },
                        )
                        .padding(start = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = AppleTypography.headline,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(24.dp)
                        .background(appleColors.separator),
                )
                TrackInfoItemMenu(
                    onOpenInBrowser = onOpenInBrowser,
                    onRemoved = onRemoved,
                    onCopyLink = onCopyLink,
                    private = private,
                    onTogglePrivate = onTogglePrivate,
                )
            }

            AppleGroupedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = AppleShapes.Small,
                containerColor = appleColors.secondaryGroupedBackground,
            ) {
                Column {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        TrackDetailsItem(
                            modifier = Modifier.weight(1f),
                            text = status?.let { stringResource(it) } ?: "",
                            onClick = onStatusClick,
                        )
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .fillMaxHeight()
                                .background(appleColors.separator),
                        )
                        TrackDetailsItem(
                            modifier = Modifier.weight(1f),
                            text = chapters,
                            onClick = onChaptersClick,
                        )
                        if (onScoreClick != null) {
                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .fillMaxHeight()
                                    .background(appleColors.separator),
                            )
                            TrackDetailsItem(
                                modifier = Modifier.weight(1f),
                                text = score,
                                placeholder = stringResource(MR.strings.score),
                                onClick = onScoreClick,
                            )
                        }
                    }

                    if (onStartDateClick != null && onEndDateClick != null) {
                        AppleInsetDivider(startIndent = 0.dp)
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            TrackDetailsItem(
                                modifier = Modifier.weight(1f),
                                text = startDate,
                                placeholder = stringResource(MR.strings.track_started_reading_date),
                                onClick = onStartDateClick,
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .fillMaxHeight()
                                    .background(appleColors.separator),
                            )
                            TrackDetailsItem(
                                modifier = Modifier.weight(1f),
                                text = endDate,
                                placeholder = stringResource(MR.strings.track_finished_reading_date),
                                onClick = onEndDateClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val UNSET_TEXT_ALPHA = 0.5F

@Composable
fun TrackDetailsItem(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .applePressable(
                pressedScale = 0.96f,
                interactionSource = interactionSource,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.lightImpact()
                    onClick()
                },
            )
            .fillMaxHeight()
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text ?: placeholder,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = AppleTypography.subheadline.tabular(),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (text == null) UNSET_TEXT_ALPHA else 1f),
        )
    }
}

@Composable
private fun TrackInfoItemEmpty(
    tracker: Tracker,
    onNewSearch: () -> Unit,
) {
    val appleColors = LocalAppleColors.current
    val cardColor = if (appleColors.isDark) {
        appleColors.tertiaryGroupedBackground
    } else {
        appleColors.groupedBackground
    }

    AppleGroupedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = AppleShapes.Medium,
        containerColor = cardColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackLogoIcon(tracker)
            Text(
                text = tracker.name,
                style = AppleTypography.subheadline.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ApplePillButton(
                onClick = onNewSearch,
                containerColor = appleColors.accent.copy(alpha = if (appleColors.isDark) 0.22f else 0.12f),
                contentColor = appleColors.accent,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(MR.strings.add_tracking),
                    style = AppleTypography.footnote.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
fun TrackInfoItemMenu(
    onOpenInBrowser: () -> Unit,
    onRemoved: () -> Unit,
    onCopyLink: () -> Unit,
    private: Boolean,
    onTogglePrivate: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    Box(modifier = Modifier.wrapContentSize(Alignment.TopStart)) {
        IconButton(
            onClick = {
                haptics.lightImpact()
                expanded = true
            },
            interactionSource = interactionSource,
            modifier = Modifier
                .clip(AppleShapes.Capsule)
                .applePressable(
                    pressedScale = 0.90f,
                    interactionSource = interactionSource,
                ),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.label_more),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_open_in_browser)) },
                onClick = {
                    onOpenInBrowser()
                    expanded = false
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_copy_link)) },
                onClick = {
                    onCopyLink()
                    expanded = false
                },
            )
            if (onTogglePrivate != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (private) {
                                    MR.strings.action_toggle_private_off
                                } else {
                                    MR.strings.action_toggle_private_on
                                },
                            ),
                        )
                    },
                    onClick = {
                        onTogglePrivate()
                        expanded = false
                    },
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(MR.strings.action_remove),
                        color = LocalAppleColors.current.destructive,
                    )
                },
                onClick = {
                    onRemoved()
                    expanded = false
                },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TrackInfoDialogHomePreviews(
    @PreviewParameter(MangaTrackInfoDialogHomePreviewProvider::class)
    content: @Composable () -> Unit,
) {
    TachiyomiPreviewTheme { content() }
}
