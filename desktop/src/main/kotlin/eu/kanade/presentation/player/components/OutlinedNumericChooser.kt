package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

@Composable
fun OutlinedNumericChooser(
    value: Int,
    onChange: (Int) -> Unit,
    max: Int,
    step: Int,
    modifier: Modifier = Modifier,
    min: Int = 0,
    suffix: (@Composable () -> Unit)? = null,
    label: (@Composable () -> Unit)? = null,
) {
    require(max > min) { "min can't be larger than max ($min > $max)" }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RepeatingIconButton(onClick = { onChange(value - step) }) {
            Icon(Icons.Filled.RemoveCircle, null)
        }
        var valueString by remember { mutableStateOf("$value") }
        LaunchedEffect(value) {
            if (valueString.isBlank() && value == 0) return@LaunchedEffect
            valueString = value.toString()
        }
        OutlinedTextField(
            label = label,
            value = valueString,
            onValueChange = { newValue ->
                if (newValue.isBlank()) {
                    valueString = newValue
                    onChange(0)
                } else {
                    runCatching {
                        val intValue = if (newValue.trimStart() == "-") 0 else newValue.toInt()
                        onChange(intValue)
                        valueString = newValue
                    }
                }
            },
            isError = value > max || value < min,
            supportingText = {
                if (value > max) Text(stringRes("numeric_chooser_value_too_big", "Value too big"))
                if (value < min) Text(stringRes("numeric_chooser_value_too_small", "Value too small"))
            },
            suffix = suffix,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        RepeatingIconButton(onClick = { onChange(value + step) }) {
            Icon(Icons.Filled.AddCircle, null)
        }
    }
}

@Composable
fun OutlinedNumericChooser(
    value: Float,
    onChange: (Float) -> Unit,
    max: Float,
    step: Float,
    modifier: Modifier = Modifier,
    min: Float = 0f,
    suffix: (@Composable () -> Unit)? = null,
    label: (@Composable () -> Unit)? = null,
) {
    require(max > min) { "min can't be larger than max ($min > $max)" }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RepeatingIconButton(onClick = { onChange(value - step) }) {
            Icon(Icons.Filled.RemoveCircle, null)
        }
        var valueString by remember { mutableStateOf("$value") }
        LaunchedEffect(value) {
            if (valueString.isBlank() && value == 0f) return@LaunchedEffect
            valueString = value.toString().dropLastWhile { it == '0' }.dropLastWhile { it == '.' }
        }
        OutlinedTextField(
            value = valueString,
            label = label,
            onValueChange = { newValue ->
                if (newValue.isBlank()) {
                    valueString = newValue
                    onChange(0f)
                } else if (!newValue.startsWith('.')) {
                    runCatching {
                        val floatValue = if (newValue.trimStart() == "-") 0f else newValue.toFloat()
                        onChange(floatValue)
                        valueString = newValue
                    }
                }
            },
            isError = value > max || value < min,
            supportingText = {
                if (value > max) Text(stringRes("numeric_chooser_value_too_big", "Value too big"))
                if (value < min) Text(stringRes("numeric_chooser_value_too_small", "Value too small"))
            },
            modifier = Modifier.weight(1f),
            maxLines = 1,
            suffix = suffix,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        RepeatingIconButton(onClick = { onChange(value + step) }) {
            Icon(Icons.Filled.AddCircle, null)
        }
    }
}
