package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.player.HorizontalSwipeGesture
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

/**
 * The on/off "horizontal seek gesture" switch became the Seek/Speed/Off horizontal swipe choice.
 */
@Inject
@ContributesIntoSet(AppScope::class)
class HorizontalSwipeGestureMigration(
    private val preferenceStore: PreferenceStore,
    private val gesturePreferences: GesturePreferences,
) : Migration {
    override val version = 145f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val horizontalSeek = preferenceStore.getBoolean("pref_gesture_horizontal_seek", true)
        if (!horizontalSeek.isSet()) return true

        gesturePreferences.horizontalSwipeGesture().set(
            if (horizontalSeek.get()) HorizontalSwipeGesture.Seek else HorizontalSwipeGesture.Off,
        )
        horizontalSeek.delete()

        return true
    }
}
