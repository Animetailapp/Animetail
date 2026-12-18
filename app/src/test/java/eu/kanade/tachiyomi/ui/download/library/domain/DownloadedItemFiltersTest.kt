package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFile
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DownloadedItemFiltersTest {

    private val unseen = item(1, number = 3.0, sourceOrder = 1)
    private val started = item(2, number = 1.0, sourceOrder = 3, position = 5_000, bytes = 900, modifiedAt = 30)
    private val finished = item(3, number = 2.0, sourceOrder = 2, finished = true, bytes = 100, modifiedAt = 10)
    private val bookmarked = item(4, number = null, sourceOrder = 0, bookmarked = true, bytes = 500, modifiedAt = 20)
    private val items = listOf(unseen, started, finished, bookmarked)

    @Test
    fun `each filter keeps only the matching items`() {
        assertEquals(items, filterAndSort(items, DownloadedItemFilter.All, DownloadedItemOrder.Source))
        assertEquals(
            listOf(unseen, started, bookmarked),
            filterAndSort(items, DownloadedItemFilter.Unfinished, DownloadedItemOrder.Source),
        )
        assertEquals(listOf(started), filterAndSort(items, DownloadedItemFilter.Started, DownloadedItemOrder.Source))
        assertEquals(listOf(finished), filterAndSort(items, DownloadedItemFilter.Finished, DownloadedItemOrder.Source))
        assertEquals(
            listOf(bookmarked),
            filterAndSort(items, DownloadedItemFilter.Bookmarked, DownloadedItemOrder.Source),
        )
    }

    @Test
    fun `finished items are not counted as started`() {
        val finishedMidway = item(5, number = 4.0, sourceOrder = 4, position = 1_000, finished = true)

        assertEquals(
            emptyList<DownloadedItem>(),
            filterAndSort(listOf(finishedMidway), DownloadedItemFilter.Started, DownloadedItemOrder.Source),
        )
    }

    @Test
    fun `numbers sort with the ones missing last when ascending and first when descending`() {
        assertEquals(
            listOf(started, finished, unseen, bookmarked),
            filterAndSort(items, DownloadedItemFilter.All, DownloadedItemOrder.NumberAscending),
        )
        assertEquals(
            listOf(bookmarked, unseen, finished, started),
            filterAndSort(items, DownloadedItemFilter.All, DownloadedItemOrder.NumberDescending),
        )
    }

    @Test
    fun `items without recognized numbers sort by the source order both ways`() {
        val newest = item(5, number = null, sourceOrder = 0)
        val middle = item(6, number = null, sourceOrder = 1)
        val oldest = item(7, number = null, sourceOrder = 2)
        val unnumbered = listOf(middle, newest, oldest)

        assertEquals(
            listOf(oldest, middle, newest),
            filterAndSort(unnumbered, DownloadedItemFilter.All, DownloadedItemOrder.NumberAscending),
        )
        assertEquals(
            listOf(newest, middle, oldest),
            filterAndSort(unnumbered, DownloadedItemFilter.All, DownloadedItemOrder.NumberDescending),
        )
    }

    @Test
    fun `items sort by modification date and by size`() {
        assertEquals(
            listOf(started, bookmarked, finished, unseen),
            filterAndSort(items, DownloadedItemFilter.All, DownloadedItemOrder.Modified),
        )
        assertEquals(
            listOf(started, bookmarked, finished, unseen),
            filterAndSort(items, DownloadedItemFilter.All, DownloadedItemOrder.Size),
        )
    }

    @Test
    fun `the next item is the one left in the middle`() {
        assertEquals(started, nextItem(items))
    }

    @Test
    fun `the next item is the lowest numbered unfinished one when nothing was started`() {
        assertEquals(unseen, nextItem(listOf(unseen, finished, bookmarked)))
    }

    @Test
    fun `the next item falls back to the lowest numbered when everything is finished`() {
        val first = item(6, number = 1.0, sourceOrder = 6, finished = true)
        val second = item(7, number = 2.0, sourceOrder = 7, finished = true)

        assertEquals(first, nextItem(listOf(second, first)))
    }

    @Test
    fun `there is no next item without items`() {
        assertNull(nextItem(emptyList()))
    }

    private fun item(
        id: Long,
        number: Double?,
        sourceOrder: Long,
        position: Long = 0,
        finished: Boolean = false,
        bookmarked: Boolean = false,
        bytes: Long? = null,
        modifiedAt: Long = 0,
    ) = DownloadedItem(
        id = id,
        sourceOrder = sourceOrder,
        name = "Item $id",
        scanlator = null,
        finished = finished,
        bookmarked = bookmarked,
        position = position,
        number = number,
        file = bytes?.let { DownloadedFile(it, modifiedAt, null, null, "$id.mp4", "/$id.mp4", null, null) },
    )
}
