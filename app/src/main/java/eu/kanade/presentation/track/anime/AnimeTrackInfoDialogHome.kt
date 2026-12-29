package eu.kanade.presentation.track.anime

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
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
import androidx.compose.material3.VerticalDivider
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
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.ui.entries.anime.track.AnimeTrackItem
import eu.kanade.tachiyomi.util.lang.toJavaLocalDate
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Add
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.VisibilityOff
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleGroupedCard
import tachiyomi.presentation.core.apple.AppleInsetDivider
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
fun AnimeTrackInfoDialogHome(
    trackItems: List<AnimeTrackItem>?,
    dateFormat: DateTimeFormatter,
    // AM -->
    isSeason: Boolean = false,
    // <-- AM
    onStatusClick: (AnimeTrackItem) -> Unit,
    onEpisodeClick: (AnimeTrackItem) -> Unit,
    onScoreClick: (AnimeTrackItem) -> Unit,
    onStartDateEdit: (AnimeTrackItem) -> Unit,
    onEndDateEdit: (AnimeTrackItem) -> Unit,
    onNewSearch: (AnimeTrackItem) -> Unit,
    onOpenInBrowser: (AnimeTrackItem) -> Unit,
    onRemoved: (AnimeTrackItem) -> Unit,
    onCopyLink: (AnimeTrackItem) -> Unit,
    onTogglePrivate: (AnimeTrackItem) -> Unit,
) {
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion

    Column(
        modifier = Modifier
            .animateContentSize(
                animationSpec = if (reduceMotion) snap() else appleSpring(response = 0.30f, damping = 1.0f),
            )
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .windowInsetsPadding(WindowInsets.systemBars),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when {
            trackItems == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            trackItems.isEmpty() -> Text(text = stringResource(TLMR.strings.track_no_services_available))
        }
        trackItems?.forEach { item ->
            if (item.track != null) {
                val supportsScoring = item.tracker.animeService.getScoreList().isNotEmpty()
                val supportsReadingDates = item.tracker.supportsReadingDates
                val supportsPrivate = item.tracker.supportsPrivateTracking
                TrackInfoItem(
                    title = item.track.title,
                    tracker = item.tracker,
                    // AM -->
                    isSeason = isSeason,
                    // <-- AM
                    status = (item.tracker as? AnimeTracker)?.getStatusForAnime(item.track.status),
                    onStatusClick = { onStatusClick(item) },
                    episodes = "${item.track.lastEpisodeSeen.toInt()}".let {
                        val totalEpisodes = item.track.totalEpisodes
                        if (totalEpisodes > 0) {
                            // Add known total episode count
                            "$it / $totalEpisodes"
                        } else {
                            it
                        }
                    },
                    onEpisodesClick = { onEpisodeClick(item) },
                    score = item.tracker.animeService.displayScore(item.track)
                        .takeIf { supportsScoring && item.track.score != 0.0 },
                    onScoreClick = { onScoreClick(item) }
                        .takeIf { supportsScoring },
                    startDate = remember(item.track.startDate) {
                        dateFormat.format(
                            item.track.startDate.toJavaLocalDate(),
                        )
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
    // AM -->
    isSeason: Boolean = false,
    // <-- AM
    status: StringResource?,
    onStatusClick: () -> Unit,
    episodes: String,
    onEpisodesClick: () -> Unit,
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

    AppleGroupedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = AppleShapes.Medium,
        containerColor = appleColors.tertiaryGroupedBackground,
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
                        .clip(AppleShapes.Small)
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
                        .padding(start = 14.dp, end = 8.dp),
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
                VerticalDivider(
                    modifier = Modifier.height(24.dp),
                    color = appleColors.separator,
                )
                AnimeTrackInfoItemMenu(
                    onOpenInBrowser = onOpenInBrowser,
                    onRemoved = onRemoved,
                    onCopyLink = onCopyLink,
                    private = private,
                    onTogglePrivate = onTogglePrivate,
                )
            }

            // AM (hide detail boxes for seasons) -->
            if (!isSeason) {
                AppleGroupedCard(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth(),
                    shape = AppleShapes.Small,
                    containerColor = appleColors.secondaryGroupedBackground,
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        AnimeTrackDetailsItem(
                            modifier = Modifier.weight(1f),
                            text = status?.let { stringResource(it) } ?: "",
                            onClick = onStatusClick,
                        )
                        VerticalDivider(color = appleColors.separator)
                        AnimeTrackDetailsItem(
                            modifier = Modifier.weight(1f),
                            text = episodes,
                            onClick = onEpisodesClick,
                        )
                        if (onScoreClick != null) {
                            VerticalDivider(color = appleColors.separator)
                            AnimeTrackDetailsItem(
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
                            AnimeTrackDetailsItem(
                                modifier = Modifier.weight(1f),
                                text = startDate,
                                placeholder = stringResource(MR.strings.track_started_reading_date),
                                onClick = onStartDateClick,
                            )
                            VerticalDivider(color = appleColors.separator)
                            AnimeTrackDetailsItem(
                                modifier = Modifier.weight(1f),
                                text = endDate,
                                placeholder = stringResource(MR.strings.track_finished_reading_date),
                                onClick = onEndDateClick,
                            )
                        }
                    }
                }
            }
            // <-- AM
        }
    }
}

private const val UNSET_TEXT_ALPHA = 0.5f

@Composable
private fun AnimeTrackDetailsItem(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .applePressable(pressedScale = 0.96f, interactionSource = interactionSource)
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
            style = AppleTypography.subheadline.tabular().copy(
                fontWeight = if (text != null) FontWeight.Medium else FontWeight.Normal,
            ),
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
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }

    AppleGroupedCard(
        modifier = Modifier
            .fillMaxWidth()
            .applePressable(pressedScale = 0.98f, interactionSource = interactionSource),
        shape = AppleShapes.Medium,
        containerColor = appleColors.tertiaryGroupedBackground,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        haptics.lightImpact()
                        onNewSearch()
                    },
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TrackLogoIcon(tracker)
            Text(
                text = stringResource(MR.strings.add_tracking),
                style = AppleTypography.callout.copy(fontWeight = FontWeight.SemiBold),
                color = appleColors.accent,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = MaterialSymbols.Rounded.Add,
                contentDescription = null,
                tint = appleColors.accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AnimeTrackInfoItemMenu(
    onOpenInBrowser: () -> Unit,
    onRemoved: () -> Unit,
    onCopyLink: () -> Unit,
    private: Boolean,
    onTogglePrivate: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    val appleColors = LocalAppleColors.current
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
                .applePressable(pressedScale = 0.90f, interactionSource = interactionSource),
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
            val browserInteraction = remember { MutableInteractionSource() }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(MR.strings.action_open_in_browser),
                        style = AppleTypography.callout,
                    )
                },
                onClick = {
                    haptics.lightImpact()
                    onOpenInBrowser()
                    expanded = false
                },
                interactionSource = browserInteraction,
                modifier = Modifier.applePressable(pressedScale = 0.97f, interactionSource = browserInteraction),
            )
            val copyInteraction = remember { MutableInteractionSource() }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(MR.strings.action_copy_link),
                        style = AppleTypography.callout,
                    )
                },
                onClick = {
                    haptics.lightImpact()
                    onCopyLink()
                    expanded = false
                },
                interactionSource = copyInteraction,
                modifier = Modifier.applePressable(pressedScale = 0.97f, interactionSource = copyInteraction),
            )
            if (onTogglePrivate != null) {
                val privateInteraction = remember { MutableInteractionSource() }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(
                                if (private) {
                                    MR.strings.action_toggle_private_off
                                } else {
                                    MR.strings.action_toggle_private_on
                                },
                            ),
                            style = AppleTypography.callout,
                        )
                    },
                    onClick = {
                        haptics.segmentTick()
                        onTogglePrivate()
                        expanded = false
                    },
                    interactionSource = privateInteraction,
                    modifier = Modifier.applePressable(pressedScale = 0.97f, interactionSource = privateInteraction),
                )
            }
            val removeInteraction = remember { MutableInteractionSource() }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(MR.strings.action_remove),
                        style = AppleTypography.callout,
                        color = appleColors.destructive,
                    )
                },
                onClick = {
                    haptics.lightImpact()
                    onRemoved()
                    expanded = false
                },
                interactionSource = removeInteraction,
                modifier = Modifier.applePressable(pressedScale = 0.97f, interactionSource = removeInteraction),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TrackInfoDialogHomePreviews(
    @PreviewParameter(AnimeTrackInfoDialogHomePreviewProvider::class)
    content: @Composable () -> Unit,
) {
    TachiyomiPreviewTheme { content() }
}
