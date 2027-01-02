package eu.kanade.tachiyomi.ui.watchparty.lobby

import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService
import com.google.zxing.client.android.Intents
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import eu.kanade.tachiyomi.data.watchparty.connection.InvitationLink
import eu.kanade.tachiyomi.data.watchparty.connection.OnlineAccess
import eu.kanade.tachiyomi.data.watchparty.connection.Relay
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.ui.watchparty.components.CollapsibleSection
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.PartyTextField
import eu.kanade.tachiyomi.ui.watchparty.components.PasswordField
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** The ways of joining with what the host shared. */
@Composable
internal fun InvitationSheet(onDismiss: () -> Unit, onInvitation: (RoomInvitation) -> Unit) {
    val context = LocalContext.current
    val invalid = stringResource(TLMR.strings.watch_party_invalid_code)
    val nothingCopied = stringResource(TLMR.strings.watch_party_nothing_copied)
    val noCamera = stringResource(TLMR.strings.watch_party_no_camera)
    val scanPrompt = stringResource(TLMR.strings.watch_party_scan_prompt)

    val scanner = rememberLauncherForActivityResult(ScanContract()) { scanned ->
        val text = scanned.contents
        if (text != null) {
            InvitationLink.find(text)?.let(onInvitation) ?: context.toast(invalid)
        } else if (scanned.originalIntent?.hasExtra(Intents.Scan.MISSING_CAMERA_PERMISSION) == true) {
            context.toast(noCamera)
        }
    }

    PartySheet(
        title = stringResource(TLMR.strings.watch_party_join),
        subtitle = stringResource(TLMR.strings.watch_party_join_help),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
            Button(
                onClick = {
                    scanner.launch(
                        ScanOptions()
                            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            .setPrompt(scanPrompt)
                            .setBeepEnabled(false)
                            .setOrientationLocked(false),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Text(
                    text = stringResource(TLMR.strings.watch_party_scan),
                    modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                )
            }
            FilledTonalButton(
                onClick = {
                    val copied = context.getSystemService<ClipboardManager>()?.primaryClip?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                    InvitationLink.find(copied)?.let(onInvitation) ?: context.toast(nothingCopied)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.ContentPaste, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Text(
                    text = stringResource(TLMR.strings.watch_party_paste),
                    modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                )
            }
        }
        WrittenInvitation(onInvitation)
    }
}

@Composable
private fun WrittenInvitation(onInvitation: (RoomInvitation) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var isInvalid by rememberSaveable { mutableStateOf(false) }
    CollapsibleSection(
        title = stringResource(TLMR.strings.watch_party_write_invitation),
        summary = stringResource(TLMR.strings.watch_party_write_invitation_summary),
        icon = Icons.Outlined.Keyboard,
        color = MaterialTheme.colorScheme.surface,
    ) {
        PartyTextField(
            value = text,
            label = stringResource(TLMR.strings.watch_party_invitation),
            onChange = {
                text = it
                isInvalid = false
            },
            error = stringResource(TLMR.strings.watch_party_invalid_code).takeIf { isInvalid },
        )
        Button(
            onClick = { InvitationLink.find(text)?.let(onInvitation) ?: run { isInvalid = true } },
            enabled = text.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(TLMR.strings.watch_party_enter_room)) }
    }
}

/** Asks before entering, as invitations can also come from a link anyone could have made. */
@Composable
internal fun JoinRoomSheet(
    invitation: RoomInvitation,
    userName: String,
    onDismiss: () -> Unit,
    onJoin: (password: String) -> Unit,
    closesOwnRoom: Boolean = false,
) {
    var password by remember { mutableStateOf("") }
    PartySheet(
        title = invitation.name,
        subtitle = stringResource(TLMR.strings.watch_party_join_as, userName),
        onDismissRequest = onDismiss,
    ) {
        invitation.online?.let {
            Text(
                text = it.explanation(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (closesOwnRoom) {
            Text(
                text = stringResource(TLMR.strings.watch_party_join_closes_room),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (invitation.needsPassword) {
            PasswordField(
                value = password,
                label = stringResource(TLMR.strings.watch_party_password),
                onChange = { password = it },
                onDone = { if (password.isNotEmpty()) onJoin(password) },
            )
        }
        Button(
            onClick = { onJoin(password) },
            enabled = !invitation.needsPassword || password.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(TLMR.strings.watch_party_enter_room)) }
    }
}

/** Says when it's the server of somebody else, as whoever joins may not want to go through it, but not its address. */
@Composable
private fun OnlineAccess.explanation(): String = stringResource(
    when {
        key == null -> TLMR.strings.watch_party_joins_through_server
        servers.any { it is Relay.Own } -> TLMR.strings.watch_party_through_own_server
        servers.isNotEmpty() -> TLMR.strings.watch_party_joins_online
        else -> TLMR.strings.watch_party_joins_directly
    },
)
