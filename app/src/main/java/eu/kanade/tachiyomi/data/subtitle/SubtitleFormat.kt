package eu.kanade.tachiyomi.data.subtitle

/** The text subtitle formats that can be kept. */
enum class SubtitleFormat(val extensions: List<String>) {
    SRT(listOf("srt")),
    ASS(listOf("ass", "ssa")),
    VTT(listOf("vtt")),
    ;

    val extension get() = extensions.first()

    companion object {
        private val SRT_TIMES = Regex("""\d+:\d{2}:\d{2}[,.]\d{1,3}\s*-->""")

        /** The format of [text], from its content since file names can be wrong; null if it is none of them. */
        fun of(text: String): SubtitleFormat? = when {
            text.startsWith("WEBVTT") -> VTT
            text.contains("[Script Info]", ignoreCase = true) || text.contains("\n[Events]", ignoreCase = true) -> ASS
            SRT_TIMES.containsMatchIn(text) -> SRT
            else -> null
        }
    }
}
