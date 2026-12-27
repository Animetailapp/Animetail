package tachiyomi.domain.updates.service

import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum
import tachiyomi.domain.updates.model.CompactRowSize
import tachiyomi.domain.updates.model.CompactRowStyle
import tachiyomi.domain.updates.model.UpdatesLayout

/** The design of one list of releases, stored under [prefix]. */
class ReleaseListPreferences(
    preferenceStore: PreferenceStore,
    prefix: String,
    defaultRowSize: CompactRowSize,
) {
    val layout: Preference<UpdatesLayout> = preferenceStore.getEnum("${prefix}_layout", UpdatesLayout.CARDS)

    val rowSize: Preference<CompactRowSize> = preferenceStore.getEnum("${prefix}_compact_size", defaultRowSize)

    val rowStyle: Preference<CompactRowStyle> =
        preferenceStore.getEnum("${prefix}_compact_style", CompactRowStyle.JOINED)

    val blurredBackground: Preference<Boolean> = preferenceStore.getBoolean("${prefix}_compact_blur", false)

    val showCovers: Preference<Boolean> = preferenceStore.getBoolean("${prefix}_compact_covers", true)

    val showGenres: Preference<Boolean> = preferenceStore.getBoolean("${prefix}_compact_genres", true)
}
