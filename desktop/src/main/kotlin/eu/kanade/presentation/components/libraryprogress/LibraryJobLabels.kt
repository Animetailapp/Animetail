package eu.kanade.presentation.components.libraryprogress

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.library.LibraryJobState
import tachiyomi.i18n.MR

enum class LibraryJobKind {
    RESTORE,
    BACKUP,
    UPDATE,
    SYNC,
}

internal fun LibraryJobState.runningKinds(): List<LibraryJobKind> =
    if (isRunning) listOf(LibraryJobKind.UPDATE) else emptyList()

internal fun LibraryJobState.fractionOf(kind: LibraryJobKind): Float? = when (kind) {
    LibraryJobKind.UPDATE -> if (total > 0) (current.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
    LibraryJobKind.RESTORE, LibraryJobKind.BACKUP, LibraryJobKind.SYNC -> null
}

internal fun LibraryJobState.titleOf(kind: LibraryJobKind): StringResource = when (kind) {
    LibraryJobKind.RESTORE -> MR.strings.restoring_backup
    LibraryJobKind.BACKUP -> MR.strings.creating_backup
    LibraryJobKind.UPDATE -> MR.strings.updating_library
    LibraryJobKind.SYNC -> MR.strings.syncing_library
}

internal fun LibraryJobState.iconOf(kind: LibraryJobKind): ImageVector = when (kind) {
    LibraryJobKind.RESTORE -> Icons.Outlined.SettingsBackupRestore
    LibraryJobKind.BACKUP -> Icons.Outlined.Backup
    LibraryJobKind.UPDATE -> Icons.Outlined.Refresh
    LibraryJobKind.SYNC -> Icons.Outlined.Sync
}
