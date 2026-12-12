package eu.kanade.tachiyomi.ui.player.cast.components.volume

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

/**
 * The TV's volume in a sheet: mute, a slider with 1 % buttons at its sides that repeat while
 * held, 10 % jumps and quick levels.
 * The level changes on screen right away and reaches the TV once the user pauses, since TVs apply
 * each change slowly and a held button makes many of them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CastVolumeSheet(
    deviceName: String,
    volume: Float,
    muted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onMuteChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var level by remember { mutableFloatStateOf(volume) }
    // Where the finger is while dragging; the level only changes, and is sent, when it lifts.
    var dragLevel by remember { mutableStateOf<Float?>(null) }
    var pendingLevel by remember { mutableStateOf<Float?>(null) }
    var lastLocalChangeMs by remember { mutableLongStateOf(0L) }

    // The TV's remote can change it too; that wins unless the user is changing it here.
    LaunchedEffect(volume) {
        if (System.currentTimeMillis() - lastLocalChangeMs > ADOPT_REMOTE_AFTER_MS) level = volume
    }
    LaunchedEffect(pendingLevel) {
        val target = pendingLevel ?: return@LaunchedEffect
        delay(SEND_DELAY_MS)
        onVolumeChange(target)
        pendingLevel = null
    }

    fun changeLevel(target: Float) {
        level = target.coerceIn(0f, 1f)
        pendingLevel = level
        lastLocalChangeMs = System.currentTimeMillis()
        if (muted && level > 0f) onMuteChange(false)
    }

    fun stepBy(percent: Int) = changeLevel(((level * 100).roundToInt() + percent) / 100f)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VolumeHeader(deviceName = deviceName, modifier = Modifier.weight(1f))
                FilledIconToggleButton(
                    checked = muted,
                    onCheckedChange = onMuteChange,
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(
                        imageVector = volumeIcon(level, muted),
                        contentDescription = stringResource(
                            if (muted) TLMR.strings.cast_unmute else TLMR.strings.cast_mute,
                        ),
                    )
                }
            }
            Column(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val levelStyle = MaterialTheme.typography.displayMedium
                // The word is much wider than a percentage: a smaller font in a box of the same
                // height keeps the sheet from jumping when muting.
                Box(
                    modifier = Modifier.height(with(LocalDensity.current) { levelStyle.lineHeight.toDp() }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (muted) {
                            stringResource(TLMR.strings.cast_muted)
                        } else {
                            "${((dragLevel ?: level) * 100).roundToInt()}%"
                        },
                        style = if (muted) MaterialTheme.typography.headlineMedium else levelStyle,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                // Muting only silences the TV; its level stays, and unmuting returns to it.
                if (muted) {
                    Text(
                        text = stringResource(TLMR.strings.cast_muted_level, (level * 100).roundToInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VolumeStepButton(
                    icon = Icons.Default.Remove,
                    description = stringResource(TLMR.strings.cast_volume_down),
                    onStep = { stepBy(-1) },
                )
                VolumeSlider(
                    level = dragLevel ?: level,
                    muted = muted,
                    onLevelChange = { dragLevel = it },
                    onChangeFinished = {
                        dragLevel?.let(::changeLevel)
                        dragLevel = null
                    },
                    modifier = Modifier.weight(1f),
                )
                VolumeStepButton(
                    icon = Icons.Default.Add,
                    description = stringResource(TLMR.strings.cast_volume_up),
                    onStep = { stepBy(1) },
                )
            }
            Text(
                text = stringResource(TLMR.strings.cast_volume_hold_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                AssistChip(onClick = { stepBy(-JUMP) }, label = { Text("−$JUMP%") })
                QUICK_LEVELS.forEach { preset ->
                    FilterChip(
                        selected = !muted && (level * 100).roundToInt() == preset,
                        onClick = { changeLevel(preset / 100f) },
                        label = { Text("$preset%") },
                    )
                }
                AssistChip(onClick = { stepBy(JUMP) }, label = { Text("+$JUMP%") })
            }
        }
    }
}

@Composable
private fun VolumeHeader(deviceName: String, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(TLMR.strings.cast_tv_volume), style = MaterialTheme.typography.titleLarge)
        if (deviceName.isNotEmpty()) {
            Text(
                deviceName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val SEND_DELAY_MS = 250L
private const val ADOPT_REMOTE_AFTER_MS = 1_500L
private const val JUMP = 10
private val QUICK_LEVELS = listOf(50, 100)
