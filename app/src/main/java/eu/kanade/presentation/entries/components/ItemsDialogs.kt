package eu.kanade.presentation.entries.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.util.system.isReleaseBuildType
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Delete
import tachiyomi.domain.entries.anime.interactor.AnimeFetchInterval
import tachiyomi.domain.entries.manga.interactor.MangaFetchInterval
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.WheelTextPicker
import tachiyomi.presentation.core.components.material.AlertDialogContent
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteItemsDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    isManga: Boolean,
) {
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    val subtitle = if (isManga) MR.strings.confirm_delete_chapters else AYMR.strings.confirm_delete_episodes
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
    ) {
        AlertDialogContent(
            icon = {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Delete,
                    contentDescription = null,
                    tint = appleColors.destructive,
                )
            },
            title = {
                Text(text = stringResource(MR.strings.are_you_sure))
            },
            text = {
                Text(
                    text = stringResource(subtitle),
                    style = AppleTypography.footnote,
                )
            },
            buttons = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = {
                            haptics.reject()
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = appleColors.accent,
                        ),
                    ) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            haptics.confirm()
                            onDismissRequest()
                            onConfirm()
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = appleColors.destructive,
                        ),
                    ) {
                        Text(
                            text = stringResource(MR.strings.action_ok),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetIntervalDialog(
    interval: Int,
    nextUpdate: Instant?,
    onDismissRequest: () -> Unit,
    isManga: Boolean,
    onValueChanged: ((Int) -> Unit)? = null,
) {
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    var selectedInterval by rememberSaveable { mutableIntStateOf(if (interval < 0) -interval else 0) }

    val nextUpdateDays = remember(nextUpdate) {
        return@remember if (nextUpdate != null) {
            val now = Clock.System.now()
            now.daysUntil(nextUpdate, TimeZone.currentSystemDefault()).coerceAtLeast(0)
        } else {
            null
        }
    }

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
    ) {
        AlertDialogContent(
            title = { Text(stringResource(MR.strings.pref_library_update_smart_update)) },
            text = {
                Column {
                    if (nextUpdateDays != null) {
                        Text(
                            text = stringResource(
                                if (isManga) {
                                    MR.strings.manga_interval_expected_update
                                } else {
                                    AYMR.strings.anime_interval_expected_update
                                },
                                pluralStringResource(
                                    MR.plurals.day,
                                    count = nextUpdateDays,
                                    nextUpdateDays,
                                ),
                                pluralStringResource(
                                    MR.plurals.day,
                                    count = interval.absoluteValue,
                                    interval.absoluteValue,
                                ),
                            ),
                            style = AppleTypography.footnote.tabular(),
                        )
                    } else {
                        Text(
                            text = stringResource(
                                if (isManga) {
                                    MR.strings.manga_interval_expected_update_null
                                } else {
                                    AYMR.strings.anime_interval_expected_update_null
                                },
                            ),
                            style = AppleTypography.footnote,
                        )
                    }
                    Spacer(Modifier.height(MaterialTheme.padding.small))

                    if (onValueChanged != null && (!isReleaseBuildType)) {
                        Text(
                            text = stringResource(MR.strings.manga_interval_custom_amount),
                            style = AppleTypography.subheadline,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        BoxWithConstraints(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val size = DpSize(width = maxWidth / 2, height = 128.dp)
                            val maxInterval = if (isManga) {
                                MangaFetchInterval.MAX_INTERVAL
                            } else {
                                AnimeFetchInterval.MAX_INTERVAL
                            }
                            val items = (0..maxInterval)
                                .map {
                                    if (it == 0) {
                                        stringResource(MR.strings.label_default)
                                    } else {
                                        it.toString()
                                    }
                                }
                                .toList()
                            WheelTextPicker(
                                items = items,
                                size = size,
                                startIndex = selectedInterval,
                                onSelectionChanged = { selectedInterval = it },
                            )
                        }
                    }
                }
            },
            buttons = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = {
                            haptics.reject()
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = appleColors.accent),
                    ) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            haptics.confirm()
                            onValueChanged?.invoke(selectedInterval)
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = appleColors.accent),
                    ) {
                        Text(
                            text = stringResource(MR.strings.action_ok),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetDateDialog(
    onDismissRequest: () -> Unit,
    onConfirm: (Long) -> Unit,
    onRemove: () -> Unit,
    initialDateMillis: Long = 0,
) {
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    val timeZone = TimeZone.currentSystemDefault()
    val initialDate = remember {
        if (initialDateMillis > 0) {
            Instant.fromEpochMilliseconds(initialDateMillis).toLocalDateTime(TimeZone.UTC).date
        } else {
            Clock.System.now().toLocalDateTime(timeZone).date
        }
    }
    val years = remember { (1900..Clock.System.now().toLocalDateTime(timeZone).date.year + 1).toList() }
    val months = remember { (1..12).toList() }

    var selectedYear by rememberSaveable { mutableIntStateOf(initialDate.year) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(initialDate.monthNumber) }
    var selectedDay by rememberSaveable { mutableIntStateOf(initialDate.dayOfMonth) }

    val daysInMonth = remember(selectedYear, selectedMonth) {
        java.time.YearMonth.of(selectedYear, selectedMonth).lengthOfMonth()
    }
    val effectiveDay = selectedDay.coerceAtMost(daysInMonth)

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
    ) {
        AlertDialogContent(
            title = { Text(text = stringResource(TLMR.strings.action_set_date_title)) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val locale = Locale.getDefault()
                    val monthNames = remember(locale) {
                        months.map { java.time.Month.of(it).getDisplayName(java.time.format.TextStyle.SHORT, locale) }
                            .toList()
                    }

                    WheelTextPicker(
                        modifier = Modifier.weight(1f),
                        items = remember { years.map { it.toString() }.toList() },
                        startIndex = years.indexOf(selectedYear).coerceAtLeast(0),
                        size = DpSize(64.dp, 128.dp),
                        onSelectionChanged = { selectedYear = years[it] },
                    )
                    WheelTextPicker(
                        modifier = Modifier.weight(1f),
                        items = monthNames,
                        startIndex = (selectedMonth - 1).coerceIn(0, 11),
                        size = DpSize(64.dp, 128.dp),
                        onSelectionChanged = { selectedMonth = it + 1 },
                    )
                    WheelTextPicker(
                        modifier = Modifier.weight(1f),
                        items = remember(daysInMonth) { (1..daysInMonth).map { it.toString() }.toList() },
                        startIndex = (effectiveDay - 1).coerceAtLeast(0),
                        size = DpSize(64.dp, 128.dp),
                        onSelectionChanged = { selectedDay = it + 1 },
                    )
                }
            },
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(
                        onClick = {
                            haptics.lightImpact()
                            onRemove()
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = appleColors.destructive),
                    ) {
                        Text(text = stringResource(MR.strings.action_remove))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            haptics.reject()
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = appleColors.accent),
                    ) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            haptics.confirm()
                            val date = kotlinx.datetime.LocalDate(selectedYear, selectedMonth, effectiveDay)
                            val millis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
                            onConfirm(millis)
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = appleColors.accent),
                    ) {
                        Text(
                            text = stringResource(MR.strings.action_ok),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
        )
    }
}
