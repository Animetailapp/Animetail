package eu.kanade.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.HeroSource
import com.animetail.desktop.core.HomeMediaFilter
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.UpdateEntryItem
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.track.AniListMediaItem
import com.animetail.desktop.track.TmdbMediaItem
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.LoadingState
import com.animetail.desktop.ui.components.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

@Composable
fun HomeFeedSettingsDialog(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringRes("content_filter_title", "Content Filter"),
        stringRes("show_featured", "Featured"),
        stringRes("visible_sections_title", "Visible Sections"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "${stringRes("label_home", "Home")} · ${stringRes("action_settings", "Settings")}",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(modifier = Modifier.width(460.dp)) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier.height(320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
                            Text(
                                text = stringRes("content_filter_title", "Content Filter"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    HomeMediaFilter.ALL to stringRes("home_media_filter_all", "All"),
                                    HomeMediaFilter.VIDEO_ONLY to stringRes("home_media_filter_video", "Video Only"),
                                    HomeMediaFilter.MANGA_ONLY to stringRes("home_media_filter_manga", "Manga Only"),
                                ).forEach { (filter, label) ->
                                    FilterChip(
                                        selected = settings.homeMediaFilter == filter,
                                        onClick = {
                                            onUpdate { s ->
                                                s.copy(libraryExtra = s.libraryExtra.copy(homeMediaFilter = filter))
                                            }
                                        },
                                        label = { Text(label) },
                                    )
                                }
                            }
                            Text(
                                text = stringRes("items_per_section", "Items per section"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(6, 12, 24).forEach { count ->
                                    FilterChip(
                                        selected = settings.itemsPerSection == count,
                                        onClick = { onUpdate { it.copy(itemsPerSection = count) } },
                                        label = { Text(stringRes("items_count_format", "%d items", count)) },
                                    )
                                }
                            }
                            SettingsToggleRow(
                                label = stringRes(
                                    "hide_completed_recommended",
                                    "Hide completed items in recommendations",
                                ),
                                checked = settings.hideCompletedInRecommended,
                                onCheckedChange = { v -> onUpdate { it.copy(hideCompletedInRecommended = v) } },
                            )
                            SettingsToggleRow(
                                label = stringRes("home_enable_tmdb", "Enable TMDB (Movies & Series)"),
                                checked = settings.enableTmdb,
                                onCheckedChange = { v -> onUpdate { it.copy(enableTmdb = v) } },
                            )
                            if (settings.enableTmdb && settings.tmdbApiKey.isBlank()) {
                                Text(
                                    text = "${stringRes("pref_category_tracking", "Tracking")} · TMDB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            SettingsToggleRow(
                                label = stringRes("home_enable_anilist", "Enable AniList (Anime & Manga)"),
                                checked = settings.enableAnilist,
                                onCheckedChange = { v -> onUpdate { it.copy(enableAnilist = v) } },
                            )
                        }

                        1 -> {
                            SettingsToggleRow(
                                label = stringRes("show_featured", "Auto-scroll Featured Carousel"),
                                checked = settings.autoScrollHero,
                                onCheckedChange = { v -> onUpdate { it.copy(autoScrollHero = v) } },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringRes("show_featured", "Featured Carousel"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            HeroSource.entries.forEach { src ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onUpdate { it.copy(heroSource = src) } }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = settings.heroSource == src,
                                        onClick = { onUpdate { it.copy(heroSource = src) } },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(src.localizedLabel(), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        2 -> {
                            SectionCheckboxRow(
                                stringRes("show_featured", "Featured Carousel"),
                                settings.showFeatured,
                            ) { v ->
                                onUpdate { it.copy(showFeatured = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("label_continue_watching_reading", "Continue watching & reading"),
                                settings.showContinue,
                            ) { v ->
                                onUpdate { it.copy(showContinue = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("label_recent_updates", "Updates"),
                                settings.showHomeRecentUpdates,
                            ) { v ->
                                onUpdate { s ->
                                    s.copy(libraryExtra = s.libraryExtra.copy(showHomeRecentUpdates = v))
                                }
                            }
                            SectionCheckboxRow(
                                stringRes("label_upcoming", "Upcoming"),
                                settings.showHomeUpcoming,
                            ) { v ->
                                onUpdate { s ->
                                    s.copy(libraryExtra = s.libraryExtra.copy(showHomeUpcoming = v))
                                }
                            }
                            SectionCheckboxRow(
                                stringRes("because_you_watched", "Because you watched %s", "…"),
                                settings.showBecauseYouWatched,
                            ) { v ->
                                onUpdate { it.copy(showBecauseYouWatched = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("show_recommended", "Recommended for You"),
                                settings.showRecommended,
                            ) { v ->
                                onUpdate { it.copy(showRecommended = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("label_popular_movies", "Popular movies"),
                                settings.showPopularMovies,
                            ) { v ->
                                onUpdate { it.copy(showPopularMovies = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("label_popular_series", "Popular series"),
                                settings.showPopularSeries,
                            ) { v ->
                                onUpdate { it.copy(showPopularSeries = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("show_popular_anime", "Popular Anime"),
                                settings.showPopularAnime,
                            ) { v ->
                                onUpdate { it.copy(showPopularAnime = v) }
                            }
                            SectionCheckboxRow(
                                stringRes("show_popular_manga", "Popular Manga"),
                                settings.showPopularManga,
                            ) { v ->
                                onUpdate { it.copy(showPopularManga = v) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringRes("action_ok", "OK")) }
        },
    )
}

@Composable
fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SectionCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

