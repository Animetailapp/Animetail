package eu.kanade.presentation.entries.anime.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.SuggestionChip
import eu.kanade.presentation.entries.components.DotSeparatorText
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.theme.LocalCoverAmbientColor
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.source.anime.getNameForAnimeInfo
import eu.kanade.tachiyomi.util.system.copyToClipboard
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.AttachMoney
import mihon.icons.materialsymbols.rounded.Block
import mihon.icons.materialsymbols.rounded.Brush
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Done
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.HourglassEmpty
import mihon.icons.materialsymbols.rounded.Pause
import mihon.icons.materialsymbols.rounded.Person
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Schedule
import mihon.icons.materialsymbols.rounded.Sync
import mihon.icons.materialsymbols.rounded.Warning
import mihon.icons.materialsymbols.roundedfilled.Favorite
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeRelationGroup
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.apple.AppleActivitySpinner
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.applePressable
import tachiyomi.presentation.core.apple.appleSpring
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.clickableNoIndication
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.secondaryItemAlpha
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.Instant

private val whitespaceLineRegex = Regex("[\\r\\n]{2,}", setOf(RegexOption.MULTILINE))

@Composable
fun AnimeInfoBox(
    isTabletUi: Boolean,
    appBarPadding: Dp,
    anime: Anime,
    source: AnimeSource,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val accessibility = LocalAppleAccessibility.current
    val ambientColor = LocalCoverAmbientColor.current ?: appleColors.ambientHeroGlow
    val groupedBackground = appleColors.groupedBackground

    Box(modifier = modifier.clipToBounds()) {
        // Atmospheric artwork backdrop
        val backdropFadeColors = listOf(
            Color.Transparent,
            groupedBackground.copy(alpha = 0.65f),
            groupedBackground,
        )
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(anime)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (accessibility.reduceTransparency) {
                        Modifier
                    } else {
                        Modifier.blur(12.dp)
                    },
                )
                .alpha(if (accessibility.reduceTransparency) 0.10f else 0.24f)
                .drawWithContent {
                    drawContent()
                    drawRect(brush = Brush.verticalGradient(colors = backdropFadeColors))
                },
        )

        // Soft radial ambient glow tinted by cover palette
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    val glowRadius = (size.maxDimension * 0.95f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ambientColor.copy(alpha = if (appleColors.isDark) 0.30f else 0.20f),
                                ambientColor.copy(alpha = if (appleColors.isDark) 0.10f else 0.06f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.22f),
                            radius = glowRadius,
                        ),
                    )
                    drawRect(brush = Brush.verticalGradient(colors = backdropFadeColors))
                },
        )

        // Anime & source info
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            if (!isTabletUi) {
                AnimeAndSourceTitlesSmall(
                    appBarPadding = appBarPadding,
                    anime = anime,
                    source = source,
                    isStubSource = isStubSource,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                )
            } else {
                AnimeAndSourceTitlesLarge(
                    appBarPadding = appBarPadding,
                    anime = anime,
                    source = source,
                    isStubSource = isStubSource,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                )
            }
        }
    }
}

