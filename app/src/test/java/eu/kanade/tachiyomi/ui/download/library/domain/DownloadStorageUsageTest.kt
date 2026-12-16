package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadVolume
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DownloadStorageUsageTest {
    @Test
    fun `splits the volume into selected downloads other usage and free space`() {
        val usage = storageUsage(DownloadVolume("/downloads", availableBytes = 30L, totalBytes = 100L), occupied = 22L)

        assertEquals(DownloadStorageUsage(downloads = 22L, otherUsed = 48L, free = 30L), usage)
        assertEquals(70L, usage?.used)
    }

    @Test
    fun `keeps the volume totals when the download size is missing or exceeds reported usage`() {
        val volume = DownloadVolume("/downloads", availableBytes = 80L, totalBytes = 100L)
        val usage = DownloadStorageUsage(downloads = null, otherUsed = 20L, free = 80L)

        assertEquals(usage, storageUsage(volume, occupied = null))
        assertEquals(usage, storageUsage(volume, occupied = 22L))
    }

    @Test
    fun `leaves the breakdown unavailable for invalid or missing volume capacity`() {
        assertNull(storageUsage(DownloadVolume("/downloads", availableBytes = 120L, totalBytes = 100L), occupied = 22L))
        assertNull(storageUsage(DownloadVolume("/downloads", availableBytes = 30L, totalBytes = null), occupied = 22L))
    }
}
