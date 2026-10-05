package pipi.android.ui.screen.friends

object FriendsMock {
    val state = FriendsUiState(
        friends = listOf(
            FriendRow(id = "f1", username = "ada", available = true),
            FriendRow(id = "f2", username = "ben", available = true),
            FriendRow(id = "f3", username = "casey", available = false),
            FriendRow(id = "f4", username = "dana", available = false),
        ),
        discover = listOf(
            DiscoverRow(id = "d1", username = "finn", available = true),
            DiscoverRow(id = "d2", username = "gray", available = true),
            DiscoverRow(id = "d3", username = "harper", available = false),
        ),
    )
}
