package com.example.ui.navigation

sealed class Screen(val route: String) {
    data object Auth : Screen("auth")
    data object Home : Screen("home")
    data object ExploreGrounds : Screen("explore_grounds")
    data object FacilityDetail : Screen("facility_detail")
    data object FindGames : Screen("find_games")
    data object GameDetail : Screen("game_detail")
    data object CreateGame : Screen("create_game")
    data object NearbyRadar : Screen("nearby_radar")
    data object MyBookings : Screen("my_bookings")
    data object Notifications : Screen("notifications")
    data object PlayerProfile : Screen("player_profile")
    data object OwnerDashboard : Screen("owner_dashboard")
    data object AddEditFacility : Screen("add_edit_facility")
    data object GameChat : Screen("game_chat")
}
