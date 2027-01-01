package eu.kanade.presentation.track.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.TrackerIds
import eu.kanade.tachiyomi.data.track.Tracker
import tachiyomi.presentation.core.util.clickableNoIndication
import java.util.concurrent.ConcurrentHashMap
import org.jetbrains.skia.Image as SkiaImage

private val trackerLogoCache = ConcurrentHashMap<String, ImageBitmap?>()

private fun trackerLogoResource(nameOrId: Long?): String? = when (nameOrId) {
    TrackerIds.MY_ANIME_LIST -> "/trackers/mal.webp"
    TrackerIds.ANILIST -> "/trackers/anilist.webp"
    TrackerIds.KITSU -> "/trackers/kitsu.webp"
    TrackerIds.SHIKIMORI -> "/trackers/shikimori.webp"
    TrackerIds.BANGUMI -> "/trackers/bangumi.webp"
    TrackerIds.KOMGA -> "/trackers/komga.webp"
    TrackerIds.MANGA_UPDATES -> "/trackers/mangaupdates.webp"
    TrackerIds.KAVITA -> "/trackers/kavita.webp"
    TrackerIds.SUWAYOMI -> "/trackers/suwayomi.webp"
    TrackerIds.COMICK -> "/trackers/comick.webp"
    TrackerIds.MANGA_BAKA -> "/trackers/mangabaka.webp"
    TrackerIds.SIMKL -> "/trackers/simkl.webp"
    TrackerIds.JELLYFIN -> "/trackers/jellyfin.webp"
    TrackerIds.TMDB -> "/trackers/tmdb.webp"
    TrackerIds.TRAKT -> "/trackers/trakt.webp"
    else -> null
}

private fun trackerIdFromName(name: String): Long? = when (name.trim().lowercase()) {
    "myanimelist", "mal" -> TrackerIds.MY_ANIME_LIST
    "anilist" -> TrackerIds.ANILIST
    "kitsu" -> TrackerIds.KITSU
    "shikimori" -> TrackerIds.SHIKIMORI
    "bangumi" -> TrackerIds.BANGUMI
    "komga" -> TrackerIds.KOMGA
    "mangaupdates", "mu" -> TrackerIds.MANGA_UPDATES
    "kavita" -> TrackerIds.KAVITA
    "suwayomi" -> TrackerIds.SUWAYOMI
    "hikka" -> TrackerIds.HIKKA
    "comick" -> TrackerIds.COMICK
    "mangabaka" -> TrackerIds.MANGA_BAKA
    "simkl" -> TrackerIds.SIMKL
    "jellyfin" -> TrackerIds.JELLYFIN
    "tmdb" -> TrackerIds.TMDB
    "trakt" -> TrackerIds.TRAKT
    else -> null
}

private fun loadTrackerLogo(resourcePath: String): ImageBitmap? =
    trackerLogoCache.computeIfAbsent(resourcePath) { path ->
        runCatching {
            val stream = object {}.javaClass.getResourceAsStream(path) ?: return@runCatching null
            val bytes = stream.use { it.readBytes() }
            SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
        }.getOrNull()
    }

private const val HIKKA_PATH_DATA =
    "m53.06,32.02 l-21.8,21.77a8.59,8.59 0,0 0,0.03 12.19l24.2,23.94a8.59,8.59 0,0 1,0.12 12.1l-24.46,25.13a8.59,8.59 0,0 0,0.18 12.17l22.08,21.38a8.59,8.59 0,0 0,12.02 -0.06l24.36,-24.09a8.6,8.6 0,0 1,12.12 0.03l23.98,23.94a8.59,8.59 0,0 0,12.11 0.03l22.03,-21.77c3.41,-3.38 3.4,-8.89 -0.03,-12.25l-24.26,-23.76c-3.44,-3.37 -3.44,-8.91 -0,-12.28l24.96,-24.47a8.59,8.59 0,0 0,0.03 -12.25l-22.64,-22.39a8.59,8.59 0,0 0,-12.2 0.12l-23.98,24.64a8.59,8.59 0,0 1,-12.2 0.12L65.18,31.99a8.6,8.6 0,0 0,-12.12 0.03"

@Composable
private fun HikkaVectorLogo(modifier: Modifier = Modifier) {
    val path: Path = remember {
        PathParser().parsePathString(HIKKA_PATH_DATA).toPath()
    }
    Canvas(modifier = modifier.fillMaxSize().background(Color.Black)) {
        val sx = size.width / 192f
        val sy = size.height / 192f
        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to Color(0xFFD691F7),
                        0.29f to Color(0xFFD691F7),
                        1f to Color(0xFF226CBB),
                    ),
                    start = Offset(37.31f, 40.85f),
                    end = Offset(166.82f, 133.86f),
                ),
            )
        }
    }
}

@Composable
fun TrackLogoIcon(
    tracker: Tracker,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    size: Dp = 48.dp,
) {
    TrackLogoIcon(
        name = tracker.name,
        logoColor = Color(tracker.getLogoColor()),
        trackerId = tracker.id,
        onClick = onClick,
        onLongClick = onLongClick,
        size = size,
    )
}

@Composable
fun TrackLogoIcon(
    name: String,
    logoColor: Color,
    trackerId: Long? = trackerIdFromName(name),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    size: Dp = 48.dp,
    logoContent: (@Composable () -> Unit)? = null,
) {
    val resolvedId = trackerId ?: trackerIdFromName(name)
    val bitmap = remember(resolvedId) {
        trackerLogoResource(resolvedId)?.let(::loadTrackerLogo)
    }
    val modifier = if (onClick != null) {
        Modifier.clickableNoIndication(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(color = logoColor, shape = MaterialTheme.shapes.medium)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        when {
            logoContent != null -> Box(Modifier.padding(4.dp)) { logoContent() }

            resolvedId == TrackerIds.HIKKA -> HikkaVectorLogo()

            bitmap != null -> Image(
                bitmap = bitmap,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(4.dp),
            )

            else -> {
                val monogram = name.trim().take(2).uppercase()
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}
