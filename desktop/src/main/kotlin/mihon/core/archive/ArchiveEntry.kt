package mihon.core.archive

/**
 * Pure-JVM port of Android's `mihon.core.archive.ArchiveEntry`.
 */
data class ArchiveEntry(
    val name: String,
    val isFile: Boolean,
    val size: Long = -1L,
)
