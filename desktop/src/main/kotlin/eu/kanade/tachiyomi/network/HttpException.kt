package eu.kanade.tachiyomi.network

class HttpException(val code: Int) : RuntimeException("HTTP error $code")

interface ProgressListener {
    fun update(bytesRead: Long, contentLength: Long, done: Boolean)
}
