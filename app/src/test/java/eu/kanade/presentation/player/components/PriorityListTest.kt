package eu.kanade.presentation.player.components

import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PriorityListTest {
    @Test
    fun `server names with commas survive saving the editor and loading it again`() {
        val name = "Ryderjet: 720p - 1,20 Mbps"
        val edited = PriorityList.from(listOf("SUB Voe", name, "HD-1"), setOf(name))

        val savedOrder = HosterPriority.joinNames(edited.order)
        val savedDisabled = HosterPriority.joinNames(edited.disabled)
        val loaded = PriorityList.from(
            HosterPriority.parseNames(savedOrder),
            HosterPriority.parseNames(savedDisabled).toSet(),
        )

        assertEquals(edited.order, loaded.order)
        assertEquals(setOf(name), loaded.disabled)
    }

    @Test
    fun `reordering filtered results preserves hidden server positions`() {
        val list = PriorityList.from(listOf("SUB Voe", "HD-1", "LAT Byse", "SUB Mega"), setOf("HD-1"))
        val moved = list.move("SUB Mega", "SUB Voe", listOf("SUB Voe", "SUB Mega"))

        assertEquals(listOf("SUB Mega", "HD-1", "LAT Byse", "SUB Voe"), moved.order)
        assertEquals(setOf("HD-1"), moved.disabled)
    }

    @Test
    fun `prioritizing a group keeps its relative order and disabled servers`() {
        val list = PriorityList.from(
            listOf("HD-1", "LAT Voe", "HD-2", "LAT Byse", "LAT Mega"),
            setOf("lat voe"),
        )
        val prioritized = list.prioritize(HosterCategory.Latin)

        assertEquals(listOf("LAT Byse", "LAT Voe", "LAT Mega", "HD-1", "HD-2"), prioritized.order)
        assertEquals(setOf("LAT Voe"), prioritized.disabled)
    }

    @Test
    fun `moving to a position uses the entire group and preserves the other group`() {
        val list = PriorityList.from(
            listOf("HD-1", "SUB Voe", "HD-2", "SUB Mega", "LAT Byse"),
            setOf("SUB Voe", "SUB Mega"),
        )

        val movedAutomatic = list.moveToPosition("HD-1", 3)
        assertEquals(listOf("HD-2", "SUB Voe", "LAT Byse", "SUB Mega", "HD-1"), movedAutomatic.order)

        val movedManual = movedAutomatic.moveToPosition("SUB Mega", 1)
        assertEquals(listOf("HD-2", "SUB Mega", "LAT Byse", "SUB Voe", "HD-1"), movedManual.order)
    }

    @Test
    fun `selecting a source excludes unrelated servers even when the query is empty`() {
        assertFalse(matchesServerFilter("HD-1", listOf("Re:ANIME"), "Anime Ninja", null, ""))
        assertTrue(matchesServerFilter("SUB Voe", listOf("Anime Ninja", "AnimeAv1"), "Anime Ninja", null, ""))
        assertTrue(matchesServerFilter("SUB Voe", listOf("Anime Ninja"), null, HosterCategory.Subtitled, "ninja"))
    }

    @Test
    fun `server variants collapse bitrate differences and stay scoped to their source`() {
        val variants = listOf(
            ServerVariant("SUB Byse:1080p (1920x1080) - 4,07 Mbps", "Anime Ninja"),
            ServerVariant("SUB Byse:1080p (1920x1080) - 7,72 Mbps", "Anime Ninja"),
            ServerVariant("SUB Byse:1080p (1920x1080) [861 kbps]", "AnimeAv1"),
            ServerVariant("SUB Byse:720p (1280x720) - 976 kbps", "AnimeAv1"),
            ServerVariant("LAT Byse:1080p (1920x1080) - 4 Mbps", "Anime Ninja"),
        )

        assertEquals(
            listOf("SUB Byse:1080p (1920x1080)", "LAT Byse:1080p (1920x1080)"),
            serverVariantLabels("Byse", variants, source = "Anime Ninja"),
        )
        assertEquals(3, serverVariantLabels("Byse", variants, source = null).size)
    }

    @Test
    fun `shared servers appear in each source group and a source search hides unrelated groups`() {
        val servers = listOf("HD-1", "SUB Voe", "Unknown")
        val sources = mapOf("hd-1" to listOf("Re:ANIME"), "sub voe" to listOf("Anime Ninja", "AnimeAv1"))

        assertEquals(
            mapOf(
                "Anime Ninja" to listOf("SUB Voe"),
                "AnimeAv1" to listOf("SUB Voe"),
                "Re:ANIME" to listOf("HD-1"),
                null to listOf("Unknown"),
            ),
            groupServersBySource(servers, sources, ""),
        )
        assertEquals(
            mapOf("Anime Ninja" to listOf("SUB Voe")),
            groupServersBySource(listOf("SUB Voe"), sources, "Ninja"),
        )
    }

    @Test
    fun `language tags match bare and bracketed prefixes`() {
        assertTrue(HosterCategory.Dubbed.matches("DUB Voe"))
        assertTrue(HosterCategory.Dubbed.matches("[Doblado] Mega"))
        assertTrue(HosterCategory.Latin.matches("[LAT] StreamWish:720p"))
        assertFalse(HosterCategory.Dubbed.matches("Dubz"))
        assertFalse(HosterCategory.Subtitled.matches("DUB Voe"))
    }
}
