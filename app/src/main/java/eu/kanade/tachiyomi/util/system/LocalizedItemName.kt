package eu.kanade.tachiyomi.util.system

import android.content.Context
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR

private val englishEpisodePrefix = Regex("""^\s*(?:episode|ep\.?)\s+(?=\d)""", RegexOption.IGNORE_CASE)
private val englishChapterPrefix = Regex("""^\s*(?:chapter|ch\.?)\s+(?=\d)""", RegexOption.IGNORE_CASE)

/**
 * Returns [name] with a leading English "Episode 7" or "Ch. 7" in the app's language.
 *
 * Many sources name every item that way whatever their language, so the downloads and external players would
 * show English next to the rest of the app. Any other name is returned unchanged.
 */
internal fun Context.localizedItemName(name: String, anime: Boolean): String {
    val prefix = if (anime) englishEpisodePrefix else englishChapterPrefix
    val match = prefix.find(name) ?: return name
    val format = if (anime) MR.strings.episode_format else MR.strings.chapter_format
    return stringResource(format, name.substring(match.range.last + 1))
}
