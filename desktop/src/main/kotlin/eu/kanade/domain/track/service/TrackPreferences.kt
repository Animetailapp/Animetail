package eu.kanade.domain.track.service

import eu.kanade.domain.track.model.AutoTrackState
import eu.kanade.tachiyomi.data.track.Tracker
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum

class TrackPreferences(
    private val preferenceStore: PreferenceStore,
) {
    fun trackUsername(tracker: Tracker) = preferenceStore.getString(
        Preference.privateKey("pref_mangasync_username_${tracker.id}"),
        "",
    )

    fun trackDisplayUsername(tracker: Tracker) = preferenceStore.getString(
        Preference.privateKey("pref_mangasync_displayname_${tracker.id}"),
        "",
    )

    fun trackPassword(tracker: Tracker) = preferenceStore.getString(
        Preference.privateKey("pref_mangasync_password_${tracker.id}"),
        "",
    )

    fun trackAuthExpired(tracker: Tracker) = preferenceStore.getBoolean(
        Preference.privateKey("pref_tracker_auth_expired_${tracker.id}"),
        false,
    )

    fun setCredentials(tracker: Tracker, username: String, password: String) {
        trackUsername(tracker).set(username)
        trackPassword(tracker).set(password)
        trackAuthExpired(tracker).set(false)
    }

    fun trackToken(tracker: Tracker) = preferenceStore.getString(Preference.privateKey("track_token_${tracker.id}"), "")

    fun trackOAuthCodeVerifier(tracker: Tracker) = preferenceStore.getString(
        Preference.privateKey("track_oauth_code_verifier_${tracker.id}"),
        "",
    )

    fun trackOAuthState(tracker: Tracker) = preferenceStore.getString(
        Preference.privateKey("track_oauth_state_${tracker.id}"),
        "",
    )

    fun trackApiKey(tracker: Tracker) = preferenceStore.getString(
        Preference.privateKey("track_api_key_${tracker.id}"),
        "",
    )

    fun setApiKey(tracker: Tracker, apiKey: String) {
        trackApiKey(tracker).set(apiKey)
    }

    val anilistScoreType: Preference<String> = preferenceStore.getString("anilist_score_type", "POINT_10")
    val kitsuScoreType: Preference<String> = preferenceStore.getString("kitsu_score_type", "advanced")
    val mangabakaScoreType: Preference<String> = preferenceStore.getString("mangabaka_score_type", "step_1")
    val autoUpdateTrack: Preference<Boolean> = preferenceStore.getBoolean("pref_auto_update_manga_sync_key", true)
    val trackOnAddingToLibrary: Preference<Boolean> = preferenceStore.getBoolean("track_on_adding_to_library", true)
    val showNextEpisodeAiringTime: Preference<Boolean> = preferenceStore.getBoolean(
        "show_next_episode_airing_time",
        true,
    )

    fun syncEnhancedTrackers() = preferenceStore.getBoolean("sync_enhanced_trackers", true)
    fun smartTrackerSync() = preferenceStore.getBoolean("smart_sync_trackers", true)

    val autoUpdateTrackOnMarkRead: Preference<AutoTrackState> = preferenceStore.getEnum(
        "pref_auto_update_manga_on_mark_read",
        AutoTrackState.ALWAYS,
    )
}
