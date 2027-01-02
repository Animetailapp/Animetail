package tachiyomi.domain.updates.service

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.TriState
import tachiyomi.core.common.preference.getEnum
import tachiyomi.core.common.preference.getLongArray
import tachiyomi.domain.updates.model.CompactRowSize
import tachiyomi.domain.updates.model.ReleaseScreen
import tachiyomi.domain.updates.model.UpdatesQuickFilter

@Inject
@SingleIn(AppScope::class)
class UpdatesPreferences(
    preferenceStore: PreferenceStore,
) {

    val filterBookmarked: Preference<TriState> = preferenceStore.getEnum(
        "pref_filter_updates_bookmarked",
        TriState.DISABLED,
    )

    val filterExcludedScanlators: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_filter_updates_hide_excluded_scanlators",
        false,
    )

    val filterIncludedCategories: Preference<List<Long>> = preferenceStore.getLongArray(
        "pref_filter_updates_included_categories",
        emptyList(),
    )

    val filterExcludedCategories: Preference<List<Long>> = preferenceStore.getLongArray(
        "pref_filter_updates_excluded_categories",
        emptyList(),
    )

    val animeFilterBookmarked: Preference<TriState> = preferenceStore.getEnum(
        "pref_filter_updates_anime_bookmarked",
        TriState.DISABLED,
    )

    val animeFilterFillermarked: Preference<TriState> = preferenceStore.getEnum(
        "pref_filter_updates_anime_fillermarked",
        TriState.DISABLED,
    )

    val animeQuickFilter: Preference<UpdatesQuickFilter> = preferenceStore.getEnum(
        "pref_updates_anime_quick_filter",
        UpdatesQuickFilter.ALL,
    )

    val mangaQuickFilter: Preference<UpdatesQuickFilter> = preferenceStore.getEnum(
        "pref_updates_manga_quick_filter",
        UpdatesQuickFilter.ALL,
    )

    private val updatesList = ReleaseListPreferences(preferenceStore, "pref_updates", CompactRowSize.SMALL)

    private val upcomingList = ReleaseListPreferences(preferenceStore, "pref_upcoming", CompactRowSize.MEDIUM)

    val upcomingFollowsUpdates: Preference<Boolean> =
        preferenceStore.getBoolean("pref_upcoming_follows_updates_design", false)

    /** The design [screen] uses. Upcoming keeps its own while it follows the one of Updates. */
    fun releaseList(screen: ReleaseScreen, upcomingFollowsUpdates: Boolean): ReleaseListPreferences =
        if (screen == ReleaseScreen.UPCOMING && !upcomingFollowsUpdates) upcomingList else updatesList

    /** Columns of the updates grid in portrait; 0 fits as many 120 dp cells as the width allows. */
    val gridPortraitColumns: Preference<Int> = preferenceStore.getInt("pref_updates_grid_portrait_columns", 0)

    /** Columns of the updates grid in landscape; 0 fits as many 120 dp cells as the width allows. */
    val gridLandscapeColumns: Preference<Int> = preferenceStore.getInt("pref_updates_grid_landscape_columns", 0)
}