@Composable
fun AnimeActionRow(
    favorite: Boolean,
    trackingCount: Int,
    // AM -->
    isSyncingTrackers: Boolean,
    // <-- AM
    nextUpdate: Instant?,
    isUserIntervalMode: Boolean,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: (() -> Unit)?,
    onEditIntervalClicked: (() -> Unit)?,
    onEditCategory: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    val nextUpdateDays = remember(nextUpdate) {
        return@remember if (nextUpdate != null) {
            val now = Clock.System.now()
            now.daysUntil(nextUpdate, TimeZone.currentSystemDefault()).coerceAtLeast(0)
        } else {
            null
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimeActionButton(
            title = if (favorite) {
                stringResource(MR.strings.in_library)
            } else {
                stringResource(MR.strings.add_to_library)
            },
            icon = if (favorite) MaterialSymbols.RoundedFilled.Favorite else Icons.Outlined.FavoriteBorder,
            active = favorite,
            color = if (favorite) appleColors.accent else inactiveColor,
            onClick = onAddToLibraryClicked,
            onLongClick = onEditCategory,
        )

        if (onTrackingClicked != null) {
            val isTracked = trackingCount > 0 || isSyncingTrackers
            AnimeActionButton(
                title = if (trackingCount == 0) {
                    stringResource(MR.strings.manga_tracking_tab)
                } else {
                    pluralStringResource(MR.plurals.num_trackers, count = trackingCount, trackingCount)
                },
                active = isTracked,
                color = if (isTracked) appleColors.accent else inactiveColor,
                onClick = onTrackingClicked,
            ) {
                if (isSyncingTrackers) {
                    AppleActivitySpinner(
                        modifier = Modifier.size(20.dp),
                        color = appleColors.accent,
                    )
                } else if (trackingCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Done,
                            contentDescription = null,
                            tint = appleColors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Sync,
                        contentDescription = null,
                        tint = inactiveColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        AnimeActionButton(
            title = when (nextUpdateDays) {
                null -> stringResource(MR.strings.not_applicable)

                0 -> stringResource(MR.strings.manga_interval_expected_update_soon)

                else -> pluralStringResource(
                    MR.plurals.day,
                    count = nextUpdateDays,
                    nextUpdateDays,
                )
            },
            icon = MaterialSymbols.Rounded.HourglassEmpty,
            active = isUserIntervalMode,
            color = if (isUserIntervalMode) appleColors.accent else inactiveColor,
            onClick = { onEditIntervalClicked?.invoke() },
        )

        if (onWebViewClicked != null) {
            AnimeActionButton(
                title = stringResource(MR.strings.action_web_view),
                icon = MaterialSymbols.Rounded.Public,
                active = false,
                color = inactiveColor,
                onClick = onWebViewClicked,
                onLongClick = onWebViewLongClicked,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpandableAnimeDescription(
    defaultExpandState: Boolean,
    description: String?,
    tagsProvider: () -> List<String>?,
    notes: String,
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,
    onEditNotes: () -> Unit,
    relations: List<AnimeRelationGroup>,
    onRelatedClick: (Anime) -> Unit,
    onRelatedLongClick: (Anime) -> Unit,
    relatedDisplayMode: LibraryDisplayMode,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion
    val haptics = currentAppleHaptics()

    Column(modifier = modifier) {
        val (expanded, onExpanded) = rememberSaveable {
            mutableStateOf(defaultExpandState)
        }
        val desc =
            description.takeIf { !it.isNullOrBlank() } ?: stringResource(
                MR.strings.description_placeholder,
            )
        val trimmedDescription = remember(desc) {
            desc
                .replace(whitespaceLineRegex, "\n")
                .trimEnd()
        }
        AnimeSummary(
            expandedDescription = desc,
            shrunkDescription = trimmedDescription,
            expanded = expanded,
            notes = notes,
            onEditNotesClicked = onEditNotes,
            relations = relations,
            onRelatedClick = onRelatedClick,
            onRelatedLongClick = onRelatedLongClick,
            relatedDisplayMode = relatedDisplayMode,
            modifier = Modifier
                .padding(top = 8.dp)
                .padding(horizontal = 16.dp)
                .clickableNoIndication {
                    haptics.lightImpact()
                    onExpanded(!expanded)
                },
        )
        val tags = tagsProvider()
        if (!tags.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .padding(vertical = 10.dp)
                    .animateContentSize(
                        animationSpec = if (reduceMotion) snap() else appleSpring(response = 0.35f, damping = 1.0f),
                    )
                    .fillMaxWidth(),
            ) {
                var showMenu by remember { mutableStateOf(false) }
                var tagSelected by remember { mutableStateOf("") }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    val searchInteraction = remember { MutableInteractionSource() }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(MR.strings.action_search),
                                style = AppleTypography.callout,
                            )
                        },
                        onClick = {
                            haptics.lightImpact()
                            onTagSearch(tagSelected)
                            showMenu = false
                        },
                        interactionSource = searchInteraction,
                        modifier = Modifier.applePressable(pressedScale = 0.97f, interactionSource = searchInteraction),
                    )
                    val copyInteraction = remember { MutableInteractionSource() }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(MR.strings.action_copy_to_clipboard),
                                style = AppleTypography.callout,
                            )
                        },
                        onClick = {
                            haptics.lightImpact()
                            onCopyTagToClipboard(tagSelected)
                            showMenu = false
                        },
                        interactionSource = copyInteraction,
                        modifier = Modifier.applePressable(pressedScale = 0.97f, interactionSource = copyInteraction),
                    )
                }
                if (expanded) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tags.forEach {
                            TagsChip(
                                modifier = DefaultTagChipModifier,
                                text = it,
                                onClick = {
                                    tagSelected = it
                                    showMenu = true
                                },
                            )
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(items = tags) {
                            TagsChip(
                                modifier = DefaultTagChipModifier,
                                text = it,
                                onClick = {
                                    tagSelected = it
                                    showMenu = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeAndSourceTitlesLarge(
    appBarPadding: Dp,
    anime: Anime,
    source: AnimeSource,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
) {
    // KMK -->
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val usePanoramaCover by uiPreferences.usePanoramaCoverMangaInfo.collectAsState()
    // KMK <--

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // KMK -->
        if (usePanoramaCover) {
            ItemCover.Thumb(
                modifier = Modifier.fillMaxWidth(),
                data = ImageRequest.Builder(LocalContext.current)
                    .data(anime)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(MR.strings.manga_cover),
                onClick = onCoverClick,
                sharedElementKey = "anime_cover_${anime.id}",
            )
        } else {
            // KMK <--
            ItemCover.Book(
                modifier = Modifier.fillMaxWidth(0.65f),
                data = ImageRequest.Builder(LocalContext.current)
                    .data(anime)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(MR.strings.manga_cover),
                onClick = onCoverClick,
                sharedElementKey = "anime_cover_${anime.id}",
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        AnimeContentInfo(
            title = anime.title,
            author = anime.author,
            artist = anime.artist,
            status = anime.status,
            source = source,
            isStubSource = isStubSource,
            doSearch = doSearch,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AnimeAndSourceTitlesSmall(
    appBarPadding: Dp,
    anime: Anime,
    source: AnimeSource,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
) {
    // KMK -->
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val usePanoramaCover by uiPreferences.usePanoramaCoverMangaInfo.collectAsState()
    val topAlignCover by uiPreferences.topAlignCover.collectAsState()
    // KMK <--

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp, bottom = 12.dp),
    ) {
        // KMK -->
        if (usePanoramaCover) {
            // Show panoramic cover at full width first
            ItemCover.Thumb(
                modifier = Modifier.fillMaxWidth(),
                data = ImageRequest.Builder(LocalContext.current)
                    .data(anime)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(MR.strings.manga_cover),
                onClick = onCoverClick,
                sharedElementKey = "anime_cover_${anime.id}",
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        // KMK <--

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // KMK -->
            if (!usePanoramaCover) {
                // KMK <--
                ItemCover.Book(
                    modifier = Modifier
                        .sizeIn(maxWidth = 108.dp)
                        .align(if (topAlignCover) Alignment.Top else Alignment.CenterVertically),
                    data = ImageRequest.Builder(LocalContext.current)
                        .data(anime)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(MR.strings.manga_cover),
                    onClick = onCoverClick,
                    sharedElementKey = "anime_cover_${anime.id}",
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AnimeContentInfo(
                    title = anime.title,
                    author = anime.author,
                    artist = anime.artist,
                    status = anime.status,
                    source = source,
                    isStubSource = isStubSource,
                    doSearch = doSearch,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.AnimeContentInfo(
    title: String,
    author: String?,
    artist: String?,
    status: Long,
    source: AnimeSource,
    isStubSource: Boolean,
    doSearch: (query: String, global: Boolean) -> Unit,
    textAlign: TextAlign? = LocalTextStyle.current.textAlign,
) {
    val context = LocalContext.current
    val haptics = currentAppleHaptics()

    Text(
        text = title.ifBlank { stringResource(MR.strings.unknown_title) },
        style = AppleTypography.title2,
        modifier = Modifier.clickableNoIndication(
            onLongClick = {
                if (title.isNotBlank()) {
                    haptics.contextClick()
                    context.copyToClipboard(title, title)
                }
            },
            onClick = { if (title.isNotBlank()) doSearch(title, true) },
        ),
        textAlign = textAlign,
    )

    Spacer(modifier = Modifier.height(2.dp))

    Row(
        modifier = Modifier.secondaryItemAlpha(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Person,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = author?.takeIf { it.isNotBlank() }
                ?: stringResource(MR.strings.unknown_author),
            style = AppleTypography.subheadline.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier
                .clickableNoIndication(
                    onLongClick = {
                        if (!author.isNullOrBlank()) {
                            haptics.contextClick()
                            context.copyToClipboard(author, author)
                        }
                    },
                    onClick = { if (!author.isNullOrBlank()) doSearch(author, true) },
                ),
            textAlign = textAlign,
        )
    }

    if (!artist.isNullOrBlank() && author != artist) {
        Row(
            modifier = Modifier.secondaryItemAlpha(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Brush,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = artist,
                style = AppleTypography.subheadline.copy(fontWeight = FontWeight.Medium),
                modifier = Modifier
                    .clickableNoIndication(
                        onLongClick = {
                            haptics.contextClick()
                            context.copyToClipboard(artist, artist)
                        },
                        onClick = { doSearch(artist, true) },
                    ),
                textAlign = textAlign,
            )
        }
    }

    Spacer(modifier = Modifier.height(2.dp))

    Row(
        modifier = Modifier.secondaryItemAlpha(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = when (status) {
                SAnime.ONGOING.toLong() -> MaterialSymbols.Rounded.Schedule
                SAnime.COMPLETED.toLong() -> MaterialSymbols.Rounded.DoneAll
                SAnime.LICENSED.toLong() -> MaterialSymbols.Rounded.AttachMoney
                SAnime.PUBLISHING_FINISHED.toLong() -> MaterialSymbols.Rounded.Done
                SAnime.CANCELLED.toLong() -> MaterialSymbols.Rounded.Close
                SAnime.ON_HIATUS.toLong() -> MaterialSymbols.Rounded.Pause
                SAnime.UPCOMING.toLong() -> ImageVector.vectorResource(R.drawable.ic_calendar_clock_24dp)
                else -> MaterialSymbols.Rounded.Block
            },
            contentDescription = null,
            modifier = Modifier
                .padding(end = 4.dp)
                .size(16.dp),
        )
        ProvideTextStyle(AppleTypography.footnote) {
            Text(
                text = when (status) {
                    SAnime.ONGOING.toLong() -> stringResource(MR.strings.ongoing)
                    SAnime.COMPLETED.toLong() -> stringResource(MR.strings.completed)
                    SAnime.LICENSED.toLong() -> stringResource(MR.strings.licensed)
                    SAnime.PUBLISHING_FINISHED.toLong() -> stringResource(MR.strings.publishing_finished)
                    SAnime.CANCELLED.toLong() -> stringResource(MR.strings.cancelled)
                    SAnime.ON_HIATUS.toLong() -> stringResource(MR.strings.on_hiatus)
                    SAnime.UPCOMING.toLong() -> stringResource(AYMR.strings.upcoming)
                    else -> stringResource(MR.strings.unknown)
                },
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
            DotSeparatorText()
            if (isStubSource) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Warning,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(16.dp),
                    tint = LocalAppleColors.current.destructive,
                )
            }
            val sourceContext = LocalContext.current
            val sourcePreferences = remember { sourceContext.appGraph.sourcePreferences }
            Text(
                text = source.getNameForAnimeInfo(sourcePreferences),
                modifier = Modifier.clickableNoIndication {
                    doSearch(
                        source.query(),
                        false,
                    )
                },
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
        }
    }
}

private fun AnimeSource.query(): String = """src:"$name" lang:$lang""".takeIf { name.isNotBlank() } ?: "srcid:$id"

@Composable
private fun AnimeSummary(
    expandedDescription: String,
    shrunkDescription: String,
    notes: String,
    expanded: Boolean,
    onEditNotesClicked: () -> Unit,
    relations: List<AnimeRelationGroup>,
    onRelatedClick: (Anime) -> Unit,
    onRelatedLongClick: (Anime) -> Unit,
    relatedDisplayMode: LibraryDisplayMode,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion
    val animProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else appleSpring(response = 0.35f, damping = 1.0f),
        label = "animeSummaryExpand",
    )
    Layout(
        modifier = modifier.clipToBounds(),
        contents = listOf(
            {
                Text(
                    // Shows at least 3 lines if no notes
                    // when there are notes show 6
                    text = if (notes.isBlank()) "\n\n" else "\n\n\n\n\n",
                    style = AppleTypography.callout,
                )
            },
            {
                Column {
                    AnimeNotesSection(
                        content = notes,
                        expanded = true,
                        onEditNotes = onEditNotesClicked,
                    )
                    Text(
                        text = expandedDescription,
                        style = AppleTypography.callout,
                    )
                }
            },
            {
                Column {
                    AnimeNotesSection(
                        content = notes,
                        expanded = expanded,
                        onEditNotes = onEditNotesClicked,
                    )
                    SelectionContainer {
                        Text(
                            text = if (expanded) expandedDescription else shrunkDescription,
                            maxLines = Int.MAX_VALUE,
                            style = AppleTypography.callout,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.secondaryItemAlpha(),
                        )
                    }
                }
            },
            {
                Column {
                    if (relations.isNotEmpty()) {
                        RelatedAnimeRows(
                            relations = relations,
                            onRelatedClick = onRelatedClick,
                            onRelatedLongClick = onRelatedLongClick,
                            displayMode = relatedDisplayMode,
                        )
                    }
                }
            },
            {
                val colors = listOf(Color.Transparent, appleColors.groupedBackground)
                Box(
                    modifier = Modifier.background(Brush.verticalGradient(colors = colors)),
                    contentAlignment = Alignment.Center,
                ) {
                    val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_caret_down)
                    Icon(
                        painter = rememberAnimatedVectorPainter(image, !expanded),
                        contentDescription = stringResource(
                            if (expanded) MR.strings.manga_info_collapse else MR.strings.manga_info_expand,
                        ),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.background(Brush.radialGradient(colors = colors.asReversed())),
                    )
                }
            },
        ),
    ) { (shrunk, expandedContent, actual, related, scrim), constraints ->
        val shrunkHeight = shrunk.single()
            .measure(constraints)
            .height
        val expandedHeight = expandedContent.single()
            .measure(constraints)
            .height
        val heightDelta = expandedHeight - shrunkHeight
        val scrimHeight = 24.dp.roundToPx()

        val actualPlaceable = actual.single()
            .measure(constraints)
        val relatedPlaceable = related.single()
            .measure(constraints)
        val scrimPlaceable = scrim.single()
            .measure(Constraints.fixed(width = constraints.maxWidth, height = scrimHeight))

        val descriptionHeight = shrunkHeight + ((heightDelta + scrimHeight) * animProgress).roundToInt()
        val relatedHeight = (relatedPlaceable.height * animProgress).roundToInt()
        val bottomPadding = if (relatedPlaceable.height > 0) {
            (16.dp.roundToPx() * animProgress).roundToInt()
        } else {
            0
        }

        layout(constraints.maxWidth, descriptionHeight + relatedHeight + bottomPadding) {
            actualPlaceable.place(0, 0)
            relatedPlaceable.place(0, descriptionHeight)

            val scrimY = descriptionHeight + relatedHeight + bottomPadding - scrimHeight
            scrimPlaceable.place(0, scrimY)
        }
    }
}

private val DefaultTagChipModifier = Modifier.padding(vertical = 2.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagsChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptics = currentAppleHaptics()
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        SuggestionChip(
            modifier = modifier,
            onClick = {
                haptics.lightImpact()
                onClick()
            },
            onLongClick = {
                haptics.contextClick()
                onClick()
            },
            label = {
                Text(
                    text = text,
                    style = AppleTypography.caption1,
                )
            },
        )
    }
}

@Composable
private fun RowScope.AnimeActionButton(
    title: String,
    icon: ImageVector,
    active: Boolean,
    color: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    AnimeActionButton(
        title = title,
        active = active,
        color = color,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun RowScope.AnimeActionButton(
    title: String,
    active: Boolean,
    color: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val appleColors = LocalAppleColors.current
    val accessibility = LocalAppleAccessibility.current
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor = if (active) {
        appleColors.accent.copy(alpha = if (appleColors.isDark) 0.18f else 0.12f)
    } else {
        appleColors.secondaryGroupedBackground
    }
    val borderColor = if (active) {
        appleColors.accent.copy(alpha = if (accessibility.increaseContrast) 0.70f else 0.30f)
    } else {
        appleColors.separator.copy(alpha = if (accessibility.increaseContrast) 0.85f else 0.35f)
    }
    val borderWidth = if (accessibility.increaseContrast) 1.dp else 0.5.dp

    Column(
        modifier = Modifier
            .weight(1f)
            .applePressable(
                pressedScale = 0.95f,
                interactionSource = interactionSource,
            )
            .clip(AppleShapes.Medium)
            .background(color = containerColor, shape = AppleShapes.Medium)
            .border(width = borderWidth, color = borderColor, shape = AppleShapes.Medium)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.lightImpact()
                    onClick()
                },
                onLongClick = onLongClick?.let {
                    {
                        haptics.contextClick()
                        it()
                    }
                },
            )
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        content()
        Text(
            text = title,
            color = color,
            style = AppleTypography.caption2.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
