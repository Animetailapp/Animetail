package eu.kanade.presentation.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.animetail.desktop.i18n.DesktopStrings

/**
 * Desktop counterpart of Android `eu/kanade/presentation/home/MediaType.kt` for Home format classification.
 */
enum class HomeMediaKind(
    val color: Color,
    val icon: ImageVector,
) {
    ALL(Color(0xFF6366F1), Icons.Default.Apps),
    MOVIES(Color(0xFFEAB308), Icons.Default.Theaters),
    SERIES(Color(0xFFA855F7), Icons.Default.LiveTv),
    ANIME(Color(0xFFEF4444), Icons.Default.Movie),
    MANGA(Color(0xFFF97316), Icons.AutoMirrored.Filled.MenuBook),
    ;

    fun localizedLabel(strings: DesktopStrings): String = when (this) {
        ALL -> strings.getOrDefault("all", "All")
        MOVIES -> strings.getOrDefault("label_movies", "Movies")
        SERIES -> strings.getOrDefault("label_series", "Series")
        ANIME -> strings.getOrDefault("label_anime", "Anime")
        MANGA -> strings.getOrDefault("label_manga", "Manga")
    }
}
