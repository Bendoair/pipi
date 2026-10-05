package pipi.android.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class PipiDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    Chats(route = "chats", label = "Chats", icon = Icons.AutoMirrored.Filled.Chat),
    Friends(route = "friends", label = "Friends", icon = Icons.Filled.People),
    Settings(route = "settings", label = "Settings", icon = Icons.Filled.Settings),
}
