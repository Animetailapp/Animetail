package mihon.core.archive

import com.hippo.unifile.UniFile

/**
 * Pure-JVM port of Android's `mihon.core.archive.UniFileExtensions`.
 */
fun UniFile.archiveReader(@Suppress("UNUSED_PARAMETER") context: Any? = null): ArchiveReader =
    ArchiveReader(backingFile)

fun UniFile.epubReader(@Suppress("UNUSED_PARAMETER") context: Any? = null): EpubReader =
    EpubReader(archiveReader(context))
