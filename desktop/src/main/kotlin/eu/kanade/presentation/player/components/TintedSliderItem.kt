package eu.kanade.presentation.player.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

@Composable
fun TintedSliderItem(
    label: String,
    value: Int,
    valueText: String,
    onChange: (Int) -> Unit,
    max: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    min: Int = 0,
    icon: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        icon()
        Column(modifier = Modifier.weight(0.5f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText)
        }
        TintedSlider(
            value = value.toFloat(),
            onValueChange = {
                val newValue = it.toInt()
                if (newValue != value) onChange(newValue)
            },
            modifier = Modifier.weight(1.5f),
            valueRange = min.toFloat()..max.toFloat(),
            steps = (max - min).coerceAtLeast(0),
            tint = tint,
        )
    }
}

@Composable
fun TintedSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    tint: Color = MaterialTheme.colorScheme.primaryContainer,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = generateSliderColors(tint),
        interactionSource = interactionSource,
    )
}

fun generateSliderColors(baseColor: Color): SliderColors {
    fun darken(color: Color, factor: Float): Color =
        Color(max(color.red * factor, 0f), max(color.green * factor, 0f), max(color.blue * factor, 0f), color.alpha)

    fun lighten(color: Color, factor: Float): Color = Color(
        min(color.red + (1f - color.red) * factor, 1f),
        min(color.green + (1f - color.green) * factor, 1f),
        min(color.blue + (1f - color.blue) * factor, 1f),
        color.alpha,
    )

    return SliderColors(
        thumbColor = baseColor,
        activeTrackColor = lighten(baseColor, 0.2f),
        activeTickColor = lighten(baseColor, 0.4f),
        inactiveTrackColor = darken(baseColor, 0.2f),
        inactiveTickColor = darken(baseColor, 0.4f),
        disabledThumbColor = baseColor.copy(alpha = 0.5f),
        disabledActiveTrackColor = lighten(baseColor, 0.2f).copy(alpha = 0.5f),
        disabledActiveTickColor = lighten(baseColor, 0.4f).copy(alpha = 0.5f),
        disabledInactiveTrackColor = darken(baseColor, 0.2f).copy(alpha = 0.5f),
        disabledInactiveTickColor = darken(baseColor, 0.4f).copy(alpha = 0.5f),
    )
}
