package eu.kanade.tachiyomi.data.track

import com.animetail.desktop.core.SettingsStore
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

class TrackerDependencies(
    val client: OkHttpClient,
    val json: Json,
    val settingsStore: SettingsStore,
)
