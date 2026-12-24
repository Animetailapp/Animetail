package eu.kanade.tachiyomi.extension.anime.model

import android.graphics.drawable.Drawable
import eu.kanade.tachiyomi.animesource.AnimeSource
import mihon.domain.extension.model.ContentWarning
import mihon.domain.extension.model.ExtensionStore
import tachiyomi.domain.source.anime.model.StubAnimeSource

sealed interface AnimeExtension {

    val name: String
    val pkgName: String
    val versionName: String
    val versionCode: Long
    val libVersion: Double?
    val lang: String?
    val contentWarning: ContentWarning
    val isTorrent: Boolean

    // KMK -->
    val signatureHash: String?
    val repoName: String?
    // KMK <--

    /**
     * An extension whose apk is on the device, whether or not it ended up being loaded.
     */
    sealed interface Installed : AnimeExtension {
        val isShared: Boolean

        /** SHA-256 digests of the certificates its apk is signed with. */
        val signatures: List<String>

        val hasUpdate: Boolean

        val store: ExtensionStore?

        /**
         * The newest listing of this extension among the stores whose signing key it's signed with. An
         * apk from any other store can't replace it, so only these are where its updates come from.
         */
        fun findListing(available: Collection<Available>): Available? {
            return available
                .filter { it.pkgName == pkgName && it.store.signingKey in signatures }
                .maxWithOrNull(compareBy<Available> { it.versionCode }.thenBy { it.libVersion })
        }

        fun findUpdate(available: Collection<Available>): Available? {
            val installedLibVersion = libVersion
            return findListing(available)?.takeIf {
                it.versionCode > versionCode || (installedLibVersion != null && it.libVersion > installedLibVersion)
            }
        }
    }

    /**
     * An extension that isn't on the device yet, as listed by an [ExtensionStore].
     */
    data class Available(
        override val name: String,
        override val pkgName: String,
        override val versionName: String,
        override val versionCode: Long,
        override val libVersion: Double,
        override val lang: String,
        override val contentWarning: ContentWarning,
        override val isTorrent: Boolean,
        // KMK -->
        override val signatureHash: String,
        override val repoName: String,
        // KMK <--
        val sources: List<AnimeSource>,
        val apkUrl: String,
        val iconUrl: String,
        val store: ExtensionStore,
    ) : AnimeExtension {

        /** What the same store lists now for this extension, or null if it's still this apk or an older one. */
        fun findReplacement(available: Collection<Available>): Available? {
            return available.find {
                it.pkgName == pkgName &&
                    it.store.indexUrl == store.indexUrl &&
                    it.apkUrl != apkUrl &&
                    it.versionCode >= versionCode
            }
        }

        data class AnimeSource(
            val id: Long,
            val lang: String,
            val name: String,
            val baseUrl: String,
        ) {
            fun toStubSource(): StubAnimeSource {
                return StubAnimeSource(
                    id = this.id,
                    lang = this.lang,
                    name = this.name,
                )
            }
        }
    }

    /**
     * An installed extension whose sources are registered and usable.
     */
    data class Loaded(
        override val name: String,
        override val pkgName: String,
        override val versionName: String,
        override val versionCode: Long,
        override val libVersion: Double,
        override val lang: String,
        override val contentWarning: ContentWarning,
        override val isTorrent: Boolean,
        override val isShared: Boolean,
        override val signatures: List<String> = emptyList(),
        // KMK -->
        override val signatureHash: String,
        /** Guessing repo name from built-in signatures preset */
        override val repoName: String? = null,
        // KMK <--
        val pkgFactory: String?,
        val sources: List<AnimeSource>,
        val icon: Drawable?,
        override val hasUpdate: Boolean = false,
        val isObsolete: Boolean = false,
        override val store: ExtensionStore? = null,
    ) : Installed

    /**
     * An installed extension that was never loaded, so it provides no sources. [lang] is derived
     * from the sources and [libVersion] from metadata, so neither is always known here.
     */
    data class NotLoaded(
        override val name: String,
        override val pkgName: String,
        override val versionName: String,
        override val versionCode: Long,
        override val isShared: Boolean,
        override val signatures: List<String> = emptyList(),
        override val contentWarning: ContentWarning,
        override val isTorrent: Boolean = false,
        // KMK -->
        override val signatureHash: String? = null,
        override val repoName: String? = null,
        // KMK <--
        override val libVersion: Double? = null,
        override val lang: String? = null,
        override val hasUpdate: Boolean = false,
        override val store: ExtensionStore? = null,
        val reason: Reason,
    ) : Installed {

        sealed interface Reason {
            /** Signature isn't trusted yet. Resolvable by the user accepting it. */
            data class Untrusted(val signatureHash: String) : Reason

            /** Its [contentWarning] isn't one the user chose to load. */
            data object Filtered : Reason

            /** No signature to check against at all. */
            data object Unsigned : Reason

            /** Built against an extension lib this app version can't run. */
            data object UnsupportedLibVersion : Reason

            /** Required package metadata is missing. */
            data object Malformed : Reason

            /** Threw while its classes or sources were being instantiated. */
            data class Failed(val message: String, val stackTrace: String) : Reason
        }
    }
}
