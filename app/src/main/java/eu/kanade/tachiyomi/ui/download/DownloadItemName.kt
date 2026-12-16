package eu.kanade.tachiyomi.ui.download

import android.content.Context
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR

private val englishEpisodePrefix = Regex("""^\s*(?:episode|ep\.?)\s+(?=\d)""", RegexOption.IGNORE_CASE)
private val englishChapterPrefix = Regex("""^\s*(?:chapter|ch\.?)\s+(?=\d)""", RegexOption.IGNORE_CASE)

internal fun Context.localizedDownloadItemName(name: String, anime: Boolean): String {
    val prefix = if (anime) englishEpisodePrefix else englishChapterPrefix
    val match = prefix.find(name) ?: return name
    val format = if (anime) MR.strings.episode_format else MR.strings.chapter_format
    return stringResource(format, name.substring(match.range.last + 1))
}
