package mihon.core.migration.migrations

import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.simkl.Simkl
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklOAuth
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import mihon.core.migration.MigrationContext
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LogOutSimklAuthV1MigrationTest {

    @Test
    fun `logs out legacy Auth v1 login`() = runTest {
        val simkl = mockSimkl(isLoggedIn = true, token = SimklOAuth(accessToken = "legacy-v1-token"))
        val migration = LogOutSimklAuthV1Migration(mockTrackerManager(simkl))

        assertTrue(migration(MigrationContext(dryrun = false, previousVersion = 145)))
        verify(exactly = 1) { simkl.logout() }
    }

    @Test
    fun `keeps Auth v2 login that has a refresh token`() = runTest {
        val v2Token = SimklOAuth(
            accessToken = "access-v2-token",
            expiresIn = 604_800L,
            refreshToken = "refresh-v2-token",
        )
        val simkl = mockSimkl(isLoggedIn = true, token = v2Token)
        val migration = LogOutSimklAuthV1Migration(mockTrackerManager(simkl))

        assertTrue(migration(MigrationContext(dryrun = false, previousVersion = 145)))
        verify(exactly = 0) { simkl.logout() }
    }

    @Test
    fun `does nothing when user is not logged in to Simkl`() = runTest {
        val simkl = mockSimkl(isLoggedIn = false, token = null)
        val migration = LogOutSimklAuthV1Migration(mockTrackerManager(simkl))

        assertTrue(migration(MigrationContext(dryrun = false, previousVersion = 145)))
        verify(exactly = 0) { simkl.logout() }
    }

    private fun mockSimkl(isLoggedIn: Boolean, token: SimklOAuth?): Simkl = mockk {
        every { this@mockk.isLoggedIn } returns isLoggedIn
        every { restoreToken() } returns token
        every { logout() } just runs
    }

    private fun mockTrackerManager(simkl: Simkl): TrackerManager = mockk {
        every { this@mockk.simkl } returns simkl
    }
}
