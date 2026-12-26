package com.animetail.desktop.ui.screens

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


/**
 * Port of Android `SecretCategoryLock` (`SecretCategories.kt`):
 * - Shared lock state across Anime and Manga libraries.
 * - Unlocks on 5 rapid taps within 1500ms or via the overflow menu.
 * - Auto-locks when switching away to another top-level destination (`onHomeTabShown`).
 */
object SecretCategoryLock {
    private const val REQUIRED_TAPS = 5
    private const val TAP_WINDOW_MS = 1500L

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    @Volatile
    private var shownTabKey: String? = null

    private var tapCount = 0
    private var lastTapMs = 0L

    fun unlock() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
        tapCount = 0
    }

    fun onHomeTabShown(tabKey: String) {
        if (shownTabKey != null && tabKey != shownTabKey) {
            lock()
        }
        shownTabKey = tabKey
    }

    /** Registers a tap on the Library title; returns `true` on the 5th rapid tap. */
    fun registerTap(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (nowMs - lastTapMs > TAP_WINDOW_MS) {
            tapCount = 1
        } else {
            tapCount++
        }
        lastTapMs = nowMs
        if (tapCount >= REQUIRED_TAPS) {
            tapCount = 0
            return true
        }
        return false
    }

    fun isEntryLocked(entry: MediaEntry, secretCategoryIds: Set<Long>): Boolean {
        if (_unlocked.value || secretCategoryIds.isEmpty()) return false
        return entry.categoryIds.any { it in secretCategoryIds }
    }
}


data class EffectiveCategoryDisplay(
    val displayMode: LibraryDisplayMode,
    val sortMode: LibrarySortMode,
    val sortAsc: Boolean,
    val columns: Int,
    val hasOverride: Boolean = false,
)

fun resolveCategoryDisplay(
    settings: AppSettings,
    categoryId: Long?,
): EffectiveCategoryDisplay {
    val override = if (categoryId != null) settings.categorizedDisplaySettings[categoryId] else null
    return EffectiveCategoryDisplay(
        displayMode = override?.displayMode ?: settings.libraryDisplayMode,
        sortMode = override?.sortMode ?: settings.librarySortMode,
        sortAsc = override?.sortAsc ?: settings.librarySortAsc,
        columns = override?.columns ?: settings.libraryColumns,
        hasOverride = override != null,
    )
}


@Composable
fun LibraryScreen(appState: DesktopAppState, mediaType: MediaType = MediaType.ANIME) {
    eu.kanade.presentation.library.anime.LibraryScreen(appState, mediaType)
}
