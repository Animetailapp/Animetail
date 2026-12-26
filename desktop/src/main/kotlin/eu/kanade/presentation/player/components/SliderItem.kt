package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

@Composable
fun SliderItem(
    label: String,
    value: Int,
    valueText: String,
    onChange: (Int) -> Unit,
    max: Int,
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
        Slider(
            value = value.toFloat(),
            onValueChange = {
                val newValue = it.toInt()
                if (newValue != value) onChange(newValue)
            },
            modifier = Modifier.weight(1.5f),
            valueRange = min.toFloat()..max.toFloat(),
            steps = (max - min).coerceAtLeast(0),
        )
    }
}

@Composable
fun SliderItem(
    label: String,
    value: Float,
    valueText: String,
    onChange: (Float) -> Unit,
    max: Float,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    min: Float = 0f,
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
        Slider(
            value = value,
            onValueChange = { if (it != value) onChange(it) },
            modifier = Modifier.weight(1.5f),
            valueRange = min..max,
            steps = steps,
        )
    }
}

@Composable
fun VerticalSliderItem(
    label: String,
    value: Int,
    valueText: String,
    onChange: (Int) -> Unit,
    max: Int,
    modifier: Modifier = Modifier,
    min: Int = 0,
    icon: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxHeight().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon()
        VerticalSlider(value = value, min = min, max = max, onValueChange = onChange, modifier = Modifier.weight(1f))
        Column {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText)
        }
    }
}

@Composable
fun VerticalSlider(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Slider(
        modifier = modifier
            .graphicsLayer {
                rotationZ = 270f
                transformOrigin = TransformOrigin(0f, 0f)
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    Constraints(
                        minWidth = constraints.minHeight,
                        maxWidth = constraints.maxHeight,
                        minHeight = constraints.minWidth,
                        maxHeight = constraints.maxWidth,
                    ),
                )
                layout(placeable.height, placeable.width) {
                    placeable.place(-placeable.width, 0)
                }
            }
            .width(180.dp)
            .height(50.dp),
        value = value.toFloat(),
        valueRange = min.toFloat()..max.toFloat(),
        onValueChange = { onValueChange(it.toInt()) },
    )
}
