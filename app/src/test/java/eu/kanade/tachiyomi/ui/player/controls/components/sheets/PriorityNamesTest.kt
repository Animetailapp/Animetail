package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PriorityNamesTest {

    @Test
    fun `download pages are left out of the hoster priority`() {
        val hosters = listOf(
            HosterState.Idle("Voe"),
            HosterState.Ready("1fichier", emptyList(), emptyList(), isDownloadPage = true),
            HosterState.Ready("Byse", emptyList(), emptyList()),
        )

        assertEquals(listOf("Voe", "Byse"), hosters.priorityNames())
    }
}
