package pipi.android.ui.screen.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pipi.android.ui.common.SettingsRow

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreenContent(
        uiState = uiState,
        onNukeClick = viewModel::onNukeClick,
        onNukeDismiss = viewModel::onNukeDismiss,
        onNukeConfirm = viewModel::onNukeConfirm,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    onNukeClick: () -> Unit,
    onNukeDismiss: () -> Unit,
    onNukeConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        SettingsRow(
            title = "Username",
            subtitle = uiState.username,
        )
        SettingsRow(
            title = "Nuke app",
            subtitle = "Reset this install (mock)",
            onClick = onNukeClick,
        )
    }

    if (uiState.showNukeConfirm) {
        AlertDialog(
            onDismissRequest = onNukeDismiss,
            title = { Text("Nuke app?") },
            text = { Text("This would reset identity later. Nothing is deleted yet.") },
            confirmButton = {
                TextButton(onClick = onNukeConfirm) {
                    Text("Confirm")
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
