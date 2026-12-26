package eu.kanade.domain.extension.anime.interactor

import eu.kanade.domain.source.service.SourcePreferences
import tachiyomi.core.common.preference.plusAssign

class TrustAnimeExtension(
    private val sourcePreferences: SourcePreferences,
) {
    fun isTrusted(pkgName: String, versionCode: Long, signatureHash: String): Boolean {
        val key = "$pkgName:$versionCode:$signatureHash"
        return key in sourcePreferences.trustedExtensions.get()
    }

    fun trust(pkgName: String, versionCode: Long, signatureHash: String) {
        val key = "$pkgName:$versionCode:$signatureHash"
        sourcePreferences.trustedExtensions += key
    }

    fun revokeAll() {
        sourcePreferences.trustedExtensions.delete()
    }
}
