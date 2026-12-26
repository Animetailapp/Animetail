package eu.kanade.tachiyomi.util

import kotlinx.serialization.json.Json

/**
 * App provided default [Json] instance matching Android `source-api` extensions-lib 16.
 */
val defaultJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}
