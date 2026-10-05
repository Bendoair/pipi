package pipi.android.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pipi.android.ui.common.PipiStatusBar
import pipi.android.ui.common.StatusBarMock
import pipi.android.ui.screen.chats.ChatsScreen
import pipi.android.ui.screen.chats.ChatsViewModel
import pipi.android.ui.screen.friends.FriendsScreen
import pipi.android.ui.screen.friends.FriendsViewModel
import pipi.android.ui.screen.settings.SettingsScreen
import pipi.android.ui.screen.settings.SettingsViewModel

@Composable
fun PipiNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val colorScheme = MaterialTheme.colorScheme
    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = colorScheme.primary,
        selectedTextColor = colorScheme.primary,
        indicatorColor = colorScheme.secondary,
        unselectedIconColor = colorScheme.onSurface.copy(alpha = 0.7f),
        unselectedTextColor = colorScheme.onSurface.copy(alpha = 0.7f),
        disabledIconColor = colorScheme.onSurface.copy(alpha = 0.38f),
        disabledTextColor = colorScheme.onSurface.copy(alpha = 0.38f),
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        // Top and bottom bars own their system insets; content only needs horizontal safe drawing.
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        topBar = {
            PipiStatusBar(state = StatusBarMock.state)
        },
        bottomBar = {
            NavigationBar(
                containerColor = colorScheme.background,
                windowInsets = NavigationBarDefaults.windowInsets,
            ) {
                PipiDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label,
                            )
                        },
                        label = { Text(destination.label) },
                        colors = navItemColors,
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = PipiDestination.Chats.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(PipiDestination.Chats.route) {
                val viewModel: ChatsViewModel = viewModel()
                ChatsScreen(viewModel = viewModel)
            }
            composable(PipiDestination.Friends.route) {
                val viewModel: FriendsViewModel = viewModel()
                FriendsScreen(viewModel = viewModel)
            }
            composable(PipiDestination.Settings.route) {
                val viewModel: SettingsViewModel = viewModel()
                SettingsScreen(viewModel = viewModel)
            }
        }
    }
}
