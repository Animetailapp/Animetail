package eu.kanade.presentation.player.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class PrioritySectionsTest {
    private val sources = mapOf("voe" to listOf("Anime A", "Anime B"), "mega" to listOf("Anime A"))

    @Test
    fun `sections rank each group on its own`() {
        val list = PriorityList.from(listOf("Voe", "HD-1", "Mega"), setOf("Voe"))

        assertEquals(listOf("HD-1", "Mega"), list.section(automatic = true))
        assertEquals(listOf("Voe"), list.section(automatic = false))
    }

    @Test
    fun `grouped section lists a server under each of its sources`() {
        val section = prioritySection(true, listOf("Voe", "Mega", "HD-1"), true, sources, "")

        assertEquals(listOf("Anime A", "Anime B", null), section.groups.map { it.source })
        assertEquals(listOf("Voe", "Mega"), section.groups.first().names)
        assertEquals(3, section.count)
    }

    @Test
    fun `row keys differ between sections and source groups`() {
        val automatic = prioritySection(true, listOf("Voe"), true, sources, "")
        val manual = prioritySection(false, listOf("Voe"), true, sources, "")

        assertNotEquals(
            automatic.rowKey(automatic.groups[0], "Voe"),
            manual.rowKey(manual.groups[0], "Voe"),
        )
        assertNotEquals(
            automatic.rowKey(automatic.groups[0], "Voe"),
            automatic.rowKey(automatic.groups[1], "Voe"),
        )
    }

    @Test
    fun `neighbours stay inside the group`() {
        val group = ServerGroup("Anime A", listOf("Voe", "Mega", "Byse"))

        assertEquals(null, group.before("Voe"))
        assertEquals("Voe", group.before("Mega"))
        assertEquals("Byse", group.after("Mega"))
        assertEquals(null, group.after("Byse"))
    }

    @Test
    fun `item count follows collapsed sections and source groups`() {
        val flat = prioritySection(false, listOf("Voe", "Mega"), false, sources, "")
        val grouped = prioritySection(false, listOf("Voe", "Mega", "HD-1"), true, sources, "")

        assertEquals(3, flat.itemCount(collapsed = false, collapsedGroups = emptyList()))
        assertEquals(1, flat.itemCount(collapsed = true, collapsedGroups = emptyList()))
        assertEquals(1 + 3 + 2 + 2, grouped.itemCount(collapsed = false, collapsedGroups = emptyList()))
        val collapsedFirst = listOf(grouped.collapseKey(grouped.groups.first()))
        assertEquals(1 + 3 + 2 + 2 - 2, grouped.itemCount(collapsed = false, collapsedGroups = collapsedFirst))
    }
}
