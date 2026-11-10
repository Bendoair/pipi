package pipi.android.ui.screen.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pipi.android.ui.common.ListRow
import pipi.android.ui.common.PipiOutlinedTextField
import pipi.android.ui.common.SearchField
import pipi.android.ui.common.SectionHeader
import pipi.android.ui.common.formatDirectAddPreview

@Composable
fun FriendsScreen(
    viewModel: FriendsViewModel,
    onMessageUser: (String) -> Unit,
    onSeeLogs: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FriendsScreenContent(
        uiState = uiState,
        onSelectTab = viewModel::selectTab,
        onFriendsQueryChange = viewModel::onFriendsQueryChange,
        onDiscoverQueryChange = viewModel::onDiscoverQueryChange,
        onDirectAddTokenChange = viewModel::onDirectAddTokenChange,
        onDirectAddConfirm = viewModel::onDirectAddConfirm,
        onMessageUser = onMessageUser,
        onAddUser = viewModel::onAddUser,
        onSeeLogs = onSeeLogs,
        onRemoveFriend = viewModel::onRemoveFriend,
        modifier = modifier,
    )
}

@Composable
fun FriendsScreenContent(
    uiState: FriendsUiState,
    onSelectTab: (FriendsTab) -> Unit,
    onFriendsQueryChange: (String) -> Unit,
    onDiscoverQueryChange: (String) -> Unit,
    onDirectAddTokenChange: (String) -> Unit,
    onDirectAddConfirm: () -> Unit,
    onMessageUser: (String) -> Unit,
    onAddUser: (String) -> Unit,
    onSeeLogs: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
            FriendsTab.entries.forEach { tab ->
                Tab(
                    selected = uiState.selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.name) },
                )
            }
        }

        when (uiState.selectedTab) {
            FriendsTab.Friends -> {
                val online = uiState.friends.filter { it.available }
                val offline = uiState.friends.filterNot { it.available }
                Column(modifier = Modifier.fillMaxSize()) {
                    SearchField(
                        value = uiState.friendsQuery,
                        onValueChange = onFriendsQueryChange,
                        modifier = Modifier.padding(16.dp),
                        placeholder = "Search friends",
                    )
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        if (online.isNotEmpty()) {
                            item(key = "online-header") {
                                SectionHeader(title = "Online")
                            }
                            items(items = online, key = { "online-${it.id}" }) { row ->
                                ListRow(
                                    username = row.username,
                                    available = true,
                                    onMessageUser = { onMessageUser(row.id) },
                                    onRemoveFriend = { onRemoveFriend(row.id) },
                                )
                            }
                        }
                        if (offline.isNotEmpty()) {
                            item(key = "offline-header") {
                                SectionHeader(title = "Offline")
                            }
                            items(items = offline, key = { "offline-${it.id}" }) { row ->
                                ListRow(
                                    username = row.username,
                                    available = false,
                                    onSeeLogs = { onSeeLogs(row.id) },
                                    onRemoveFriend = { onRemoveFriend(row.id) },
                                )
                            }
                        }
                    }
                }
            }

            FriendsTab.Discover -> {
                val preview = formatDirectAddPreview(uiState.directAddToken)
                Column(modifier = Modifier.fillMaxSize()) {
                    SearchField(
                        value = uiState.discoverQuery,
                        onValueChange = onDiscoverQueryChange,
                        modifier = Modifier.padding(16.dp),
                        placeholder = "Search online users",
                    )
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(items = uiState.discover, key = { it.id }) { row ->
                            ListRow(
                                username = row.username,
                                available = row.available,
                                onAddUser = { onAddUser(row.id) },
                                onMessageUser = { onMessageUser(row.id) },
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                    ) {
                        PipiOutlinedTextField(
                            value = uiState.directAddToken,
                            onValueChange = onDirectAddTokenChange,
                            label = "Direct add",
                            placeholder = "username#publicKeyHash",
                            onDone = onDirectAddConfirm,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = preview ?: "Username # PUBLICKEY…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (preview != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Button(onClick = onDirectAddConfirm) {
                                Text("Add")
                            }
                        }
                        val error = uiState.directAddError
                        if (error != null) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
