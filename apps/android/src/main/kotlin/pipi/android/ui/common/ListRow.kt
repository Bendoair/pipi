package pipi.android.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AvailableGreen = Color(0xFF22C55E)
private val UnavailableRed = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ListRow(
    username: String,
    available: Boolean,
    modifier: Modifier = Modifier,
    onAddUser: (() -> Unit)? = null,
    onMessageUser: (() -> Unit)? = null,
    onSeeLogs: (() -> Unit)? = null,
    onReturnToChat: (() -> Unit)? = null,
) {
    val clamShell = flatClamShellShape(sideTipWidth = 12.dp)
    val gem = MaterialShapes.Gem.toShape()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(64.dp)
            .clip(clamShell)
            .background(MaterialTheme.colorScheme.secondary)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = clamShell,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(gem)
                    .background(if (available) AvailableGreen else UnavailableRed),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "@$username",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSecondary,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onAddUser != null) {
                IconButton(onClick = onAddUser) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = "Add user",
                        tint = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
            if (onMessageUser != null) {
                IconButton(onClick = onMessageUser) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Start conversation",
                        tint = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
            if (onSeeLogs != null) {
                IconButton(onClick = onSeeLogs) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = "See logs",
                        tint = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
            if (onReturnToChat != null) {
                IconButton(onClick = onReturnToChat) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "Return to chat",
                        tint = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
        }
    }
}
