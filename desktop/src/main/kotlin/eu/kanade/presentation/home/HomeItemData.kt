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

val COLOR_ALL = Color(0xFF6366F1)
val COLOR_MOVIES = Color(0xFFEAB308)
val COLOR_SERIES = Color(0xFFA855F7)
val COLOR_ANIME = Color(0xFFEF4444)
val COLOR_MANGA = Color(0xFFF97316)
val COLOR_GOLD = Color(0xFFFFC107)

enum class HomeFormatFilter(
    val color: Color,
    val icon: ImageVector,
) {
    ALL(COLOR_ALL, Icons.Default.Apps),
    MOVIES(COLOR_MOVIES, Icons.Default.Theaters),
    SERIES(COLOR_SERIES, Icons.Default.LiveTv),
    ANIME(COLOR_ANIME, Icons.Default.Movie),
    MANGA(COLOR_MANGA, Icons.AutoMirrored.Filled.MenuBook),
    ;

    fun localizedLabel(strings: DesktopStrings): String = when (this) {
        ALL -> strings.getOrDefault("all", "All")
        MOVIES -> strings.getOrDefault("label_movies", "Movies")
        SERIES -> strings.getOrDefault("label_series", "Series")
        ANIME -> strings.getOrDefault("label_anime", "Anime")
        MANGA -> strings.getOrDefault("label_manga", "Manga")
    }
}

data class HeroFeedItem(
    val key: String,
    val title: String,
    val format: HomeFormatFilter,
    val coverUrl: String?,
    val backdropUrl: String?,
    val description: String?,
    val genres: List<String>,
    val ratingText: String?,
    val mediaType: MediaType,
    val libraryEntry: MediaEntry? = null,
)

data class RecommendationCardItem(
    val key: String,
    val title: String,
    val coverUrl: String?,
    val mediaType: MediaType,
    val rating: Int? = null,
    val subtitle: String? = null,
    val badgeCount: Int = 0,
    val inLibrary: Boolean = false,
    val libraryEntry: MediaEntry? = null,
)

val MOVIE_KEYWORDS = setOf("movie", "movies", "película", "pelicula", "películas", "film", "cinema")
val SERIES_KEYWORDS = setOf("tv", "series", "serie", "drama", "show", "live action")

fun MediaEntry.matchesFormat(filter: HomeFormatFilter): Boolean = when (filter) {
    HomeFormatFilter.ALL -> true

    HomeFormatFilter.ANIME -> mediaType == MediaType.ANIME

    HomeFormatFilter.MANGA -> mediaType == MediaType.MANGA

    HomeFormatFilter.MOVIES -> mediaType == MediaType.ANIME && (
        fetchType.contains("movie", ignoreCase = true) ||
            effectiveGenres.any { g -> MOVIE_KEYWORDS.any { k -> g.contains(k, ignoreCase = true) } } ||
            effectiveTitle.contains("movie", ignoreCase = true)
        )

    HomeFormatFilter.SERIES -> mediaType == MediaType.ANIME && (
        fetchType.contains("series", ignoreCase = true) ||
            fetchType.contains("tv", ignoreCase = true) ||
            effectiveGenres.any { g -> SERIES_KEYWORDS.any { k -> g.contains(k, ignoreCase = true) } }
        )
}

fun HistoryItem.matchesFormat(filter: HomeFormatFilter, entry: MediaEntry?): Boolean {
    if (entry != null) return entry.matchesFormat(filter)
    return when (filter) {
        HomeFormatFilter.ALL -> true
        HomeFormatFilter.ANIME -> mediaType == MediaType.ANIME
        HomeFormatFilter.MANGA -> mediaType == MediaType.MANGA
        HomeFormatFilter.MOVIES, HomeFormatFilter.SERIES -> false
    }
}

fun MediaEntry.isCompleted(): Boolean =
    status == MediaStatus.COMPLETED || (totalCount > 0 && unreadOrUnseenCount == 0)

fun AniListMediaItem.toHeroItem(): HeroFeedItem = HeroFeedItem(
    key = "al_${mediaType}_$id",
    title = title,
    format = if (mediaType == MediaType.ANIME) HomeFormatFilter.ANIME else HomeFormatFilter.MANGA,
    coverUrl = coverUrl,
    backdropUrl = bannerUrl ?: coverUrl,
    description = description,
    genres = genres,
    ratingText = averageScore?.takeIf { it > 0 }?.let { "$it%" },
    mediaType = mediaType,
)

fun TmdbMediaItem.toHeroItem(strings: DesktopStrings): HeroFeedItem {
    val isMovie = mediaType == "movie"
    val score = voteAverage?.takeIf { it > 0.0 }?.let { "${String.format(Locale.US, "%.1f", it)}/10" }
    val year = releaseDate?.take(4)?.takeIf { it.length == 4 }
    val kindLabel = if (isMovie) {
        strings.getOrDefault("label_movies", "Movie")
    } else {
        strings.getOrDefault("label_series", "Series")
    }
    return HeroFeedItem(
        key = "tmdb_${mediaType}_$id",
        title = title,
        format = if (isMovie) HomeFormatFilter.MOVIES else HomeFormatFilter.SERIES,
        coverUrl = coverUrl,
        backdropUrl = backdropUrl ?: coverUrl,
        description = overview,
        genres = listOfNotNull(kindLabel, year),
        ratingText = score,
        mediaType = MediaType.ANIME,
    )
}

fun MediaEntry.toHeroItem(): HeroFeedItem = HeroFeedItem(
    key = "lib_${mediaType.name}_$id",
    title = effectiveTitle,
    format = if (mediaType == MediaType.ANIME) HomeFormatFilter.ANIME else HomeFormatFilter.MANGA,
    coverUrl = effectiveCoverUrl,
    backdropUrl = effectiveBackgroundUrl ?: effectiveCoverUrl,
    description = effectiveDescription,
    genres = effectiveGenres,
    ratingText = null,
    mediaType = mediaType,
    libraryEntry = this,
)

fun MediaEntry.toRecItem(strings: DesktopStrings): RecommendationCardItem = RecommendationCardItem(
    key = "lib_${mediaType.name}_$id",
    title = effectiveTitle,
    coverUrl = effectiveCoverUrl,
    mediaType = mediaType,
    badgeCount = unreadOrUnseenCount,
    subtitle = effectiveGenres.take(2).joinToString(" · ").ifBlank {
        MediaStatus.label(status).ifBlank { strings.getOrDefault("unknown", "Unknown") }
    },
    inLibrary = true,
    libraryEntry = this,
)

fun AniListMediaItem.toRecItem(): RecommendationCardItem = RecommendationCardItem(
    key = "al_${mediaType}_$id",
    title = title,
    coverUrl = coverUrl,
    mediaType = mediaType,
    rating = averageScore,
    subtitle = genres.take(2).joinToString(" · "),
)

fun TmdbMediaItem.toRecItem(strings: DesktopStrings): RecommendationCardItem = RecommendationCardItem(
    key = "tmdb_${mediaType}_$id",
    title = title,
    coverUrl = coverUrl,
    mediaType = MediaType.ANIME,
    rating = voteAverage?.takeIf { it > 0.0 }?.let { (it * 10).toInt().coerceIn(0, 100) },
    subtitle = listOfNotNull(
        if (mediaType == "movie") {
            strings.getOrDefault("label_movies", "Movie")
        } else {
            strings.getOrDefault("label_series", "Series")
        },
        releaseDate?.take(4)?.takeIf { it.length == 4 },
    ).joinToString(" · "),
)
