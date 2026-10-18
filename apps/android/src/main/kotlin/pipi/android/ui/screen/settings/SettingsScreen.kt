package pipi.android.ui.screen.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pipi.android.ui.common.PipiOutlinedTextField
import pipi.android.ui.common.SectionHeader
import pipi.android.ui.theme.PipiPrimary
import pipi.android.ui.theme.PipiSecondary
import pipi.android.ui.theme.PipiTertiary
import pipi.shared.discovery.PeerVisibility

private val DangerRed = Color(0xFFEF4444)
private val FieldShape = RoundedCornerShape(12.dp)
private val SegmentShape = RoundedCornerShape(10.dp)
private val AutoValueGrey = Color(0xFF94A3B8)
private val OkGreen = Color(0xFF22C55E)

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    SettingsScreenContent(
        uiState = uiState,
        onUsernameChange = viewModel::onUsernameChange,
        onServerIpChange = viewModel::onServerIpChange,
        onServerPortChange = viewModel::onServerPortChange,
        onClientIpChange = viewModel::onClientIpChange,
        onPortChange = viewModel::onPortChange,
        onVisibilityChange = viewModel::onVisibilityChange,
        onConnectionRefresh = viewModel::onConnectionRefresh,
        onCopyHash = {
            copyToClipboard(context, uiState.shareToken)
            Toast.makeText(context, "Copied share token", Toast.LENGTH_SHORT).show()
        },
        onNukeClick = viewModel::onNukeClick,
        onNukeDismiss = viewModel::onNukeDismiss,
        onNukeConfirm = viewModel::onNukeConfirm,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    onUsernameChange: (String) -> Unit,
    onServerIpChange: (String) -> Unit,
    onServerPortChange: (String) -> Unit,
    onClientIpChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onVisibilityChange: (PeerVisibility) -> Unit,
    onConnectionRefresh: () -> Unit,
    onCopyHash: () -> Unit,
    onNukeClick: () -> Unit,
    onNukeDismiss: () -> Unit,
    onNukeConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { focusManager.clearFocus() }
            }
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        SectionHeader(title = "User")
        PipiOutlinedTextField(
            value = uiState.username,
            onValueChange = onUsernameChange,
            label = "Username",
            onDone = { focusManager.clearFocus() },
        )
        PublicKeyHashRow(
            hashShort = uiState.publicKeyHashShort,
            onCopy = onCopyHash,
        )
        Spacer(modifier = Modifier.height(12.dp))
        VisibilitySegmentedControl(
            visibility = uiState.visibility,
            onVisibilityChange = onVisibilityChange,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(16.dp))
        SectionHeader(
            title = "Connection",
            action = {
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onConnectionRefresh()
                    },
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = PipiTertiary,
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = "Refresh",
                        color = PipiTertiary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
        )
        ConnectionStatusBanner(
            online = uiState.connectionOnline,
            connecting = uiState.connectionConnecting,
            error = uiState.connectionError,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        PipiOutlinedTextField(
            value = uiState.preferredServerIp,
            onValueChange = onServerIpChange,
            label = "Preferred server IP",
            placeholder = uiState.resolvedServerIp,
            onDone = { focusManager.clearFocus() },
        )
        PipiOutlinedTextField(
            value = uiState.preferredServerPort,
            onValueChange = onServerPortChange,
            label = "Server port",
            placeholder = uiState.resolvedServerPort,
            onDone = { focusManager.clearFocus() },
        )
        PipiOutlinedTextField(
            value = uiState.preferredClientIp,
            onValueChange = onClientIpChange,
            label = "Advertised client IP",
            placeholder = uiState.resolvedClientIp,
            onDone = { focusManager.clearFocus() },
        )
        PipiOutlinedTextField(
            value = uiState.preferredPort,
            onValueChange = onPortChange,
            label = "Port",
            placeholder = uiState.resolvedPort,
            onDone = { focusManager.clearFocus() },
        )

        Spacer(modifier = Modifier.height(24.dp))
        SectionHeader(title = "Danger Zone")
        Text(
            text = "Deletes device identity, settings, and friends, then closes the app.",
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onNukeClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DangerRed,
                contentColor = Color.White,
            ),
        ) {
            Text(
                text = "NUKE APP",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    if (uiState.showNukeConfirm) {
        AlertDialog(
            onDismissRequest = onNukeDismiss,
            containerColor = Color(0xFF111111),
            title = {
                Text(
                    text = "Nuke app?",
                    color = DangerRed,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "This permanently deletes your device identity from Keystore, clears settings and friends, and closes the app. A new identity is created on next launch.",
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            confirmButton = {
                TextButton(onClick = onNukeConfirm) {
                    Text("Nuke", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onNukeDismiss) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ConnectionStatusBanner(
    online: Boolean,
    connecting: Boolean,
    error: String?,
    modifier: Modifier = Modifier,
) {
    val (text, color) = when {
        connecting -> "Connecting to discovery server…" to PipiTertiary
        online -> "Connected to discovery server" to OkGreen
        error != null -> error to DangerRed
        else -> "Not connected" to AutoValueGrey
    }
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        color = color,
    )
}

@Composable
private fun PublicKeyHashRow(
    hashShort: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(FieldShape)
            .border(1.dp, PipiSecondary, FieldShape)
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Public key hash",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "SHA-256 · $hashShort",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                color = PipiPrimary,
            )
        }
        IconButton(onClick = onCopy) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = "Copy share token",
                tint = PipiTertiary,
            )
        }
    }
}

@Composable
private fun VisibilitySegmentedControl(
    visibility: PeerVisibility,
    onVisibilityChange: (PeerVisibility) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SegmentShape)
            .background(PipiSecondary.copy(alpha = 0.45f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        VisibilitySegment(
            label = "Private",
            selected = visibility == PeerVisibility.PRIVATE,
            selectedColor = PipiSecondary,
            onClick = { onVisibilityChange(PeerVisibility.PRIVATE) },
            modifier = Modifier.weight(1f),
        )
        VisibilitySegment(
            label = "Discoverable",
            selected = visibility == PeerVisibility.DISCOVERABLE,
            selectedColor = PipiTertiary,
            onClick = { onVisibilityChange(PeerVisibility.DISCOVERABLE) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun VisibilitySegment(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) selectedColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("pipi share token", text))
}
