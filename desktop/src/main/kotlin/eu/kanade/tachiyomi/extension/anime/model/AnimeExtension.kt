package eu.kanade.tachiyomi.extension.anime.model

import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import eu.kanade.tachiyomi.animesource.AnimeSource

sealed class AnimeExtension {
    abstract val name: String
    abstract val pkgName: String
    abstract val versionName: String
    abstract val versionCode: Long
    abstract val libVersion: Double
    abstract val lang: String?
    abstract val isNsfw: Boolean

    data class Installed(
        override val name: String,
        override val pkgName: String,
        override val versionName: String,
        override val versionCode: Long,
        override val libVersion: Double,
        override val lang: String?,
        override val isNsfw: Boolean,
        val sources: List<AnimeSource>,
        val iconPath: String? = null,
        val sha256Fingerprint: String? = null,
        val hasUpdate: Boolean = false,
        val isUnofficial: Boolean = false,
        val isObsolete: Boolean = false,
        val isShared: Boolean = false,
    ) : AnimeExtension()

    data class Available(
        override val name: String,
        override val pkgName: String,
        override val versionName: String,
        override val versionCode: Long,
        override val libVersion: Double,
        override val lang: String,
        override val isNsfw: Boolean,
        val repoUrl: String,
        val apkUrl: String,
        val iconUrl: String,
    ) : AnimeExtension()

    data class Untrusted(
        override val name: String,
        override val pkgName: String,
        override val versionName: String,
        override val versionCode: Long,
        override val libVersion: Double,
        val signatureHash: String,
        override val lang: String? = null,
        override val isNsfw: Boolean = false,
    ) : AnimeExtension()

    companion object {
        fun fromLoaded(
            ext: LoadedApkExtension,
            trusted: Boolean,
            hasUpdate: Boolean = false,
        ): AnimeExtension = if (trusted) {
            Installed(
                name = ext.name,
                pkgName = ext.pkgName,
                versionName = ext.versionName,
                versionCode = ext.versionCode,
                libVersion = 1.6,
                lang = ext.animeSources.firstOrNull()?.lang,
                isNsfw = ext.nsfw,
                sources = ext.animeSources,
                iconPath = ext.iconPath,
                sha256Fingerprint = ext.sha256Fingerprint,
                hasUpdate = hasUpdate,
            )
        } else {
            Untrusted(
                name = ext.name,
                pkgName = ext.pkgName,
                versionName = ext.versionName,
                versionCode = ext.versionCode,
                libVersion = 1.6,
                signatureHash = ext.sha256Fingerprint.orEmpty(),
                lang = ext.animeSources.firstOrNull()?.lang,
                isNsfw = ext.nsfw,
            )
        }

        fun fromRemote(remote: RemoteExtensionWithRepo): Available = Available(
            name = remote.entry.name,
            pkgName = remote.entry.pkg,
            versionName = remote.entry.version,
            versionCode = remote.entry.code,
            libVersion = 1.6,
            lang = remote.entry.lang,
            isNsfw = remote.entry.nsfw != 0,
            repoUrl = remote.repo.baseUrl,
            apkUrl = remote.apkUrl,
            iconUrl = remote.iconUrl,
        )
    }
}
