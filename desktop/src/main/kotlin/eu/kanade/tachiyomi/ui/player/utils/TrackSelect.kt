package eu.kanade.tachiyomi.ui.player.utils

import java.util.Locale

/**
 * 1:1 desktop port of Android's `TrackSelect`.
 */
class TrackSelect {
    fun getPreferredTrackIndex(
        tracks: List<PlayerVideoTrack>,
        preferredLanguages: String = "",
        whitelistRaw: String = "",
        blacklistRaw: String = "",
        audioLanguages: List<String>? = null,
    ): PlayerVideoTrack? {
        val prefLangs = (audioLanguages ?: preferredLanguages.split(","))
            .map(String::trim)
            .filter(String::isNotEmpty)
        val whitelist = whitelistRaw.split(",").map(String::trim).filter(String::isNotEmpty)
        val blacklist = blacklistRaw.split(",").map(String::trim).filter(String::isNotEmpty)

        val locales = prefLangs.map(Locale::forLanguageTag).ifEmpty {
            listOf(Locale.getDefault())
        }
        val chosenLocale = locales.firstOrNull { locale ->
            tracks.any { t -> containsLang(t, locale) }
        } ?: return null

        val filtered = tracks
            .filterNot { track -> blacklist.any { track.name.contains(it, ignoreCase = true) } }
            .filter { track -> containsLang(track, chosenLocale) }

        return filtered.firstOrNull { track ->
            whitelist.any { track.name.contains(it, ignoreCase = true) }
        } ?: filtered.firstOrNull()
    }

    fun resolveOriginalLanguageFromCountry(countryCode: String?): String? =
        OriginalLanguageResolver.fromCountryOfOrigin(countryCode)

    fun selectForAudioTarget(
        tracks: List<PlayerVideoTrack>,
        target: AudioLanguageTarget,
        whitelistRaw: String = "",
        blacklistRaw: String = "",
    ): PlayerVideoTrack? = getPreferredTrackIndex(
        tracks = tracks,
        whitelistRaw = whitelistRaw,
        blacklistRaw = blacklistRaw,
        audioLanguages = target.languages,
    )

    private fun containsLang(track: PlayerVideoTrack, locale: Locale): Boolean {
        val localName = locale.getDisplayName(locale)
        val englishName = locale.getDisplayName(Locale.ENGLISH).substringBefore(" (")
        val language = LanguageTags.normalize(locale.language)
        return track.name.contains(localName, ignoreCase = true) ||
            track.name.contains(englishName, ignoreCase = true) ||
            (language != null && LanguageTags.normalize(track.language) == language)
    }
}
