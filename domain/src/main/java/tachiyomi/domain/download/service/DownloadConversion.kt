package tachiyomi.domain.download.service

/** A ready-made set of conversion settings; [CUSTOM] uses the ones the user picked. */
enum class DownloadConversionPreset {
    /** Only converts what this device can't play, keeping everything else as it is. */
    AUTOMATIC,
    BALANCED,
    COMPATIBLE,
    SPACE_SAVER,
    CUSTOM,
}

/** The container a finished episode download is saved in when conversion is on. */
enum class DownloadContainer(val extension: String) {
    MKV("mkv"),
    MP4("mp4"),
}

/** The video codec a finished episode download is converted to when conversion is on. */
enum class DownloadVideoCodec {
    ORIGINAL,
    H264,
    H265,
}

/** How much bitrate a re-encoded video gets, relative to one about as good as the source. */
enum class DownloadConversionQuality(val bitRateFactor: Double) {
    HIGH(1.4),
    BALANCED(1.0),
    SMALL(0.6),
}

/** The audio of a converted download. */
enum class DownloadAudioFormat {
    ORIGINAL,
    AAC,
}
