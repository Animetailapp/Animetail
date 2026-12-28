package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref

private val LockAfterValues = listOf(0, 1, 2, 5, 10, -1)

/**
 * 1:1 Android `SettingsSecurityScreen` on `PreferenceScreen`.
 */
@Composable
internal fun SecuritySettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val strings = LocalStrings.current
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }

    val lockEntries = mapOf(
        0 to stringRes("lock_always", "Always"),
        1 to "1 min",
        2 to "2 min",
        5 to "5 min",
        10 to "10 min",
        -1 to stringRes("lock_never", "Never"),
    )
    val orderedLockEntries = LockAfterValues.associateWith { lockEntries[it] ?: it.toString() }

    val items = listOf(
        rememberSwitchPref(
            key = "lock_with_biometrics",
            checked = settings.appLockEnabled,
            title = stringRes("lock_with_biometrics", "Require unlock"),
            onSet = { enable ->
                if (enable) showSetPinDialog = true else showDisablePinDialog = true
            },
        ),
        Preference.PreferenceItem.ListPreference(
            value = settings.appLockTimeoutMinutes,
            entries = orderedLockEntries,
            title = stringRes("lock_when_idle", "Lock when idle"),
            enabled = settings.appLockEnabled,
            onValueChanged = { minutes ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(appLockTimeoutMinutes = minutes))
                }
                true
            },
        ),
        rememberSwitchPref(
            key = "hide_notification_content",
            checked = settings.hideNotificationContent,
            title = stringRes("hide_notification_content", "Hide notification content"),
            onSet = { enabled ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(hideNotificationContent = enabled))
                }
            },
        ),
        Preference.PreferenceItem.InfoPreference(
            stringRes(
                "secure_screen_summary",
                "Secure screen hides app contents when switching apps and block screenshots",
            ),
        ),
    )

    PreferenceScreen(
        items = items,
    )

    if (showSetPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text(stringRes("confirm_lock_change", "Set PIN")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            pin = it
                            error = null
                        },
                        label = { Text(stringRes("password", "PIN / password")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = {
                            confirm = it
                            error = null
                        },
                        label = { Text(stringRes("action_ok", "Confirm PIN")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = error != null,
                        supportingText = error?.let { msg -> { Text(msg) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pin.length < 4 -> error = "Min 4 characters"
                            pin != confirm -> error = "Mismatch"
                            else -> {
                                appState.setAppLockPin(pin)
                                showSetPinDialog = false
                                appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                            }
                        }
                    },
                ) { Text(stringRes("action_save", "Save")) }
            },
        )
    }

    if (showDisablePinDialog) {
        var pin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDisablePinDialog = false },
            title = { Text(stringRes("confirm_lock_change", "Disable lock")) },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        error = false
                    },
                    label = { Text(stringRes("password", "Current PIN")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = error,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { showDisablePinDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (DesktopAppState.hashPin(pin) == settings.appLockPinHash) {
                            appState.setAppLockPin("")
                            showDisablePinDialog = false
                            appState.showMessage(strings.getOrDefault("off", "Disabled"))
                        } else {
                            error = true
                        }
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }
}
