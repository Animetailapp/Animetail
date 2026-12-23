package eu.kanade.presentation.more.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import eu.kanade.core.preference.asState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.tachiyomi.util.system.AuthenticatorUtil.authenticate
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.ExtensionStoresRoute
import mihon.core.navigation.LocalNavigator
import mihon.domain.extension.model.ContentWarning
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.inverted
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Serializable
data object SettingsBrowseScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.browse

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val navigator = LocalNavigator.current

        val sourcePreferences = remember { context.appGraph.sourcePreferences }
        val getMangaExtensionStoreCountAsFlow = remember { context.appGraph.getMangaExtensionStoreCountAsFlow }
        val getAnimeExtensionStoreCountAsFlow = remember { context.appGraph.getAnimeExtensionStoreCountAsFlow }

        val mangaReposCount by getMangaExtensionStoreCountAsFlow.subscribe().collectAsState(0)
        val animeReposCount by getAnimeExtensionStoreCountAsFlow.subscribe().collectAsState(0)

        // SY -->
        val scope = rememberCoroutineScope()
        val uiPreferences = remember { context.appGraph.uiPreferences }
        val hideFeedTab by remember { uiPreferences.hideFeedTab.asState(scope) }
        // SY <--

        return listOf(
            Preference.PreferenceGroup(
                title = stringResource(MR.strings.label_sources),
                preferenceItems = listOf(
                    // KMK -->
                    Preference.PreferenceItem.SwitchPreference(
                        preference = sourcePreferences.relatedAnimes,
                        title = stringResource(TLMR.strings.pref_source_related_animes),
                        subtitle = stringResource(TLMR.strings.pref_source_related_animes_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = sourcePreferences.sourceRelations,
                        title = stringResource(TLMR.strings.pref_source_relations),
                        subtitle = stringResource(TLMR.strings.pref_source_relations_summary),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = sourcePreferences.sourceRecommendations,
                        title = stringResource(TLMR.strings.pref_source_recommendations),
                        subtitle = stringResource(TLMR.strings.pref_source_recommendations_summary),
                    ),
                    // KMK <--
//                    kotlin.run {
//                        val count by sourcePreferences.sourcesTabCategories().collectAsState()
//                        Preference.PreferenceItem.TextPreference(
//                            title = stringResource(MR.strings.action_edit_categories),
//                            subtitle = pluralStringResource(MR.plurals.num_categories, count.size, count.size),
//                            onClick = {
//                                navigator.push(SourceCategoryScreen())
//                            },
//                        )
//                    },
//                    Preference.PreferenceItem.SwitchPreference(
//                        pref = sourcePreferences.sourcesTabCategoriesFilter(),
//                        title = stringResource(SYMR.strings.pref_source_source_filtering),
//                        subtitle = stringResource(SYMR.strings.pref_source_source_filtering_summery),
//                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.useNewSourceNavigation,
                        title = stringResource(TLMR.strings.pref_source_navigation),
                        subtitle = stringResource(TLMR.strings.pref_source_navigation_summery),
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.feed),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.hideFeedTab.inverted(),
                        title = stringResource(TLMR.strings.pref_show_feed_tab),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = uiPreferences.feedTabInFront,
                        title = stringResource(TLMR.strings.pref_feed_position),
                        subtitle = stringResource(TLMR.strings.pref_feed_position_summery),
                        enabled = hideFeedTab.not(),
                    ),
                    // KMK -->
                    Preference.PreferenceItem.SwitchPreference(
                        preference = sourcePreferences.hideInLibraryFeedItems.inverted(),
                        title = stringResource(TLMR.strings.pref_show_in_library_items),
                    ),
                    // KMK <--
                ),
            ),
            // SY <--

            Preference.PreferenceGroup(
                title = stringResource(MR.strings.label_sources),
                preferenceItems = listOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = sourcePreferences.hideInAnimeLibraryItems.inverted(),
                        title = stringResource(TLMR.strings.pref_show_in_anime_library_items),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = sourcePreferences.hideInLibraryItems.inverted(),
                        title = stringResource(TLMR.strings.pref_show_in_manga_library_items),
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(AYMR.strings.label_anime_extension_repos),
                        subtitle = pluralStringResource(
                            MR.plurals.num_repos,
                            animeReposCount.toInt(),
                            animeReposCount,
                        ),
                        onClick = {
                            navigator.push(ExtensionStoresRoute(isManga = false))
                        },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(AYMR.strings.label_manga_extension_repos),
                        subtitle = pluralStringResource(
                            MR.plurals.num_repos,
                            mangaReposCount.toInt(),
                            mangaReposCount,
                        ),
                        onClick = {
                            navigator.push(ExtensionStoresRoute(isManga = true))
                        },
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringResource(MR.strings.pref_category_extensions),
                preferenceItems = listOf(
                    Preference.PreferenceItem.MultiSelectListPreference(
                        preference = sourcePreferences.enabledContentWarnings,
                        entries = mapOf(
                            ContentWarning.SAFE to stringResource(MR.strings.ext_content_warning_safe),
                            ContentWarning.MIXED to stringResource(MR.strings.ext_content_warning_mixed),
                            ContentWarning.NSFW to stringResource(MR.strings.ext_content_warning_nsfw),
                        ),
                        title = stringResource(MR.strings.pref_allowed_content_warnings),
                        subtitleProvider = { value, entries ->
                            remember(value, entries) {
                                entries.filterKeys { it in value }.values.joinToString()
                            }
                                .takeUnless { it.isBlank() }
                                ?: stringResource(MR.strings.none)
                        },
                        onValueChanged = { newValue ->
                            val added = newValue - sourcePreferences.enabledContentWarnings.get()
                            if (added.any { it != ContentWarning.SAFE }) {
                                (context as FragmentActivity).authenticate(
                                    title = context.stringResource(MR.strings.pref_allowed_content_warnings),
                                )
                            } else {
                                true
                            }
                        },
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = sourcePreferences.applyContentWarningsToInstalled,
                        title = stringResource(MR.strings.pref_apply_content_warnings_to_installed),
                        subtitle = stringResource(MR.strings.pref_apply_content_warnings_to_installed_summary),
                        onValueChanged = { newValue ->
                            if (newValue) {
                                true
                            } else {
                                (context as FragmentActivity).authenticate(
                                    title = context.stringResource(
                                        MR.strings.pref_apply_content_warnings_to_installed,
                                    ),
                                )
                            }
                        },
                    ),
                    Preference.PreferenceItem.InfoPreference(stringResource(MR.strings.content_warnings_info)),
                ),
            ),
        )
    }
}
