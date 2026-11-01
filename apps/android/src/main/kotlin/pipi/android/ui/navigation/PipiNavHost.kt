package pipi.android.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pipi.android.PipiApplication
import pipi.android.discovery.PresenceHealth
import pipi.android.ui.PipiViewModelFactory
import pipi.android.ui.common.PipiStatusBar
import pipi.android.ui.common.StatusBarUiState
import pipi.android.ui.screen.chat.ChatMode
import pipi.android.ui.screen.chat.ChatScreen
import pipi.android.ui.screen.chat.ChatViewModel
import pipi.android.ui.screen.chats.ChatsMock
import pipi.android.ui.screen.chats.ChatsScreen
import pipi.android.ui.screen.chats.ChatsViewModel
import pipi.android.ui.screen.friends.FriendsScreen
import pipi.android.ui.screen.friends.FriendsViewModel
import pipi.android.ui.screen.settings.SettingsScreen
import pipi.android.ui.screen.settings.SettingsViewModel

@Composable
fun PipiNavHost() {
    val context = LocalContext.current
    val container = (context.applicationContext as PipiApplication).container
    val factory = PipiViewModelFactory(container)
    val health by container.presenceSession.health.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isChatRoute = currentRoute?.startsWith("chat/") == true
    val sectionLabel = PipiDestination.entries
        .firstOrNull { it.route == currentRoute }
        ?.label
        .orEmpty()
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
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        topBar = {
            if (!isChatRoute) {
                PipiStatusBar(state = health.toStatusBarState(sectionLabel = sectionLabel))
            }
        },
        bottomBar = {
            if (!isChatRoute) {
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
                ChatsScreen(
                    viewModel = viewModel,
                    onOpenChat = { peerId, username ->
                        navController.navigate(
                            ChatRoute.build(peerId, ChatMode.Active, username),
                        )
                    },
                    onOpenLogs = { peerId, username ->
                        navController.navigate(
                            ChatRoute.build(peerId, ChatMode.Logs, username),
                        )
                    },
                )
            }
            composable(PipiDestination.Friends.route) {
                val viewModel: FriendsViewModel = viewModel(factory = factory)
                FriendsScreen(viewModel = viewModel)
            }
            composable(PipiDestination.Settings.route) {
                val viewModel: SettingsViewModel = viewModel(factory = factory)
                SettingsScreen(viewModel = viewModel)
            }
            composable(
                route = ChatRoute.PATTERN,
                arguments = listOf(
                    navArgument(ChatRoute.PEER_ID) { type = NavType.StringType },
                    navArgument(ChatRoute.MODE) { type = NavType.StringType },
                    navArgument(ChatRoute.USERNAME) {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val peerId = Uri.decode(entry.arguments?.getString(ChatRoute.PEER_ID).orEmpty())
                val mode = ChatRoute.parseMode(entry.arguments?.getString(ChatRoute.MODE))
                val username = Uri.decode(entry.arguments?.getString(ChatRoute.USERNAME).orEmpty())
                val viewModel: ChatViewModel = viewModel(
                    factory = ChatViewModel.factory(
                        chatStore = container.chatStore,
                        peerId = peerId,
                        mode = mode,
                        username = username,
                    ),
                )
                ChatScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun PresenceHealth.toStatusBarState(sectionLabel: String): StatusBarUiState =
    StatusBarUiState(
        userStatus = if (online) "Online" else "Offline",
        userAvailable = online,
        connecting = connecting,
        serverPingMs = lastPingMs ?: 0,
        activeChatsCount = ChatsMock.state.active.size,
        sectionLabel = sectionLabel,
    )
