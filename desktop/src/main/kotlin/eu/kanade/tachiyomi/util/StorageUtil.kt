package eu.kanade.tachiyomi.util

import com.hippo.unifile.UniFile

/**
 * Converts a byte count to a readable file size string.
 */
fun Long.toSize(): String {
    val kb = 1000L
    val mb = kb * kb
    val gb = mb * kb
    return when {
        this >= gb -> "%.2f GB".format(this.toDouble() / gb)
        this >= mb -> "%.2f MB".format(this.toDouble() / mb)
        this >= kb -> "%.2f KB".format(this.toDouble() / kb)
        else -> "$this B"
    }
}

/**
 * Returns the recursive size of a file or directory.
 */
fun UniFile.size(): Long {
    var totalSize = 0L
    if (isDirectory()) {
        listFiles()?.forEach { file ->
            totalSize += if (file.isDirectory()) {
                file.size()
            } else {
                val len = file.length()
                if (len > 0L) len else 0L
            }
        }
    } else {
        totalSize = length().coerceAtLeast(0L)
    }
    return totalSize
}
