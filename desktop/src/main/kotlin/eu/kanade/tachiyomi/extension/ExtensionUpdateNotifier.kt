package eu.kanade.tachiyomi.extension

import com.animetail.desktop.i18n.LocaleManager

class ExtensionUpdateNotifier {

    fun formatUpdateSummary(extensionNames: List<String>): String {
        val strings = LocaleManager.currentStrings.value
        val count = extensionNames.size
        if (count == 0) return ""
        val header = strings.getOrDefault("ext_updates_pending", "Updates available")
        val preview = extensionNames.take(5).joinToString(", ")
        return if (count > 5) {
            "$header ($count): $preview…"
        } else {
            "$header ($count): $preview"
        }
    }

    fun hasPendingUpdates(
        installedVersionByPkg: Map<String, Long>,
        availableVersionByPkg: Map<String, Long>,
    ): List<String> =
        availableVersionByPkg.mapNotNull { (pkg, remoteCode) ->
            val localCode = installedVersionByPkg[pkg] ?: return@mapNotNull null
            if (remoteCode > localCode) pkg else null
        }
}
