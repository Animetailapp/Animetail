package eu.kanade.presentation.components.libraryprogress

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.library.LibraryJobKind
import eu.kanade.tachiyomi.data.library.LibraryJobState
import tachiyomi.i18n.MR

internal fun LibraryJobState.titleOf(kind: LibraryJobKind): StringResource = when (kind) {
    LibraryJobKind.RESTORE -> if (restore?.isSync == true) MR.strings.syncing_library else MR.strings.restoring_backup
    LibraryJobKind.BACKUP -> MR.strings.creating_backup
    LibraryJobKind.UPDATE -> MR.strings.updating_library
    LibraryJobKind.SYNC -> MR.strings.syncing_library
}

internal fun LibraryJobState.iconOf(kind: LibraryJobKind): ImageVector = when (kind) {
    LibraryJobKind.RESTORE -> if (restore?.isSync == true) Icons.Outlined.Sync else Icons.Outlined.SettingsBackupRestore
    LibraryJobKind.BACKUP -> Icons.Outlined.Backup
    LibraryJobKind.UPDATE -> Icons.Outlined.Refresh
    LibraryJobKind.SYNC -> Icons.Outlined.Sync
}
