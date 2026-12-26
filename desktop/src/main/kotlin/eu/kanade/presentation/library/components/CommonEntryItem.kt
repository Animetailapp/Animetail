package eu.kanade.presentation.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CategoryDisplayOverride
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.LibraryGroupMode
import com.animetail.desktop.core.LibrarySortMode
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.LibrarySearchEngine
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.BadgeBox
import com.animetail.desktop.ui.components.BadgeGroup
import com.animetail.desktop.ui.components.BadgeIconBox
import com.animetail.desktop.ui.components.CountPill
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.SearchTopAppBar
import com.animetail.desktop.ui.theme.active
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LibraryGridCard(
    entry: MediaEntry,
    sourceName: String,
    sourceLang: String,
    downloadedCount: Int,
    nextAiringMillis: Long,
    displayMode: LibraryDisplayMode,
    settings: AppSettings,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onContinue: () -> Unit,
    onOpenCategories: () -> Unit,
    onMarkAllSeen: () -> Unit,
    onMarkAllUnseen: () -> Unit,
    onDownloadNext5: () -> Unit,
    onMigrate: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
) {
    val strings = LocalStrings.current
    val showContinue = settings.showContinueButton && !selectionMode && entry.unreadOrUnseenCount > 0
    val airingCountdown = remember(nextAiringMillis, strings, settings.dateFormat, settings.showNextEpisodeAiringTime) {
        if (
            settings.showNextEpisodeAiringTime &&
            entry.mediaType == MediaType.ANIME &&
            nextAiringMillis > System.currentTimeMillis()
        ) {
            strings.formatRelativeDateTime(nextAiringMillis, settings.dateFormat, true)
        } else {
            null
        }
    }
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val wrapperColor = when {
        isSelected -> MaterialTheme.colorScheme.secondary
        isHovered -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(wrapperColor)
            .then(
                if (isHovered && !isSelected) {
                    Modifier.border(
                        1.5.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        RoundedCornerShape(8.dp),
                    )
                } else {
                    Modifier
                },
            )
            .hoverable(interaction)
            .pointerInput(entry.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            menuExpanded = true
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x1F888888)),
            ) {
                val cover = entry.effectiveCoverUrl
                if (!cover.isNullOrBlank()) {
                    AsyncImage(
                        model = cover,
                        contentDescription = entry.effectiveTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (isSelected) 0.76f else 1f),
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (entry.mediaType == MediaType.ANIME) {
                                Icons.Default.Movie
                            } else {
                                Icons.AutoMirrored.Filled.MenuBook
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                // Top-left BadgeGroup: Downloads (tertiary) then Unread/Unseen (secondary)
                val showDownloads = settings.showDownloadedBadge && downloadedCount > 0
                val showUnread = settings.showUnreadBadge && entry.unreadOrUnseenCount > 0
                if (showDownloads || showUnread) {
                    BadgeGroup(
                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    ) {
                        if (showDownloads) {
                            BadgeBox(
                                text = downloadedCount.toString(),
                                color = MaterialTheme.colorScheme.tertiary,
                                textColor = MaterialTheme.colorScheme.onTertiary,
                            )
                        }
                        if (showUnread) {
                            BadgeBox(
                                text = entry.unreadOrUnseenCount.toString(),
                                color = MaterialTheme.colorScheme.secondary,
                                textColor = MaterialTheme.colorScheme.onSecondary,
                            )
                        }
                    }
                }

                // Top-right LanguageBadge or hover overflow trigger
                val isLocal = settings.showLocalBadge && entry.sourceId == 0L
                val showLang = settings.showLangBadge && sourceLang.isNotBlank() && sourceLang != "local"
                if (isHovered && !selectionMode) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                    ) {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringRes("action_menu", "Menu"),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else if (isLocal || showLang) {
                    BadgeGroup(
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                    ) {
                        if (isLocal) {
                            BadgeIconBox(
                                icon = Icons.Default.Folder,
                                color = MaterialTheme.colorScheme.tertiary,
                                iconColor = MaterialTheme.colorScheme.onTertiary,
                            )
                        } else {
                            BadgeBox(
                                text = sourceLang.uppercase(Locale.ROOT),
                                color = MaterialTheme.colorScheme.tertiary,
                                textColor = MaterialTheme.colorScheme.onTertiary,
                            )
                        }
                    }
                }

                if (displayMode == LibraryDisplayMode.COMPACT_GRID) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xAA000000)),
                                ),
                            ),
                    )
                    if (!airingCountdown.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 38.dp),
                        ) {
                            Text(
                                text = airingCountdown,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = entry.effectiveTitle,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                shadow = Shadow(
                                    color = Color.Black,
                                    offset = Offset.Zero,
                                    blurRadius = 4f,
                                ),
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (showContinue) {
                            FilledIconButton(
                                onClick = onContinue,
                                shape = RoundedCornerShape(8.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = tr("desktop_resume"),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                } else if (showContinue) {
                    FilledIconButton(
                        onClick = onContinue,
                        shape = RoundedCornerShape(8.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = tr("desktop_resume"),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (displayMode == LibraryDisplayMode.COMFORTABLE_GRID) {
                Text(
                    text = entry.effectiveTitle,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    ),
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(4.dp),
                )
            }
        }

        LibraryEntryContextMenu(
            expanded = menuExpanded,
            entry = entry,
            onDismiss = { menuExpanded = false },
            onContinue = onContinue,
            onOpenDetail = onClick,
            onSelect = onLongClick,
            onOpenCategories = onOpenCategories,
            onMarkAllSeen = onMarkAllSeen,
            onMarkAllUnseen = onMarkAllUnseen,
            onDownloadNext5 = onDownloadNext5,
            onMigrate = onMigrate,
            onRemoveFromLibrary = onRemoveFromLibrary,
        )
    }
}

@Composable
fun LibraryListRow(
    entry: MediaEntry,
    sourceName: String,
    sourceLang: String,
    downloadedCount: Int,
    nextAiringMillis: Long,
    settings: AppSettings,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onContinue: () -> Unit,
    onOpenCategories: () -> Unit,
    onMarkAllSeen: () -> Unit,
    onMarkAllUnseen: () -> Unit,
    onDownloadNext5: () -> Unit,
    onMigrate: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
) {
    val strings = LocalStrings.current
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    val airingCountdown = remember(nextAiringMillis, strings, settings.dateFormat, settings.showNextEpisodeAiringTime) {
        if (
            settings.showNextEpisodeAiringTime &&
            entry.mediaType == MediaType.ANIME &&
            nextAiringMillis > System.currentTimeMillis()
        ) {
            strings.formatRelativeDateTime(nextAiringMillis, settings.dateFormat, true)
        } else {
            null
        }
    }

    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
        isHovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
        else -> Color.Transparent
    }
    val showDownloads = settings.showDownloadedBadge && downloadedCount > 0
    val showUnread = settings.showUnreadBadge && entry.unreadOrUnseenCount > 0
    val showContinue = settings.showContinueButton && !selectionMode && entry.unreadOrUnseenCount > 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .background(bgColor)
            .hoverable(interaction)
            .pointerInput(entry.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            menuExpanded = true
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(start = 16.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCoverBook(
            url = entry.effectiveCoverUrl,
            contentDescription = entry.effectiveTitle,
            modifier = Modifier
                .size(width = 40.dp, height = 60.dp)
                .alpha(if (isSelected) 0.76f else 1f),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = entry.effectiveTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!airingCountdown.isNullOrBlank()) {
                Text(
                    text = airingCountdown,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
        if (showDownloads || showUnread) {
            Spacer(Modifier.width(8.dp))
            BadgeGroup {
                if (showDownloads) {
                    BadgeBox(
                        text = downloadedCount.toString(),
                        color = MaterialTheme.colorScheme.tertiary,
                        textColor = MaterialTheme.colorScheme.onTertiary,
                    )
                }
                if (showUnread) {
                    BadgeBox(
                        text = entry.unreadOrUnseenCount.toString(),
                        color = MaterialTheme.colorScheme.secondary,
                        textColor = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
        }
        if (showContinue) {
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = onContinue,
                shape = RoundedCornerShape(8.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = tr("desktop_resume"),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(34.dp).alpha(if (isHovered || menuExpanded) 1f else 0.5f),
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringRes("action_menu", "Menu"),
                    modifier = Modifier.size(18.dp),
                )
            }
            LibraryEntryContextMenu(
                expanded = menuExpanded,
                entry = entry,
                onDismiss = { menuExpanded = false },
                onContinue = onContinue,
                onOpenDetail = onClick,
                onSelect = onLongClick,
                onOpenCategories = onOpenCategories,
                onMarkAllSeen = onMarkAllSeen,
                onMarkAllUnseen = onMarkAllUnseen,
                onDownloadNext5 = onDownloadNext5,
                onMigrate = onMigrate,
                onRemoveFromLibrary = onRemoveFromLibrary,
            )
        }
    }
}

@Composable
fun LibraryEntryContextMenu(
    expanded: Boolean,
    entry: MediaEntry,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
    onOpenDetail: () -> Unit,
    onSelect: () -> Unit,
    onOpenCategories: () -> Unit,
    onMarkAllSeen: () -> Unit,
    onMarkAllUnseen: () -> Unit,
    onDownloadNext5: () -> Unit,
    onMigrate: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
) {
    val dlAmountKey = if (entry.mediaType == MediaType.ANIME) "download_amount_anime" else "download_amount"
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (entry.unreadOrUnseenCount > 0) {
            DropdownMenuItem(
                text = { Text(tr("desktop_resume")) },
                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onContinue()
                },
            )
        }
        DropdownMenuItem(
            text = { Text(stringRes("action_open_in_browser", "Open")) },
            leadingIcon = { Icon(Icons.Default.CollectionsBookmark, contentDescription = null) },
            onClick = {
                onDismiss()
                onOpenDetail()
            },
        )
        DropdownMenuItem(
            text = { Text(stringRes("action_select_all", "Select")) },
            leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null) },
            onClick = {
                onDismiss()
                onSelect()
            },
        )
        DropdownMenuItem(
            text = { Text(stringRes("categories", "Categories")) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null) },
            onClick = {
                onDismiss()
                onOpenCategories()
            },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = {
                Text(
                    if (entry.mediaType == MediaType.ANIME) {
                        stringRes("action_mark_as_seen", "Mark as watched")
                    } else {
                        stringRes("action_mark_as_read", "Mark as read")
                    },
                )
            },
            leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null) },
            onClick = {
                onDismiss()
                onMarkAllSeen()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    if (entry.mediaType == MediaType.ANIME) {
                        stringRes("action_mark_as_unseen", "Mark as unwatched")
                    } else {
                        stringRes("action_mark_as_unread", "Mark as unread")
                    },
                )
            },
            leadingIcon = { Icon(Icons.Default.RemoveDone, contentDescription = null) },
            onClick = {
                onDismiss()
                onMarkAllUnseen()
            },
        )
        DropdownMenuItem(
            text = { Text(pluralRes(dlAmountKey, 5, 5)) },
            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
            onClick = {
                onDismiss()
                onDownloadNext5()
            },
        )
        DropdownMenuItem(
            text = { Text(stringRes("action_migrate", "Migrate")) },
            leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
            onClick = {
                onDismiss()
                onMigrate()
            },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = {
                Text(
                    stringRes("action_remove", "Remove"),
                    color = MaterialTheme.colorScheme.error,
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            onClick = {
                onDismiss()
                onRemoveFromLibrary()
            },
        )
    }
}
