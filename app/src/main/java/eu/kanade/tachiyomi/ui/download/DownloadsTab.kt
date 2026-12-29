package eu.kanade.tachiyomi.ui.download

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.NestedMenuItem
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.anime.animeDownloadTab
import eu.kanade.tachiyomi.ui.download.manga.MangaDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.manga.mangaDownloadTab
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import mihon.core.navigation.AnimeDownloadIssuesRoute
import mihon.core.navigation.LocalNavigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DeleteSweep
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleGlassTier
import tachiyomi.presentation.core.apple.AppleSegmentedControl
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.appleGlass
import tachiyomi.presentation.core.apple.applePressable
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun DownloadsTab() {
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val appleColors = LocalAppleColors.current
    val animeViewModel = metroViewModel<AnimeDownloadQueueViewModel>()
    val mangaScreenModel = metroViewModel<MangaDownloadQueueViewModel>()
    val animeDownloadList by animeViewModel.composeState.collectAsStateWithLifecycle()
    val mangaDownloadList by mangaScreenModel.composeState.collectAsStateWithLifecycle()
    val animeDownloadCount by remember {
        derivedStateOf { animeDownloadList.sumOf { it.downloads.size } }
    }
    val mangaDownloadCount by remember {
        derivedStateOf { mangaDownloadList.sumOf { it.downloads.size } }
    }

    val state = rememberPagerState(
        initialPage = remember {
            initialQueuePage(anime = animeViewModel.queueActivity(), manga = mangaScreenModel.queueActivity())
        },
    ) { 2 }
    val snackbarHostState = remember { SnackbarHostState() }
    var showCancelAllDialog by remember { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    var fabExpanded by remember { mutableStateOf(true) }
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                fabExpanded = available.y >= 0
                return scrollBehavior.nestedScrollConnection.onPreScroll(available, source)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                return scrollBehavior.nestedScrollConnection.onPostScroll(consumed, available, source)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                return scrollBehavior.nestedScrollConnection.onPreFling(available)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return scrollBehavior.nestedScrollConnection.onPostFling(consumed, available)
            }
        }
    }

    Scaffold(
        containerColor = appleColors.groupedBackground,
        topBar = {
            AppBar(
                titleContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(MR.strings.label_download_queue),
                            maxLines = 1,
                            modifier = Modifier.weight(1f, false),
                            overflow = TextOverflow.Ellipsis,
                        )
                        val activeDownloadCount = if (state.currentPage == 0) {
                            animeDownloadCount
                        } else {
                            mangaDownloadCount
                        }
                        if (activeDownloadCount > 0) {
                            val pillAlpha = if (isSystemInDarkTheme()) 0.12f else 0.08f
                            Pill(
                                text = "$activeDownloadCount",
                                modifier = Modifier.padding(start = 4.dp),
                                color = MaterialTheme.colorScheme.onBackground
                                    .copy(alpha = pillAlpha),
                                fontSize = 14.sp,
                            )
                        }
                    }
                },
                navigateUp = navigator::pop,
                actions = {
                    when (state.currentPage) {
                        0 -> AnimeActions(animeViewModel, animeDownloadList)
                        1 -> MangaActions(mangaScreenModel, mangaDownloadList)
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            AnimatedVisibility(
                visible = when (state.currentPage) {
                    0 -> animeDownloadList.isNotEmpty()
                    1 -> mangaDownloadList.isNotEmpty()
                    else -> false
                },
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val animeIsRunning by animeViewModel.isDownloaderRunning.collectAsStateWithLifecycle()
                val mangaIsRunning by mangaScreenModel.isDownloaderRunning.collectAsStateWithLifecycle()
                var sortExpanded by remember { mutableStateOf(false) }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val (isRunning, pauseLabel, togglePause) = when (state.currentPage) {
                        0 -> Triple(
                            animeIsRunning,
                            stringResource(
                                if (animeIsRunning) AYMR.strings.action_stop else AYMR.strings.action_continue,
                            ),
                            {
                                if (animeIsRunning) {
                                    animeViewModel.pauseDownloads()
                                } else {
                                    animeViewModel.startDownloads()
                                }
                            },
                        )

                        else -> Triple(
                            mangaIsRunning,
                            stringResource(
                                if (mangaIsRunning) MR.strings.action_pause else MR.strings.action_resume,
                            ),
                            {
                                if (mangaIsRunning) {
                                    mangaScreenModel.pauseDownloads()
                                } else {
                                    mangaScreenModel.startDownloads()
                                }
                            },
                        )
                    }

                    GlassPillAction(
                        icon = if (isRunning) Icons.Outlined.Pause else Icons.Filled.PlayArrow,
                        label = if (fabExpanded) pauseLabel else null,
                        contentDescription = pauseLabel,
                        tint = appleColors.accent,
                        onClick = togglePause,
                    )

                    Box {
                        GlassPillAction(
                            icon = Icons.AutoMirrored.Outlined.Sort,
                            label = null,
                            contentDescription = stringResource(MR.strings.action_sort),
                            tint = MaterialTheme.colorScheme.onSurface,
                            onClick = { sortExpanded = true },
                        )
                        if (state.currentPage == 0) {
                            AnimeSortMenu(
                                expanded = sortExpanded,
                                onDismissRequest = { sortExpanded = false },
                                animeViewModel = animeViewModel,
                            )
                        } else {
                            MangaSortMenu(
                                expanded = sortExpanded,
                                onDismissRequest = { sortExpanded = false },
                                mangaScreenModel = mangaScreenModel,
                            )
                        }
                    }

                    GlassPillAction(
                        icon = MaterialSymbols.Rounded.DeleteSweep,
                        label = null,
                        contentDescription = stringResource(MR.strings.action_cancel_all),
                        tint = appleColors.destructive,
                        onClick = { showCancelAllDialog = true },
                    )
                }
            }
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.padding(
                top = contentPadding.calculateTopPadding(),
                start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
                end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(appleColors.groupedBackground)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                AppleSegmentedControl(
                    items = listOf(
                        stringResource(AYMR.strings.label_anime),
                        stringResource(AYMR.strings.label_manga),
                    ),
                    selectedIndex = state.currentPage,
                    onSelect = { index ->
                        scope.launch { state.animateScrollToPage(index) }
                    },
                    badgeCounts = listOf(
                        animeDownloadCount.takeIf { it > 0 },
                        mangaDownloadCount.takeIf { it > 0 },
                    ),
                )
            }

            HorizontalPager(
                modifier = Modifier.fillMaxSize(),
                state = state,
                verticalAlignment = Alignment.Top,
                pageNestedScrollConnection = nestedScrollConnection,
            ) { page ->
                when (page) {
                    0 -> animeDownloadTab(
                        nestedScrollConnection,
                    ).content(
                        PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                        snackbarHostState,
                    )

                    1 -> mangaDownloadTab(
                        nestedScrollConnection,
                    ).content(
                        PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                        snackbarHostState,
                    )
                }
            }
        }
    }

    if (showCancelAllDialog) {
        AlertDialog(
            onDismissRequest = { showCancelAllDialog = false },
            shape = AppleShapes.Dialog,
            title = { Text(text = stringResource(MR.strings.action_cancel_all)) },
            text = { Text(text = stringResource(MR.strings.are_you_sure)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (state.currentPage == 0) {
                            animeViewModel.clearQueue()
                        } else {
                            mangaScreenModel.clearQueue()
                        }
                        showCancelAllDialog = false
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelAllDialog = false }) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun GlassPillAction(
    icon: ImageVector,
    label: String?,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .applePressable(
                pressedScale = 0.94f,
                interactionSource = interactionSource,
            )
            .appleGlass(
                tier = AppleGlassTier.Capsule,
                shape = AppleShapes.Capsule,
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.lightImpact()
                    onClick()
                },
            )
            .padding(horizontal = if (label != null) 16.dp else 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (label == null) contentDescription else null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        if (label != null) {
            Text(
                text = label,
                style = AppleTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AnimeActions(
    animeViewModel: AnimeDownloadQueueViewModel,
    animeDownloadList: List<DownloadQueueSection>,
) {
    val navigator = LocalNavigator.current
    val issuesAction = AppBar.OverflowAction(
        title = stringResource(TLMR.strings.label_recent_download_issues),
        onClick = { navigator.push(AnimeDownloadIssuesRoute) },
    )
    if (animeDownloadList.isEmpty()) {
        AppBarActions(persistentListOf(issuesAction))
    } else {
        var sortExpanded by remember { mutableStateOf(false) }
        AnimeSortMenu(
            expanded = sortExpanded,
            onDismissRequest = { sortExpanded = false },
            animeViewModel = animeViewModel,
        )

        AppBarActions(
            persistentListOf(
                AppBar.Action(
                    title = stringResource(MR.strings.action_sort),
                    icon = Icons.AutoMirrored.Outlined.Sort,
                    onClick = { sortExpanded = true },
                ),
                AppBar.OverflowAction(
                    title = stringResource(MR.strings.action_cancel_all),
                    onClick = { animeViewModel.clearQueue() },
                ),
                issuesAction,
            ),
        )
    }
}

@Composable
private fun AnimeSortMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    animeViewModel: AnimeDownloadQueueViewModel,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        NestedMenuItem(
            text = { Text(text = stringResource(MR.strings.action_order_by_upload_date)) },
            children = { closeMenu ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_newest)) },
                    onClick = {
                        animeViewModel.reorderComposeQueue(
                            {
                                it.episode.let { e ->
                                    e.dateUploadOverride.takeIf { d -> d > 0 }
                                        ?: e.dateUpload
                                }
                            },
                            true,
                        )
                        closeMenu()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_oldest)) },
                    onClick = {
                        animeViewModel.reorderComposeQueue(
                            {
                                it.episode.let { e ->
                                    e.dateUploadOverride.takeIf { d -> d > 0 }
                                        ?: e.dateUpload
                                }
                            },
                            false,
                        )
                        closeMenu()
                    },
                )
            },
        )
        NestedMenuItem(
            text = {
                Text(
                    text = stringResource(AYMR.strings.action_order_by_episode_number),
                )
            },
            children = { closeMenu ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_asc)) },
                    onClick = {
                        animeViewModel.reorderComposeQueue(
                            { it.episode.episodeNumber },
                            false,
                        )
                        closeMenu()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_desc)) },
                    onClick = {
                        animeViewModel.reorderComposeQueue(
                            { it.episode.episodeNumber },
                            true,
                        )
                        closeMenu()
                    },
                )
            },
        )
    }
}

