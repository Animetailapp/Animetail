package tachiyomi.presentation.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.animetail.desktop.i18n.LocalStrings
import dev.icerock.moko.resources.PluralsResource
import dev.icerock.moko.resources.StringResource

@Composable
@ReadOnlyComposable
fun stringResource(resource: StringResource): String =
    LocalStrings.current.getOrDefault(resource.key, resource.defaultValue)

@Composable
@ReadOnlyComposable
fun stringResource(resource: StringResource, vararg args: Any): String =
    LocalStrings.current.getOrDefault(resource.key, resource.defaultValue, *args)

@Composable
@ReadOnlyComposable
fun pluralStringResource(resource: PluralsResource, count: Int): String =
    LocalStrings.current.plural(resource.key, count)

@Composable
@ReadOnlyComposable
fun pluralStringResource(resource: PluralsResource, count: Int, vararg args: Any): String =
    LocalStrings.current.plural(resource.key, count, *args)
