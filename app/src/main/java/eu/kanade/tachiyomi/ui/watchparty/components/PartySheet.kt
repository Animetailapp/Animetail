package eu.kanade.tachiyomi.ui.watchparty.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import eu.kanade.presentation.components.AdaptiveSheet
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** @param isScrollable false for a content with its own list. */
@Composable
internal fun PartySheet(
    title: String,
    onDismissRequest: () -> Unit,
    subtitle: String? = null,
    isScrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    PartySheetFrame(onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isScrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(MaterialTheme.padding.large),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            SheetHeader(title, onDismissRequest, subtitle)
            content()
        }
    }
}

/** A sheet without anything of its own, for those with another heading than the one of [PartySheet]. */
@Composable
internal fun PartySheetFrame(onDismissRequest: () -> Unit, maxWidth: Dp = 460.dp, content: @Composable () -> Unit) {
    KeepItemWhileShown()
    AdaptiveSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.imePadding(),
        fitsSystemWindows = false,
        maxWidth = maxWidth,
    ) {
        KeepWindowStill()
        content()
    }
}

/**
 * What an item of a list opens goes away with it, and the list moves by itself when someone writes in the chat. So the
 * item stays for as long as this does.
 */
@Composable
internal fun KeepItemWhileShown() {
    val item = LocalPinnableContainer.current ?: return
    DisposableEffect(item) {
        val pinned = item.pin()
        onDispose { pinned.release() }
    }
}

/** The window of a dialog moves by itself for the keyboard, on top of the space its content already leaves for it. */
@Composable
private fun KeepWindowStill() {
    // Older versions only tell the size of the keyboard to the windows that resize for it.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    SideEffect { window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING) }
}

@Composable
internal fun PartyTextField(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        trailingIcon = trailingIcon,
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun PasswordField(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: String = stringResource(TLMR.strings.watch_party_show_password),
    error: String? = null,
    onDone: () -> Unit = {},
) {
    var isVisible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailingIcon = {
            IconButton(onClick = { isVisible = !isVisible }) {
                Icon(
                    imageVector = if (isVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = showLabel,
                )
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun SwitchRow(
    title: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
    summary: String? = null,
    isEnabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isEnabled) 1f else .5f)
            .toggleable(isChecked, enabled = isEnabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (summary != null) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = isChecked, onCheckedChange = null, enabled = isEnabled)
    }
}

internal const val MAX_NAME_LENGTH = 40
