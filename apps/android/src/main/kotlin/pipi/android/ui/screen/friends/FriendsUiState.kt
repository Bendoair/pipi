package pipi.android.ui.screen.friends

enum class FriendsTab {
    Friends,
    Discover,
}

data class FriendRow(
    val id: String,
    val username: String,
    val available: Boolean,
)

data class DiscoverRow(
    val id: String,
    val username: String,
    val available: Boolean,
)

data class FriendsUiState(
    val selectedTab: FriendsTab = FriendsTab.Friends,
    val friendsQuery: String = "",
    val discoverQuery: String = "",
    val friends: List<FriendRow> = emptyList(),
    val discover: List<DiscoverRow> = emptyList(),
    val directAddToken: String = "",
    val directAddError: String? = null,
    val isRefreshing: Boolean = false,
)
