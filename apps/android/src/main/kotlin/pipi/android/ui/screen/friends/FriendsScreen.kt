package pipi.android.ui.screen.friends

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pipi.android.ui.common.DirectAddDialog
import pipi.android.ui.common.ListRow
import pipi.android.ui.common.SearchField

@Composable
fun FriendsScreen(
    viewModel: FriendsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FriendsScreenContent(
        uiState = uiState,
        onSelectTab = viewModel::selectTab,
        onFriendsQueryChange = viewModel::onFriendsQueryChange,
        onDiscoverQueryChange = viewModel::onDiscoverQueryChange,
        onDirectAddClick = viewModel::onDirectAddClick,
        onDirectAddUsernameChange = viewModel::onDirectAddUsernameChange,
        onDirectAddDismiss = viewModel::onDirectAddDismiss,
        onDirectAddConfirm = viewModel::onDirectAddConfirm,
        onMessageUser = viewModel::onMessageUser,
        onAddUser = viewModel::onAddUser,
        modifier = modifier,
    )
}

@Composable
fun FriendsScreenContent(
    uiState: FriendsUiState,
    onSelectTab: (FriendsTab) -> Unit,
    onFriendsQueryChange: (String) -> Unit,
    onDiscoverQueryChange: (String) -> Unit,
    onDirectAddClick: () -> Unit,
    onDirectAddUsernameChange: (String) -> Unit,
    onDirectAddDismiss: () -> Unit,
    onDirectAddConfirm: () -> Unit,
    onMessageUser: (String) -> Unit,
    onAddUser: (String) -> Unit,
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
                Column(modifier = Modifier.fillMaxSize()) {
                    SearchField(
                        value = uiState.friendsQuery,
                        onValueChange = onFriendsQueryChange,
                        modifier = Modifier.padding(16.dp),
                        placeholder = "Search friends",
                    )
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(items = uiState.friends, key = { it.id }) { row ->
                            ListRow(
                                username = row.username,
                                available = row.available,
                                onMessageUser = { onMessageUser(row.id) },
                            )
                        }
                    }
                }
            }

            FriendsTab.Discover -> {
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
                            )
                        }
                    }
                    Button(
                        onClick = onDirectAddClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        Text("Direct add")
                    }
                }
            }
        }
    }

    if (uiState.showDirectAddDialog) {
        DirectAddDialog(
            username = uiState.directAddUsername,
            onUsernameChange = onDirectAddUsernameChange,
            onConfirm = onDirectAddConfirm,
            onDismiss = onDirectAddDismiss,
        )
    }
}
