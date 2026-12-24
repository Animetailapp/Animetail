package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.network.HttpException

/**
 * Downloads [listing]. Stores delete the old apks when they publish new ones, so if its apk is gone the
 * list it came from is outdated and what [findReplacement] returns is downloaded instead.
 *
 * @return the listing that was downloaded.
 */
internal suspend fun <T : Any> downloadCurrentListing(
    listing: T,
    findReplacement: suspend (T) -> T?,
    download: suspend (T) -> Unit,
): T {
    try {
        download(listing)
        return listing
    } catch (e: HttpException) {
        if (e.code != HTTP_NOT_FOUND) throw e
        val replacement = findReplacement(listing) ?: throw e
        download(replacement)
        return replacement
    }
}

private const val HTTP_NOT_FOUND = 404
