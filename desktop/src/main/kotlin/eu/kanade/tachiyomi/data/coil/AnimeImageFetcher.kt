package eu.kanade.tachiyomi.data.coil

import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.io.File

class AnimeImageFetcher(
    private val entry: MediaEntry,
    private val options: Options,
    private val coverCache: AnimeCoverCache,
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        if (entry.mediaType != MediaType.ANIME) return null
        val custom = coverCache.getCustomCoverFile(entry.id)
        if (custom.exists() && custom.isFile) {
            return SourceFetchResult(
                source = ImageSource(custom.toOkioPath(), FileSystem.SYSTEM),
                mimeType = null,
                dataSource = DataSource.DISK,
            )
        }
        val url = entry.effectiveCoverUrl?.takeIf { it.isNotBlank() } ?: return null
        val localFile = File(url)
        if (localFile.exists() && localFile.isFile) {
            return SourceFetchResult(
                source = ImageSource(localFile.toOkioPath(), FileSystem.SYSTEM),
                mimeType = null,
                dataSource = DataSource.DISK,
            )
        }
        val cached = coverCache.getCoverFile(url)
        if (cached.exists() && cached.isFile) {
            return SourceFetchResult(
                source = ImageSource(cached.toOkioPath(), FileSystem.SYSTEM),
                mimeType = null,
                dataSource = DataSource.DISK,
            )
        }
        return null
    }

    class Factory(
        private val coverCache: AnimeCoverCache,
    ) : Fetcher.Factory<MediaEntry> {
        override fun create(data: MediaEntry, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (data.mediaType != MediaType.ANIME) return null
            return AnimeImageFetcher(data, options, coverCache)
        }
    }
}
