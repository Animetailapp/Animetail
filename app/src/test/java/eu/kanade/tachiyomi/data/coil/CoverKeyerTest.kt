package eu.kanade.tachiyomi.data.coil

import coil3.request.Options
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import eu.kanade.tachiyomi.data.cache.MangaCoverCache
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.entries.manga.model.MangaCover

class CoverKeyerTest {
    private val options = mockk<Options>()

    @Test
    fun mangaUsesCustomCoverOutsideLibrary() {
        val cache = mockk<MangaCoverCache> { every { hasCustomCover(1L) } returns true }
        val keyer = MangaCoverKeyer(cache)
        val cover = MangaCover(1L, 2L, false, "https://example.com/cover", 3L)

        assertEquals("manga;1;3", keyer.key(cover, options))
    }

    @Test
    fun mangaWithoutCustomCoverUsesThumbnailUrl() {
        val cache = mockk<MangaCoverCache> { every { hasCustomCover(1L) } returns false }
        val keyer = MangaCoverKeyer(cache)
        val cover = MangaCover(1L, 2L, true, "https://example.com/cover", 3L)

        assertEquals("manga;https://example.com/cover;3", keyer.key(cover, options))
    }

    @Test
    fun animeUsesCustomCoverOutsideLibrary() {
        val cache = mockk<AnimeCoverCache> { every { hasCustomCover(1L) } returns true }
        val keyer = AnimeCoverKeyer(cache)
        val cover = AnimeCover(1L, 2L, false, "https://example.com/cover", 3L)

        assertEquals("anime;1;3", keyer.key(cover, options))
    }

    @Test
    fun animeWithoutCustomCoverUsesThumbnailUrl() {
        val cache = mockk<AnimeCoverCache> { every { hasCustomCover(1L) } returns false }
        val keyer = AnimeCoverKeyer(cache)
        val cover = AnimeCover(1L, 2L, true, "https://example.com/cover", 3L)

        assertEquals("anime;https://example.com/cover;3", keyer.key(cover, options))
    }
}
