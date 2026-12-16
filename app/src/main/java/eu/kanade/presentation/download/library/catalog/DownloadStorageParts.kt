package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadStorageUsage
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun BannerValue(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = DownloadLibraryColors.storageMuted, style = MaterialTheme.typography.labelMedium)
        Text(value, color = color, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun StorageBar(usage: DownloadStorageUsage, accent: Color) {
    Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)) {
        val downloads = usage.downloads ?: 0L
        for ((bytes, color) in listOf(
            downloads to accent,
            usage.otherUsed to DownloadLibraryColors.storageNeutral,
            usage.free to DownloadLibraryColors.storageFree,
        )) {
            if (bytes > 0) Box(Modifier.weight(bytes.toFloat()).fillMaxHeight().background(color))
        }
    }
}

@Composable
internal fun storageCategoryLabel(anime: Boolean): String =
    stringResource(if (anime) TLMR.strings.downloads_storage_anime else TLMR.strings.downloads_storage_manga)
