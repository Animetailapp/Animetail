package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.UserNameSheet
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** What this is for, and the two things there are to do. */
@Composable
internal fun LobbyHero(
    userName: String,
    onRename: (String) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val glow = colors.onPrimary.copy(alpha = GLOW_ALPHA)
    var isEditingName by rememberSaveable { mutableStateOf(false) }
    CompositionLocalProvider(LocalContentColor provides colors.onPrimary) {
        Column(
            modifier = modifier
                .clip(CardShape)
                .background(Brush.linearGradient(listOf(colors.primary, colors.tertiary)))
                .drawBehind { drawGlow(glow) }
                .padding(MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
            ) {
                Column(Modifier.weight(1f)) {
                    Greeting(userName, onClick = { isEditingName = true })
                    Text(
                        text = stringResource(TLMR.strings.watch_party_hero_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(TLMR.strings.watch_party_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalContentColor.current.copy(alpha = SECONDARY_TEXT_ALPHA),
                    )
                }
                WatchingAvatar(userName)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                HeroButton(
                    icon = Icons.Outlined.Add,
                    text = TLMR.strings.watch_party_create,
                    container = colors.onPrimary,
                    content = colors.primary,
                    onClick = onCreate,
                    modifier = Modifier.weight(1f),
                )
                HeroButton(
                    icon = Icons.AutoMirrored.Outlined.Login,
                    text = TLMR.strings.watch_party_join,
                    container = colors.onPrimary.copy(alpha = SOFT_BUTTON_ALPHA),
                    content = colors.onPrimary,
                    onClick = onJoin,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    if (isEditingName) {
        UserNameSheet(
            name = userName,
            onDismiss = { isEditingName = false },
            onSave = {
                isEditingName = false
                onRename(it)
            },
        )
    }
}

private fun DrawScope.drawGlow(color: Color) {
    val center = Offset(size.width, 0f)
    val radius = size.height * GLOW_REACH
    drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), center, radius), radius, center)
}

/** How the others see this user, who can change it right here. */
@Composable
private fun Greeting(userName: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(
                onClickLabel = stringResource(TLMR.strings.watch_party_your_name),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = MaterialTheme.padding.extraSmall)
            .padding(end = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(TLMR.strings.watch_party_hello, userName),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Icon(Icons.Outlined.Edit, contentDescription = null, Modifier.size(14.dp))
    }
}

/** This user, with the mark of something playing. */
@Composable
private fun WatchingAvatar(userName: String) {
    val color = LocalContentColor.current
    Box {
        ParticipantAvatar(userName, Modifier.border(2.dp, color, CircleShape), size = 52.dp)
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 4.dp, y = 2.dp)
                .background(color, CircleShape)
                .padding(3.dp)
                .size(16.dp),
        )
    }
}

@Composable
private fun HeroButton(
    icon: ImageVector,
    text: StringResource,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        modifier = modifier,
    ) {
        Icon(icon, contentDescription = null, Modifier.size(20.dp))
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            modifier = Modifier.padding(
                start = ButtonDefaults.IconSpacing,
            ).padding(vertical = MaterialTheme.padding.extraSmall),
        )
    }
}

private const val SECONDARY_TEXT_ALPHA = .85f
private const val SOFT_BUTTON_ALPHA = .18f
private const val GLOW_ALPHA = .22f
private const val GLOW_REACH = 1.2f
