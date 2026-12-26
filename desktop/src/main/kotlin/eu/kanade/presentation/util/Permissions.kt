package eu.kanade.presentation.util

import androidx.compose.runtime.Composable

/**
 * Desktop JVM loads `.apk` extensions directly via `dex2jar` without requiring Android's
 * `REQUEST_INSTALL_PACKAGES` runtime permission.
 */
@Composable
fun rememberRequestPackageInstallsPermissionState(
    @Suppress("UNUSED_PARAMETER") initialValue: Boolean = true,
): Boolean = true
