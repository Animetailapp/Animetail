package eu.kanade.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.connections.ConnectionsService
import tachiyomi.presentation.core.util.clickableNoIndication

@Composable
fun ConnectionsLogoIcon(
    serviceName: String,
    logoColor: Color,
    modifier: Modifier = Modifier,
    painter: Painter? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier = if (onClick != null) {
        modifier.clickableNoIndication(onClick = onClick)
    } else {
        modifier
    }
    val contentTint = if (logoColor.luminance() > 0.5f) Color.Black else Color.White

    Box(
        modifier = clickableModifier
            .size(48.dp)
            .background(color = logoColor, shape = MaterialTheme.shapes.medium)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            painter != null -> Image(
                painter = painter,
                contentDescription = serviceName,
            )

            icon != null -> Icon(
                imageVector = icon,
                contentDescription = serviceName,
                tint = contentTint,
                modifier = Modifier.size(28.dp),
            )

            else -> Text(
                text = serviceName.trim().take(2).uppercase(),
                color = contentTint,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun ConnectionsLogoIcon(
    service: ConnectionsService,
    modifier: Modifier = Modifier,
    serviceName: String = "Connection",
    painter: Painter? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    ConnectionsLogoIcon(
        serviceName = serviceName,
        logoColor = Color(service.getLogoColor()),
        modifier = modifier,
        painter = painter,
        icon = icon,
        onClick = onClick,
    )
}
