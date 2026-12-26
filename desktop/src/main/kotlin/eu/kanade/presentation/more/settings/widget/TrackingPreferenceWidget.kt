package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

@Composable
fun TrackingPreferenceWidget(
    modifier: Modifier = Modifier,
    trackerName: String,
    displayUsername: String,
    isLoggedIn: Boolean,
    isRefreshing: Boolean,
    isEnhanced: Boolean = false,
    highlighted: Boolean = false,
    logo: @Composable () -> Unit,
    onRefresh: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Box(modifier = Modifier.highlightBackground(highlighted)) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = PrefsHorizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clickable(
                        enabled = onClick != null,
                        onClick = { onClick?.invoke() },
                    )
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                logo()
                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = trackerName,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        maxLines = 1,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = TitleFontSize,
                        fontWeight = FontWeight.Medium,
                    )
                    if (isLoggedIn && displayUsername.isNotBlank()) {
                        Text(
                            text = displayUsername,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            maxLines = 1,
                            style = MaterialTheme.typography.bodyMedium,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (isLoggedIn) {
                if (!isEnhanced && onRefresh != null) {
                    IconButton(
                        enabled = !isRefreshing,
                        onClick = onRefresh,
                    ) {
                        if (!isRefreshing) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(32.dp),
                                contentDescription = stringRes("refresh_tracker_profile", "Refresh profile"),
                            )
                        } else {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Done,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(32.dp),
                    tint = Color(0xFF4CAF50),
                    contentDescription = stringRes("login_success", "Logged in"),
                )
            }
        }
    }
}
