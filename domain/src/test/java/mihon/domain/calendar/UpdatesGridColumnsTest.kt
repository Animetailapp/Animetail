package mihon.domain.calendar

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UpdatesGridColumnsTest {

    @Test
    fun `the chosen count follows the orientation`() {
        assertEquals(
            4,
            updatesColumnsFor(landscape = false, portraitColumns = 4, landscapeColumns = 6, screenWidthDp = 360),
        )
        assertEquals(
            6,
            updatesColumnsFor(landscape = true, portraitColumns = 4, landscapeColumns = 6, screenWidthDp = 800),
        )
    }

    @Test
    fun `automatic grows with the width but never drops below three`() {
        assertEquals(3, updatesColumnsFor(false, AUTOMATIC_COLUMNS, AUTOMATIC_COLUMNS, 360))
        assertEquals(6, updatesColumnsFor(true, AUTOMATIC_COLUMNS, AUTOMATIC_COLUMNS, 800))
    }

    @Test
    fun `a stored value below one counts as automatic`() {
        assertEquals(3, updatesColumnsFor(false, portraitColumns = 0, landscapeColumns = 6, screenWidthDp = 360))
        assertEquals(6, updatesColumnsFor(true, portraitColumns = 4, landscapeColumns = -2, screenWidthDp = 800))
    }

    @Test
    fun `a stored value outside the options is still offered`() {
        assertEquals(listOf(0, 2, 3, 4, 5, 6), updatesColumnOptions(landscape = false, stored = 4))
        assertEquals(listOf(0, 2, 3, 4, 5, 6, 9), updatesColumnOptions(landscape = false, stored = 9))
        assertEquals(listOf(0, 1, 3, 4, 5, 6, 7, 8), updatesColumnOptions(landscape = true, stored = 1))
    }

    @Test
    fun `automatic previews a typical row`() {
        assertEquals(3, updatesPreviewColumns(landscape = false, columns = AUTOMATIC_COLUMNS))
        assertEquals(5, updatesPreviewColumns(landscape = true, columns = AUTOMATIC_COLUMNS))
        assertEquals(4, updatesPreviewColumns(landscape = true, columns = 4))
    }
}
