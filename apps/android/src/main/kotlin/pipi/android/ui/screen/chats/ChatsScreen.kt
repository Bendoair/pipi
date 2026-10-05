package pipi.android.ui.screen.chats

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pipi.android.ui.common.ListRow
import pipi.android.ui.common.SectionHeader

@Composable
fun ChatsScreen(
    viewModel: ChatsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ChatsScreenContent(uiState = uiState, modifier = modifier)
}

@Composable
fun ChatsScreenContent(
    uiState: ChatsUiState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item(key = "active-header") {
            SectionHeader(title = "Active")
        }
        items(items = uiState.active, key = { it.id }) { row ->
            ListRow(
                username = row.username,
                available = row.available,
                onReturnToChat = {},
            )
        }
        item(key = "logs-header") {
            SectionHeader(title = "Logs")
        }
        items(items = uiState.logs, key = { it.id }) { row ->
            ListRow(
                username = row.username,
                available = row.available,
                onSeeLogs = {},
            )
        }
    }
}
