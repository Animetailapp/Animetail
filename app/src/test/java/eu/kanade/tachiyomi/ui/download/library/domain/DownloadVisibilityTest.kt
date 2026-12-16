package eu.kanade.tachiyomi.ui.download.library.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadVisibilityTest {

    private data class Entry(val id: Long, val parentId: Long? = null)

    private val library = Entry(id = 1L)
    private val season = Entry(id = 2L, parentId = 1L)
    private val outsideLibrary = Entry(id = 3L)

    private fun titles(vararg entries: Entry) = flowOf(entries.toList())

    @Test
    fun `downloads hide secret entries and their seasons`() {
        val secretIds = setOf(1L)

        assertFalse(isDownloadVisible(1L, secretIds))
        assertFalse(isDownloadVisible(2L, secretIds, parentId = 1L))
        assertTrue(isDownloadVisible(3L, secretIds))
        assertTrue(isDownloadVisible(4L, secretIds, parentId = 3L))
    }

    @Test
    fun `nothing is emitted before the secret ids arrive`() = runTest {
        val secretIds = MutableSharedFlow<Set<Long>>()
        val emissions = mutableListOf<List<Entry>>()
        val job = launch {
            visibleDownloads(titles(library, outsideLibrary), flowOf(Unit), secretIds, Entry::id, Entry::parentId)
                .collect { emissions += it }
        }
        advanceUntilIdle()

        assertTrue(emissions.isEmpty())

        secretIds.emit(emptySet())
        advanceUntilIdle()

        assertEquals(listOf(listOf(library, outsideLibrary)), emissions)
        job.cancel()
    }

    @Test
    fun `an entry is hidden as soon as its id becomes secret`() = runTest {
        val secretIds = MutableStateFlow(emptySet<Long>())
        val emissions = mutableListOf<List<Entry>>()
        val job = launch {
            visibleDownloads(titles(library, outsideLibrary), flowOf(Unit), secretIds, Entry::id, Entry::parentId)
                .collect { emissions += it }
        }
        advanceUntilIdle()

        secretIds.value = setOf(library.id)
        advanceUntilIdle()

        assertEquals(listOf(listOf(library, outsideLibrary), listOf(outsideLibrary)), emissions)
        job.cancel()
    }

    @Test
    fun `a season is hidden when its parent becomes secret`() = runTest {
        val secretIds = MutableStateFlow(emptySet<Long>())
        val emissions = mutableListOf<List<Entry>>()
        val job = launch {
            visibleDownloads(titles(season, outsideLibrary), flowOf(Unit), secretIds, Entry::id, Entry::parentId)
                .collect { emissions += it }
        }
        advanceUntilIdle()

        secretIds.value = setOf(library.id)
        advanceUntilIdle()

        assertEquals(listOf(listOf(season, outsideLibrary), listOf(outsideLibrary)), emissions)
        job.cancel()
    }

    @Test
    fun `a title outside the library without categories stays visible`() = runTest {
        val shown = visibleDownloads(
            flowOf(listOf(outsideLibrary)),
            flowOf(Unit),
            flowOf(setOf(library.id)),
            Entry::id,
            Entry::parentId,
        ).take(1).toList()

        assertEquals(listOf(listOf(outsideLibrary)), shown)
    }

    @Test
    fun `a single title is null until the secret ids arrive and once it is secret`() = runTest {
        val secretIds = MutableSharedFlow<Set<Long>>()
        val emissions = mutableListOf<Entry?>()
        val job = launch {
            visibleDownload(flowOf(season), flowOf(Unit), secretIds, Entry::id, Entry::parentId)
                .collect { emissions += it }
        }
        advanceUntilIdle()

        assertTrue(emissions.isEmpty())

        secretIds.emit(emptySet())
        secretIds.emit(setOf(library.id))
        advanceUntilIdle()

        assertEquals(listOf(season, null), emissions)
        job.cancel()
    }
}
