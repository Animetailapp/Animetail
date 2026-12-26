package tachiyomi.core.common.i18n

import android.content.Context
import com.animetail.desktop.i18n.LocaleManager
import dev.icerock.moko.resources.PluralsResource
import dev.icerock.moko.resources.StringResource

fun Context.stringResource(resource: StringResource): String =
    LocaleManager.currentStrings.value.getOrDefault(resource.key, resource.defaultValue)

fun Context.stringResource(resource: StringResource, vararg args: Any): String =
    LocaleManager.currentStrings.value.getOrDefault(resource.key, resource.defaultValue, *args)

fun Context.pluralStringResource(resource: PluralsResource, count: Int): String =
    LocaleManager.currentStrings.value.plural(resource.key, count)

fun Context.pluralStringResource(resource: PluralsResource, count: Int, vararg args: Any): String =
    LocaleManager.currentStrings.value.plural(resource.key, count, *args)
