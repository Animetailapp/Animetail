package eu.kanade.tachiyomi.animesource.model

interface HttpServer {
    val port: Int
    fun start()
    fun stop()
}
