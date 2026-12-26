package eu.kanade.tachiyomi.ui.player.cast

/**
 * Pure JVM cast backend selector matching Android's `CastBackend`.
 */
enum class CastBackend {
    DIRECT_CAST,
    DLNA,
    EXTERNAL_RELAY,
}
