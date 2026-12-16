package eu.kanade.tachiyomi.ui.download

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadVisibilityTest {
    @Test
    fun `downloads hide secret entries and their seasons`() {
        val secretIds = setOf(1L)

        assertFalse(isDownloadVisible(1L, secretIds))
        assertFalse(isDownloadVisible(2L, secretIds, parentId = 1L))
        assertTrue(isDownloadVisible(3L, secretIds))
        assertTrue(isDownloadVisible(4L, secretIds, parentId = 3L))
    }
}
