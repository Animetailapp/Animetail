package eu.kanade.tachiyomi.ui.reader

import com.animetail.desktop.i18n.LocaleManager
import java.io.File

class SaveImageNotifier {

    fun formatSavedMessage(file: File): String {
        val s = LocaleManager.currentStrings.value
        return "${s.getOrDefault("action_save", "Save")}: ${file.name}"
    }

    fun formatErrorMessage(detail: String? = null): String {
        val s = LocaleManager.currentStrings.value
        val base = s.getOrDefault("decode_image_error", "Could not save image")
        return if (detail.isNullOrBlank()) base else "$base: $detail"
    }
}
