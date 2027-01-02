package mihon.core.migration.migrations

import eu.kanade.tachiyomi.network.NetworkPreferences
import eu.kanade.tachiyomi.network.PREF_DOH_CLOUDFLARE
import eu.kanade.tachiyomi.network.PREF_DOH_QUAD9
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import mihon.core.migration.MigrationContext
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.Preference

class RemoveMullvadDohMigrationTest {

    private fun migrate(storedProvider: Int): Preference<Int> {
        val dohProvider = mockk<Preference<Int>> {
            every { get() } returns storedProvider
            every { set(any()) } just runs
        }
        val networkPreferences = mockk<NetworkPreferences> {
            every { dohProvider() } returns dohProvider
        }

        runTest {
            assertTrue(
                RemoveMullvadDohMigration(networkPreferences)(MigrationContext(dryrun = false, previousVersion = 146)),
            )
        }
        return dohProvider
    }

    @Test
    fun `Mullvad moves to Quad9`() {
        val dohProvider = migrate(storedProvider = 9)

        verify(exactly = 1) { dohProvider.set(PREF_DOH_QUAD9) }
    }

    @Test
    fun `other providers are left alone`() {
        val dohProvider = migrate(storedProvider = PREF_DOH_CLOUDFLARE)

        verify(exactly = 0) { dohProvider.set(any()) }
    }

    @Test
    fun `no provider selected is left alone`() {
        val dohProvider = migrate(storedProvider = -1)

        verify(exactly = 0) { dohProvider.set(any()) }
    }
}
