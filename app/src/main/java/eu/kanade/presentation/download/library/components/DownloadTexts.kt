package eu.kanade.presentation.download.library.components

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun downloadSizeText(bytes: Long?): String =
    if (bytes != null) {
        Formatter.formatFileSize(LocalContext.current, bytes)
    } else {
        stringResource(TLMR.strings.downloads_size_unavailable)
    }

@Composable
internal fun downloadCountText(anime: Boolean, count: Int): String =
    pluralStringResource(
        if (anime) TLMR.plurals.downloads_episode_count else TLMR.plurals.downloads_chapter_count,
        count,
        count,
    )

@Composable
internal fun downloadTitleCountText(
    count: Int,
): String = pluralStringResource(TLMR.plurals.downloads_title_count, count, count)
