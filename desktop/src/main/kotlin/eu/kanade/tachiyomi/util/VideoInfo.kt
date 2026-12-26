package eu.kanade.tachiyomi.util

sealed class VideoInfo

data class VideoUrl(val url: String) : VideoInfo()
