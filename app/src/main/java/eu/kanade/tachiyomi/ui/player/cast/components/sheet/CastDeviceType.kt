package eu.kanade.tachiyomi.ui.player.cast.components.sheet

import androidx.compose.runtime.Composable
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

private val fireTvModel = Regex("^AFT[A-Z0-9]+$", RegexOption.IGNORE_CASE)

@Composable
internal fun castDeviceType(name: String, model: String?, manufacturer: String? = null, dlna: Boolean = false): String {
    val protocol =
        stringResource(if (dlna) TLMR.strings.cast_device_type_dlna else TLMR.strings.cast_device_type_google_cast)
    return when {
        name.contains("Fire TV", ignoreCase = true) ||
            model?.contains("Fire TV", ignoreCase = true) == true ||
            (model != null && fireTvModel.matches(model)) ->
            stringResource(TLMR.strings.cast_device_type_fire_tv, protocol)

        manufacturer?.contains("Samsung", ignoreCase = true) == true ->
            stringResource(TLMR.strings.cast_device_type_samsung, protocol)

        else -> protocol
    }
}
