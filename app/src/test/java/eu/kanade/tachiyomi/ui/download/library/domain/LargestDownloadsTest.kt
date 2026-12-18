package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LargestDownloadsTest {

    private fun title(id: Long, bytes: Long?) = DownloadedTitle(
        id = id,
        title = "Title $id",
        sourceId = 1L,
        sourceName = "Source",
        inLibrary = true,
        cover = Unit,
        count = 1,
        bytes = bytes,
    )

    @Test
    fun `lists every title of about a gigabyte or more, biggest first`() {
        val titles = listOf(
            title(1, 920_000_000),
            title(2, 3_000_000_000),
            title(3, 899_999_999),
            title(4, 1_500_000_000),
            title(5, 1_200_000_000),
        )

        assertEquals(listOf(2L, 4L, 5L, 1L), largestDownloads(titles).map { it.id })
    }

    @Test
    fun `falls back to the three biggest when none is that large`() {
        val titles = listOf(
            title(1, 100_000_000),
            title(2, 500_000_000),
            title(3, null),
            title(4, 300_000_000),
            title(5, 200_000_000),
        )

        assertEquals(listOf(2L, 4L, 5L), largestDownloads(titles).map { it.id })
    }
}
