package eu.kanade.tachiyomi.source.model

import android.net.Uri
import eu.kanade.tachiyomi.network.ProgressListener

open class Page(
    val index: Int,
    var url: String = "",
    var imageUrl: String? = null,
    var uri: Uri? = null,
) : ProgressListener {
    val number: Int get() = index + 1

    @Volatile
    var status: State = State.QUEUE

    @Volatile
    var progress: Int = 0

    override fun update(bytesRead: Long, contentLength: Long, done: Boolean) {
        progress = if (contentLength > 0) (100 * bytesRead / contentLength).toInt() else -1
    }

    enum class State {
        QUEUE,
        LOAD_PAGE,
        DOWNLOAD_IMAGE,
        READY,
        ERROR,
    }
}
