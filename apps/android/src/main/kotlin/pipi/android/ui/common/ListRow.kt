package pipi.android.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pipi.android.ui.theme.PipiPrimary
import pipi.android.ui.theme.PipiTertiary

private val RowSurface = Color(0xFF0A0A0A)
private val RowBorder = Color(0xFF1F2937)
private val AvailableGreen = Color(0xFF22C55E)
private val UnavailableRed = Color(0xFFEF4444)
private val RowShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ListRow(
    username: String,
    available: Boolean,
    modifier: Modifier = Modifier,
    onAddUser: (() -> Unit)? = null,
    onMessageUser: (() -> Unit)? = null,
    onSeeLogs: (() -> Unit)? = null,
    onRemoveFriend: (() -> Unit)? = null,
) {
    val accent = if (available) PipiTertiary else PipiPrimary
    val gem = MaterialShapes.Gem.toShape()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .height(68.dp)
            .clip(RowShape)
            .background(RowSurface)
            .border(width = 1.dp, color = RowBorder, shape = RowShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(3.dp)
                .background(accent),
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111827)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(gem)
                        .background(if (available) AvailableGreen else UnavailableRed),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "@$username",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (available) "Online" else "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (available) AvailableGreen else Color(0xFF94A3B8),
                )
            }
        }

        Row(
            modifier = Modifier.padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (onAddUser != null) {
                RowIconAction(
                    icon = Icons.Filled.PersonAdd,
                    contentDescription = "Add friend",
                    tint = PipiPrimary,
                    onClick = onAddUser,
                )
            }
            if (onMessageUser != null) {
                RowIconAction(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = "Start conversation",
                    tint = PipiTertiary,
                    onClick = onMessageUser,
                )
            }
            if (onSeeLogs != null) {
                RowIconAction(
                    icon = Icons.Filled.History,
                    contentDescription = "See logs",
                    tint = PipiPrimary,
                    onClick = onSeeLogs,
                )
            }
            if (onRemoveFriend != null) {
                RowIconAction(
                    icon = Icons.Filled.PersonRemove,
                    contentDescription = "Remove friend",
                    tint = UnavailableRed,
                    onClick = onRemoveFriend,
                )
            }
        }
    }
}

@Composable
private fun RowIconAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}
