package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.PlayLoopBottomNav
import com.example.ui.components.PlayLoopNavigationRail
import com.example.ui.components.PlayLoopTopBar
import com.example.ui.navigation.Screen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.bookings.MyBookingsScreen
import com.example.ui.screens.chat.GameChatScreen
import com.example.ui.screens.explore.ExploreGroundsScreen
import com.example.ui.screens.facility.FacilityDetailScreen
import com.example.ui.screens.games.CreateGameScreen
import com.example.ui.screens.games.FindGamesScreen
import com.example.ui.screens.games.GameDetailScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.owner.AddFacilityScreen
import com.example.ui.screens.owner.OwnerDashboardScreen
import com.example.ui.screens.profile.PlayerProfileScreen
import com.example.ui.screens.radar.NearbyRadarScreen
import com.example.ui.theme.PlayLoopTheme
import com.example.ui.viewmodel.PlayLoopViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PlayLoopTheme {
                PlayLoopApp()
            }
        }
    }
}

@Composable
fun PlayLoopApp(viewModel: PlayLoopViewModel = viewModel()) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val unreadCount by viewModel.unreadNotificationsCount.collectAsState()
    val activeChatGame by viewModel.activeChatGame.collectAsState()
    val isChatHub = currentScreen == Screen.GameChat && activeChatGame == null

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isOwner = currentUser?.role == "OWNER"
    val showBars = isLoggedIn && currentScreen != Screen.Auth

    // Handle back button
    BackHandler(enabled = currentScreen != Screen.Home && currentScreen != Screen.OwnerDashboard && currentScreen != Screen.Auth) {
        if (!viewModel.navigateBack()) {
            viewModel.navigateTo(if (isOwner) Screen.OwnerDashboard else Screen.Home)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLaptopOrTablet = maxWidth >= 720.dp

        if (isLaptopOrTablet && showBars) {
            // Laptop / Tablet / Desktop Layout: Ergonomic Left Navigation Rail + Top Bar + Responsive Content
            Row(modifier = Modifier.fillMaxSize()) {
                PlayLoopNavigationRail(
                    currentScreen = currentScreen,
                    isOwner = isOwner,
                    currentUser = currentUser,
                    onNavigate = { screen ->
                        if (screen == Screen.GameChat) viewModel.openChatHub() else viewModel.navigateTo(screen)
                    },
                    onLogout = { viewModel.logout() }
                )

                Scaffold(
                    modifier = Modifier.weight(1f),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        PlayLoopTopBar(
                            currentScreen = currentScreen,
                            currentUser = currentUser,
                            unreadCount = unreadCount,
                            isChatHub = isChatHub,
                            onNavigateBack = {
                                if (currentScreen == Screen.GameChat && activeChatGame != null) {
                                    viewModel.closeActiveChatRoom()
                                } else if (!viewModel.navigateBack()) {
                                    viewModel.navigateTo(if (isOwner) Screen.OwnerDashboard else Screen.Home)
                                }
                            },
                            onOpenNotifications = {
                                viewModel.navigateTo(Screen.Notifications)
                            },
                            onLogout = {
                                viewModel.logout()
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AppScreenContent(
                            currentScreen = currentScreen,
                            viewModel = viewModel,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1200.dp)
                        )
                    }
                }
            }
        } else {
            // Mobile Handheld Layout: Bottom Navigation Bar
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (showBars) {
                        PlayLoopTopBar(
                            currentScreen = currentScreen,
                            currentUser = currentUser,
                            unreadCount = unreadCount,
                            isChatHub = isChatHub,
                            onNavigateBack = {
                                if (currentScreen == Screen.GameChat && activeChatGame != null) {
                                    viewModel.closeActiveChatRoom()
                                } else if (!viewModel.navigateBack()) {
                                    viewModel.navigateTo(if (isOwner) Screen.OwnerDashboard else Screen.Home)
                                }
                            },
                            onOpenNotifications = {
                                viewModel.navigateTo(Screen.Notifications)
                            },
                            onLogout = {
                                viewModel.logout()
                            }
                        )
                    }
                },
                bottomBar = {
                    if (showBars) {
                        PlayLoopBottomNav(
                            currentScreen = currentScreen,
                            isOwner = isOwner,
                            onNavigate = { screen ->
                                if (screen == Screen.GameChat) viewModel.openChatHub() else viewModel.navigateTo(screen)
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AppScreenContent(
                        currentScreen = currentScreen,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (currentScreen == Screen.Auth) 480.dp else 1200.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AppScreenContent(
    currentScreen: Screen,
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Crossfade(targetState = currentScreen, label = "ScreenCrossfade") { screen ->
            when (screen) {
                Screen.Auth -> AuthScreen(viewModel)
                Screen.Home -> HomeScreen(viewModel)
                Screen.ExploreGrounds -> ExploreGroundsScreen(viewModel)
                Screen.FacilityDetail -> FacilityDetailScreen(viewModel)
                Screen.FindGames -> FindGamesScreen(viewModel)
                Screen.GameDetail -> GameDetailScreen(viewModel)
                Screen.CreateGame -> CreateGameScreen(viewModel)
                Screen.NearbyRadar -> NearbyRadarScreen(
                    viewModel = viewModel,
                    onNavigateToFacility = { facId -> viewModel.selectFacility(facId) },
                    onNavigateToCreateGame = { viewModel.startCreateNewGame() }
                )
                Screen.MyBookings -> MyBookingsScreen(viewModel)
                Screen.Notifications -> NotificationsScreen(viewModel)
                Screen.PlayerProfile -> PlayerProfileScreen(viewModel)
                Screen.OwnerDashboard -> OwnerDashboardScreen(viewModel)
                Screen.AddEditFacility -> AddFacilityScreen(viewModel)
                Screen.GameChat -> GameChatScreen(viewModel)
            }
        }
    }
}
