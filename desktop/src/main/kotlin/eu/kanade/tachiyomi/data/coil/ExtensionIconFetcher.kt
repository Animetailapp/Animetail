package eu.kanade.tachiyomi.data.coil

import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.io.File

data class ExtensionIconRef(val pkgName: String, val iconFile: File?)

class ExtensionIconFetcher(
    private val ref: ExtensionIconRef,
    private val options: Options,
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val file = ref.iconFile?.takeIf { it.exists() && it.isFile } ?: return null
        return SourceFetchResult(
            source = ImageSource(file.toOkioPath(), FileSystem.SYSTEM),
            mimeType = "image/png",
            dataSource = DataSource.DISK,
        )
    }

    class Factory : Fetcher.Factory<ExtensionIconRef> {
        override fun create(data: ExtensionIconRef, options: Options, imageLoader: ImageLoader): Fetcher =
            ExtensionIconFetcher(data, options)
    }
}
