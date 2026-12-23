package eu.kanade.tachiyomi.ui.player.cache

/** A single `Range: bytes=start-end` request; [end] is inclusive and null when open-ended. */
data class ByteRange(val start: Long, val end: Long?) {

    val header: String get() = "bytes=$start-${end ?: ""}"

    companion object {
        private val RANGE = Regex("""bytes=(\d+)-(\d*)""")
        private val CONTENT_RANGE_TOTAL = Regex("""bytes\s+\d+-\d+/(\d+)""")
        private val SUFFIX_RANGE = Regex("""bytes=-(\d+)""")

        /** Returns null for headers other than a single range with a start, e.g. suffix ranges. */
        fun parse(header: String): ByteRange? {
            val match = RANGE.matchEntire(header.trim()) ?: return null
            val start = match.groupValues[1].toLongOrNull() ?: return null
            val end = match.groupValues[2].takeIf { it.isNotEmpty() }?.toLongOrNull()
            if (end != null && end < start) return null
            return ByteRange(start, end)
        }

        /**
         * The bytes of a resource of [length] bytes that [header] asks for, suffix ranges included,
         * with the end clamped to the last byte. Null when the range can't be served, in which case
         * the whole resource should be sent.
         */
        fun resolve(header: String, length: Long): LongRange? {
            if (length <= 0) return null
            SUFFIX_RANGE.matchEntire(header.trim())?.let { match ->
                val count = match.groupValues[1].toLongOrNull()?.takeIf { it > 0 } ?: return null
                return maxOf(length - count, 0)..<length
            }
            val range = parse(header)?.takeIf { it.start < length } ?: return null
            return range.start..range.endFor(length)
        }

        /** Whether [header] starts after the last of [length] bytes, which is answered with a 416. */
        fun startsPastEnd(header: String, length: Long): Boolean {
            val start = parse(header)?.start ?: return false
            return length > 0 && start >= length
        }

        /** Total size from a `Content-Range: bytes 0-99/1000` header, null when it's unknown. */
        fun totalLength(contentRange: String?): Long? =
            contentRange?.let { CONTENT_RANGE_TOTAL.find(it) }?.groupValues?.get(1)?.toLongOrNull()
    }
}

/** Last byte to serve of a resource of [length] bytes. */
fun ByteRange?.endFor(length: Long): Long = minOf(this?.end ?: Long.MAX_VALUE, length - 1)
