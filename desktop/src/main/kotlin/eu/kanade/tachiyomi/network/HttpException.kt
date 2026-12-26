package eu.kanade.tachiyomi.network

class HttpException(val code: Int) : RuntimeException("HTTP error $code")
