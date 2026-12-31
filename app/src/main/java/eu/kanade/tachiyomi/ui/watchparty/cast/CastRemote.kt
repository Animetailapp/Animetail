package eu.kanade.tachiyomi.ui.watchparty.cast

/** What a cast device plays, as it last told. */
internal data class CastedVideo(
    val episodeId: Long,
    val positionMillis: Long,
    val durationMillis: Long,
    val isPlaying: Boolean,
    val isLoading: Boolean,
    val speed: Float = 1f,
)

/** A connected cast device. Used from the main thread, as Google Cast asks for. */
internal interface CastRemote {
    val canChangeSpeed: Boolean

    /** Null while it doesn't play an episode of the library. */
    fun video(): CastedVideo?
    suspend fun setPlaying(isPlaying: Boolean)
    suspend fun seekTo(positionMillis: Long)

    /** Only for now: the speed the user chose for casting stays saved. */
    suspend fun setSpeed(speed: Float)
}