@Composable
private fun MangaActions(
    mangaScreenModel: MangaDownloadQueueViewModel,
    mangaDownloadList: List<DownloadQueueSection>,
) {
    if (mangaDownloadList.isNotEmpty()) {
        var sortExpanded by remember { mutableStateOf(false) }
        MangaSortMenu(
            expanded = sortExpanded,
            onDismissRequest = { sortExpanded = false },
            mangaScreenModel = mangaScreenModel,
        )

        AppBarActions(
            persistentListOf(
                AppBar.Action(
                    title = stringResource(MR.strings.action_sort),
                    icon = Icons.AutoMirrored.Outlined.Sort,
                    onClick = { sortExpanded = true },
                ),
                AppBar.OverflowAction(
                    title = stringResource(MR.strings.action_cancel_all),
                    onClick = { mangaScreenModel.clearQueue() },
                ),
            ),
        )
    }
}

@Composable
private fun MangaSortMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    mangaScreenModel: MangaDownloadQueueViewModel,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        NestedMenuItem(
            text = { Text(text = stringResource(MR.strings.action_order_by_upload_date)) },
            children = { closeMenu ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_newest)) },
                    onClick = {
                        mangaScreenModel.reorderComposeQueue(
                            {
                                it.chapter.let { c ->
                                    c.dateUploadOverride.takeIf { d -> d > 0 }
                                        ?: c.dateUpload
                                }
                            },
                            true,
                        )
                        closeMenu()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_oldest)) },
                    onClick = {
                        mangaScreenModel.reorderComposeQueue(
                            {
                                it.chapter.let { c ->
                                    c.dateUploadOverride.takeIf { d -> d > 0 }
                                        ?: c.dateUpload
                                }
                            },
                            false,
                        )
                        closeMenu()
                    },
                )
            },
        )
        NestedMenuItem(
            text = {
                Text(
                    text = stringResource(MR.strings.action_order_by_chapter_number),
                )
            },
            children = { closeMenu ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_asc)) },
                    onClick = {
                        mangaScreenModel.reorderComposeQueue(
                            { it.chapter.chapterNumber },
                            false,
                        )
                        closeMenu()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_desc)) },
                    onClick = {
                        mangaScreenModel.reorderComposeQueue(
                            { it.chapter.chapterNumber },
                            true,
                        )
                        closeMenu()
                    },
                )
            },
        )
    }
}
