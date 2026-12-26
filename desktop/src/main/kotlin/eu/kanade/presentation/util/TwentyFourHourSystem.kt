package eu.kanade.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.animetail.desktop.i18n.LocaleManager
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun rememberIs24HourSystem(): Boolean {
    val pref = LocaleManager.preferredTimeFormat
    return remember(pref, Locale.getDefault()) {
        when (pref) {
            "24h" -> true
            "12h" -> false
            else -> detectLocaleUses24Hour(Locale.getDefault())
        }
    }
}

private fun detectLocaleUses24Hour(locale: Locale): Boolean = runCatching {
    val pattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(
        null,
        FormatStyle.SHORT,
        IsoChronology.INSTANCE,
        locale,
    )
    pattern.contains('H') || pattern.contains('k')
}.getOrDefault(true)
