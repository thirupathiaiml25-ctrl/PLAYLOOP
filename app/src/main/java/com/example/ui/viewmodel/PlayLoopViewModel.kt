package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.FirebaseAuthManager
import com.example.data.local.PlayLoopDatabase
import com.example.data.remote.brevo.BrevoOtpManager
import com.example.data.model.BookingEntity
import com.example.data.model.FacilityEntity
import com.example.data.model.GameEntity
import com.example.data.model.GameMemberEntity
import com.example.data.model.InAppNotificationEntity
import com.example.data.model.PlayerRatingEntity
import com.example.data.model.SlotEntity
import com.example.data.model.UserEntity
import com.example.data.repository.PlayLoopRepository
import com.example.ui.navigation.Screen
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class NearbyPlayerItem(
    val user: UserEntity,
    val distanceKm: Double,
    val angleDegrees: Float,
    val nearestGroundName: String? = null
)

data class RadarGroundItem(
    val facility: FacilityEntity,
    val distanceKm: Double,
    val angleDegrees: Float,
    val isCenter: Boolean = false
)

enum class AuthTab {
    SIGN_IN,
    SIGN_UP
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PlayLoopViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PlayLoopDatabase.getDatabase(application, viewModelScope)
    val repository = PlayLoopRepository(db)
    val firebaseAuthManager = FirebaseAuthManager(application, repository)
    val brevoOtpManager = BrevoOtpManager()

    init {
        // Sync starter/remote ecosystem from MongoDB Atlas backend
        viewModelScope.launch {
            val currentFbUser = firebaseAuthManager.auth.currentUser
            if (currentFbUser != null) {
                val email = currentFbUser.email ?: "${currentFbUser.uid}@playloop.local"
                val loginRes = repository.loginWithMongo(email, passwordless = true)
                val existing = loginRes.getOrNull()
                    ?: repository.getUserByEmail(email)
                    ?: repository.getUser(currentFbUser.uid)
                if (existing != null) {
                    _currentUserId.value = existing.id
                    _isLoggedIn.value = true
                    _currentScreen.value = if (existing.role == "OWNER") Screen.OwnerDashboard else Screen.Home
                } else {
                    repository.syncFromMongo()
                }
            } else {
                repository.syncFromMongo()
            }
        }
    }

    // Navigation State - starts at Auth until login/registration
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Auth)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _screenHistory = mutableListOf<Screen>()

    // Current User & Auth State - no default hardcoded user
    private val _currentUserId = MutableStateFlow("")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    val currentUser: StateFlow<UserEntity?> = _currentUserId.flatMapLatest { id ->
        if (id.isEmpty()) flowOf(null) else repository.getUserFlow(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // Authentication State
    private val _authTab = MutableStateFlow(AuthTab.SIGN_IN)
    val authTab: StateFlow<AuthTab> = _authTab.asStateFlow()

    private val _authEmail = MutableStateFlow("")
    val authEmail: StateFlow<String> = _authEmail.asStateFlow()

    private val _authPassword = MutableStateFlow("")
    val authPassword: StateFlow<String> = _authPassword.asStateFlow()

    private val _authConfirmPassword = MutableStateFlow("")
    val authConfirmPassword: StateFlow<String> = _authConfirmPassword.asStateFlow()

    private val _authDisplayName = MutableStateFlow("")
    val authDisplayName: StateFlow<String> = _authDisplayName.asStateFlow()

    private val _authUsername = MutableStateFlow("")
    val authUsername: StateFlow<String> = _authUsername.asStateFlow()

    private val _suggestedUsernames = MutableStateFlow<List<String>>(emptyList())
    val suggestedUsernames: StateFlow<List<String>> = _suggestedUsernames.asStateFlow()

    private val _authRole = MutableStateFlow("") // Must select "PLAYER" or "OWNER"
    val authRole: StateFlow<String> = _authRole.asStateFlow()

    private val _isPasswordVisible = MutableStateFlow(false)
    val isPasswordVisible: StateFlow<Boolean> = _isPasswordVisible.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _showResetPasswordDialog = MutableStateFlow(false)
    val showResetPasswordDialog: StateFlow<Boolean> = _showResetPasswordDialog.asStateFlow()

    // Email OTP Authentication States
    private val _isOtpLoginMode = MutableStateFlow(false)
    val isOtpLoginMode: StateFlow<Boolean> = _isOtpLoginMode.asStateFlow()

    private val _enteredOtp = MutableStateFlow("")
    val enteredOtp: StateFlow<String> = _enteredOtp.asStateFlow()

    private val _isOtpSent = MutableStateFlow(false)
    val isOtpSent: StateFlow<Boolean> = _isOtpSent.asStateFlow()

    private val _otpSuccessMessage = MutableStateFlow<String?>(null)
    val otpSuccessMessage: StateFlow<String?> = _otpSuccessMessage.asStateFlow()

    private val _otpCountdown = MutableStateFlow(0)
    val otpCountdown: StateFlow<Int> = _otpCountdown.asStateFlow()

    private var otpCountdownJob: Job? = null

    private val _isUsernameAvailable = MutableStateFlow<Boolean?>(null)
    val isUsernameAvailable: StateFlow<Boolean?> = _isUsernameAvailable.asStateFlow()
    private var usernameCheckJob: Job? = null

    // UI Feedback Message
    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    // Facilities & Search Filters
    val allFacilities: StateFlow<List<FacilityEntity>> = repository.getAllFacilities()
        .map { list -> list.distinctBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeFacilities: StateFlow<List<FacilityEntity>> = allFacilities
        .map { list -> list.filter { it.isActive } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSportFilter = MutableStateFlow("All")
    val selectedSportFilter: StateFlow<String> = _selectedSportFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterIndoorOnly = MutableStateFlow(false)
    val filterIndoorOnly: StateFlow<Boolean> = _filterIndoorOnly.asStateFlow()

    val filteredFacilities: StateFlow<List<FacilityEntity>> = combine(
        activeFacilities,
        _selectedSportFilter,
        _searchQuery,
        _filterIndoorOnly
    ) { facilities, sport, query, indoorOnly ->
        facilities.distinctBy { it.id }.filter { fac ->
            val matchesSport = (sport == "All" || fac.sports.contains(sport, ignoreCase = true))
            val matchesQuery = (query.isBlank() || fac.name.contains(query, ignoreCase = true) || fac.area.contains(query, ignoreCase = true))
            val matchesIndoor = (!indoorOnly || fac.isIndoor)
            matchesSport && matchesQuery && matchesIndoor
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected Facility & Date for Booking
    private val _selectedFacilityId = MutableStateFlow<String?>(null)
    val selectedFacilityId: StateFlow<String?> = _selectedFacilityId.asStateFlow()

    val selectedFacility: StateFlow<FacilityEntity?> = _selectedFacilityId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.getFacility(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val _selectedDate = MutableStateFlow(dateFormat.format(Date()))
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    val availableDates: List<String> = (0..6).map { offset ->
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offset)
        dateFormat.format(cal.time)
    }

    val facilitySlots: StateFlow<List<SlotEntity>> = combine(
        _selectedFacilityId,
        _selectedDate
    ) { facId, date ->
        facId to date
    }.flatMapLatest { (facId, date) ->
        if (facId == null) flowOf(emptyList()) else repository.getSlotsForFacilityAndDate(facId, date).map { it.distinctBy { s -> s.id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected Slot to Book
    private val _selectedSlot = MutableStateFlow<SlotEntity?>(null)
    val selectedSlot: StateFlow<SlotEntity?> = _selectedSlot.asStateFlow()

    // Games
    val openGames: StateFlow<List<GameEntity>> = repository.getAllOpenGames()
        .map { list -> list.distinctBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedGameId = MutableStateFlow<String?>(null)
    val selectedGameId: StateFlow<String?> = _selectedGameId.asStateFlow()

    val selectedGame: StateFlow<GameEntity?> = _selectedGameId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.getGameFlow(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedGameMembers: StateFlow<List<GameMemberEntity>> = _selectedGameId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.getGameMembers(id).map { it.distinctBy { m -> m.userId } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGameMembers: StateFlow<List<GameMemberEntity>> = repository.getAllGameMembersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChatMessages: StateFlow<List<com.example.data.model.ChatMessageEntity>> = repository.getAllChatMessagesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeChatGameId = MutableStateFlow<String?>(null)
    val activeChatGameId: StateFlow<String?> = _activeChatGameId.asStateFlow()

    val activeChatGame: StateFlow<GameEntity?> = _activeChatGameId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.getGameFlow(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeChatMembers: StateFlow<List<GameMemberEntity>> = _activeChatGameId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.getGameMembers(id).map { it.distinctBy { m -> m.userId } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // My Bookings
    val userBookings: StateFlow<List<BookingEntity>> = _currentUserId.flatMapLatest { uid ->
        if (uid.isEmpty()) flowOf(emptyList()) else repository.getBookingsForUser(uid).map { it.distinctBy { b -> b.id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Owner Facilities & Bookings
    val ownerFacilities: StateFlow<List<FacilityEntity>> = combine(allFacilities, currentUser) { facs, user ->
        if (user == null) emptyList()
        else facs.distinctBy { it.id }.filter { it.ownerId == user.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownerBookings: StateFlow<List<BookingEntity>> = ownerFacilities.flatMapLatest { facs ->
        val ids = facs.map { it.id }
        if (ids.isEmpty()) flowOf(emptyList()) else repository.getBookingsForFacilities(ids).map { it.distinctBy { b -> b.id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Notifications
    val notifications: StateFlow<List<InAppNotificationEntity>> = _currentUserId.flatMapLatest { uid ->
        if (uid.isEmpty()) flowOf(emptyList()) else repository.getNotificationsForUser(uid).map { it.distinctBy { n -> n.id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = combine(notifications, _currentUserId) { list, uid ->
        list.count { it.userId == uid && !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Player Ratings for Profile
    val userRatings: StateFlow<List<PlayerRatingEntity>> = _currentUserId.flatMapLatest { uid ->
        if (uid.isEmpty()) flowOf(emptyList()) else repository.getPlayerRatings(uid).map { it.distinctBy { r -> r.id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Nearby Players & Grounds Radar Data
    val allPlayers: StateFlow<List<UserEntity>> = repository.getAllPlayersFlow()
        .map { it.distinctBy { p -> p.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Radar ground focus: null means "All Registered Grounds", or a specific facility ID
    private val _radarSelectedFacilityId = MutableStateFlow<String?>(null)
    val radarSelectedFacilityId: StateFlow<String?> = _radarSelectedFacilityId.asStateFlow()

    private val _isRadarScanning = MutableStateFlow(false)
    val isRadarScanning: StateFlow<Boolean> = _isRadarScanning.asStateFlow()

    fun triggerRadarScan() {
        viewModelScope.launch {
            _isRadarScanning.value = true
            delay(700L)
            _isRadarScanning.value = false
            _snackbarMessage.emit("Radar refreshed! ${radarGrounds.value.size} grounds & ${nearbyRadarPlayers.value.size} athletes in range.")
        }
    }

    fun setRadarSelectedFacility(facilityId: String?) {
        _radarSelectedFacilityId.value = facilityId
    }

    // Owner Facility Editing & Booking Draft State
    private val _editingFacilityId = MutableStateFlow<String?>(null)
    val editingFacility: StateFlow<FacilityEntity?> = _editingFacilityId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.getFacility(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _draftGameBooking = MutableStateFlow<BookingEntity?>(null)
    val draftGameBooking: StateFlow<BookingEntity?> = _draftGameBooking.asStateFlow()

    fun setOwnerManagedFacility(facilityId: String) {
        _selectedFacilityId.value = facilityId
    }

    fun startAddFacility() {
        _editingFacilityId.value = null
        navigateTo(Screen.AddEditFacility)
    }

    fun startEditFacility(facilityId: String) {
        _editingFacilityId.value = facilityId
        navigateTo(Screen.AddEditFacility)
    }

    fun startCreateGameFromBooking(booking: BookingEntity) {
        _draftGameBooking.value = booking
        navigateTo(Screen.CreateGame)
    }

    fun startCreateNewGame() {
        _draftGameBooking.value = null
        navigateTo(Screen.CreateGame)
    }

    val selectedRadarFacility: StateFlow<FacilityEntity?> = combine(allFacilities, _radarSelectedFacilityId) { facs, selId ->
        facs.firstOrNull { it.id == selId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val radarGrounds: StateFlow<List<RadarGroundItem>> = combine(
        allFacilities,
        currentUser,
        _radarSelectedFacilityId
    ) { facs, current, selId ->
        val userLat = current?.latitude ?: 12.9716
        val userLon = current?.longitude ?: 77.5946
        val distinctFacs = facs.distinctBy { it.id }.filter { it.isActive }

        if (selId != null) {
            val selectedFac = distinctFacs.firstOrNull { it.id == selId }
            if (selectedFac != null) {
                distinctFacs.map { fac ->
                    if (fac.id == selectedFac.id) {
                        RadarGroundItem(fac, 0.0, 0f, isCenter = true)
                    } else {
                        val dist = calculateDistanceKm(selectedFac.latitude, selectedFac.longitude, fac.latitude, fac.longitude)
                        val angle = calculateBearing(selectedFac.latitude, selectedFac.longitude, fac.latitude, fac.longitude)
                        RadarGroundItem(fac, (dist * 10).toInt() / 10.0, angle, isCenter = false)
                    }
                }
            } else {
                emptyList()
            }
        } else {
            distinctFacs.mapIndexed { index, fac ->
                val dist = calculateDistanceKm(userLat, userLon, fac.latitude, fac.longitude)
                val angle = if (dist < 0.1) {
                    (index * (360f / distinctFacs.size.coerceAtLeast(1)) + 30f) % 360f
                } else {
                    calculateBearing(userLat, userLon, fac.latitude, fac.longitude)
                }
                RadarGroundItem(fac, (dist * 10).toInt() / 10.0, angle, isCenter = false)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nearbyRadarPlayers: StateFlow<List<NearbyPlayerItem>> = combine(
        allPlayers,
        currentUser,
        allFacilities,
        _radarSelectedFacilityId
    ) { players, current, facilities, selectedFacId ->
        if (current == null) return@combine emptyList()

        // Strict Privacy Rule: ONLY players with locationSharingEnabled == true can be seen
        val visiblePlayers = players.distinctBy { it.id }
            .filter { it.id != current.id && it.locationSharingEnabled }

        if (visiblePlayers.isEmpty()) return@combine emptyList()

        val selectedFac = facilities.firstOrNull { it.id == selectedFacId }
        val centerLat = selectedFac?.latitude ?: current.latitude
        val centerLon = selectedFac?.longitude ?: current.longitude

        visiblePlayers.mapIndexed { index, other ->
            val dist = calculateDistanceKm(centerLat, centerLon, other.latitude, other.longitude)
            val angle = if (dist < 0.05) {
                (index * (360f / visiblePlayers.size.coerceAtLeast(1)) + 45f) % 360f
            } else {
                calculateBearing(centerLat, centerLon, other.latitude, other.longitude)
            }

            // Find nearest registered ground name for this player
            val nearestGround = facilities.minByOrNull { fac ->
                calculateDistanceKm(other.latitude, other.longitude, fac.latitude, fac.longitude)
            }

            NearbyPlayerItem(
                user = other,
                distanceKm = (dist * 10).toInt() / 10.0,
                angleDegrees = angle,
                nearestGroundName = nearestGround?.name
            )
        }.sortedBy { it.distanceKm }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleLocationSharing(enabled: Boolean) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            repository.updateRadarLocation(user, enabled)
            _snackbarMessage.emit(if (enabled) "Radar location discovery enabled (your profile is visible)" else "Radar location disabled (your profile is hidden)")
        }
    }

    // Refresh latest bookings, slots, grounds, and alerts from backend
    fun refreshData(showMessage: Boolean = false) {
        viewModelScope.launch {
            val uid = _currentUserId.value.takeIf { it.isNotBlank() }
            val res = repository.syncFromMongo(uid)
            if (showMessage) {
                if (res.isSuccess) {
                    _snackbarMessage.emit("Synced latest grounds, bookings & notifications.")
                } else {
                    _snackbarMessage.emit("Could not reach server; showing cached data.")
                }
            }
        }
    }

    // Navigation Helper
    fun navigateTo(screen: Screen) {
        if (_currentScreen.value != screen) {
            _screenHistory.add(_currentScreen.value)
            _currentScreen.value = screen
        }
        if (screen in setOf(
                Screen.OwnerDashboard,
                Screen.Notifications,
                Screen.MyBookings,
                Screen.ExploreGrounds,
                Screen.FacilityDetail,
                Screen.Home,
                Screen.FindGames,
                Screen.NearbyRadar,
                Screen.GameChat
            )
        ) {
            refreshData(showMessage = false)
        }
    }

    fun navigateBack(): Boolean {
        if (_screenHistory.isNotEmpty()) {
            _currentScreen.value = _screenHistory.removeAt(_screenHistory.lastIndex)
            return true
        }
        return false
    }

    // Clean Authentication & Onboarding Methods
    fun setAuthTab(tab: AuthTab) {
        _authTab.value = tab
        _authError.value = null
        clearOtpSession()
        if (tab == AuthTab.SIGN_UP && _suggestedUsernames.value.isEmpty()) {
            generateUsernameSuggestions()
        }
    }

    fun updateAuthEmail(email: String) {
        _authEmail.value = email
        _authError.value = null
        if (_authDisplayName.value.isBlank() && email.contains("@") && email.substringBefore("@").length >= 2) {
            generateUsernameSuggestions(email.substringBefore("@"))
        }
    }

    fun updateAuthPassword(password: String) {
        _authPassword.value = password
        _authError.value = null
    }

    fun updateAuthConfirmPassword(confirm: String) {
        _authConfirmPassword.value = confirm
        _authError.value = null
    }

    fun updateAuthDisplayName(name: String) {
        _authDisplayName.value = name
        _authError.value = null
        if (name.trim().length >= 2) {
            generateUsernameSuggestions(name)
        }
    }

    fun updateAuthUsername(username: String) {
        // Enforce valid username characters: lowercase, alphanumeric and underscores only, max 20 chars
        val cleaned = username.filter { it.isLetterOrDigit() || it == '_' }.take(20).lowercase()
        _authUsername.value = cleaned
        _authError.value = null
        checkUsernameAvailabilityDebounced(cleaned)
    }

    fun selectSuggestedUsername(suggestion: String) {
        val cleaned = suggestion.filter { it.isLetterOrDigit() || it == '_' }.take(20).lowercase()
        _authUsername.value = cleaned
        _authError.value = null
        _isUsernameAvailable.value = true
    }

    private fun checkUsernameAvailabilityDebounced(cleaned: String) {
        usernameCheckJob?.cancel()
        if (cleaned.length < 3) {
            _isUsernameAvailable.value = null
            return
        }
        usernameCheckJob = viewModelScope.launch {
            delay(350L)
            val taken = repository.isUsernameTaken(cleaned)
            if (_authUsername.value == cleaned) {
                _isUsernameAvailable.value = !taken
            }
        }
    }

    fun generateUsernameSuggestions(customSeed: String? = null) {
        viewModelScope.launch {
            val seed = (customSeed ?: _authDisplayName.value).trim().ifBlank {
                _authEmail.value.substringBefore("@")
            }.ifBlank { "player" }

            val words = seed.split(" ", "_", "-", ".").filter { it.isNotBlank() }
            val first = words.firstOrNull()?.filter { it.isLetterOrDigit() }?.lowercase()?.take(10) ?: "player"
            val second = if (words.size > 1) words[1].filter { it.isLetterOrDigit() }.lowercase().take(8) else ""

            val candidates = mutableListOf<String>()
            if (second.isNotBlank()) {
                candidates.add("${first}_${second}")
                candidates.add("${first}${second}")
                candidates.add("${first}_${second.first()}")
                candidates.add("${first.first()}_${second}")
            }
            candidates.add("${first}_play")
            candidates.add("${first}_pro")
            candidates.add("${first}_${(10..99).random()}")
            candidates.add("${first}_${(100..999).random()}")
            candidates.add("the_${first}")
            candidates.add("team_${first}")
            candidates.add("${first}_in")

            val verified = mutableListOf<String>()
            for (raw in candidates) {
                val cleaned = raw.filter { it.isLetterOrDigit() || it == '_' }.take(20).lowercase()
                if (cleaned.length >= 3 && !verified.contains(cleaned)) {
                    if (!repository.isUsernameTaken(cleaned)) {
                        verified.add(cleaned)
                    }
                }
                if (verified.size >= 5) break
            }

            _suggestedUsernames.value = verified
        }
    }

    fun updateAuthRole(role: String) {
        _authRole.value = role
        _authError.value = null
    }

    fun togglePasswordVisibility() {
        _isPasswordVisible.value = !_isPasswordVisible.value
    }

    fun setShowResetPasswordDialog(show: Boolean) {
        _showResetPasswordDialog.value = show
        _authError.value = null
    }

    fun toggleOtpLoginMode(isOtp: Boolean) {
        _isOtpLoginMode.value = isOtp
        _authError.value = null
        _enteredOtp.value = ""
        _otpSuccessMessage.value = null
    }

    fun updateEnteredOtp(otp: String) {
        val filtered = otp.filter { it.isDigit() }.take(6)
        _enteredOtp.value = filtered
        _authError.value = null
    }

    fun clearOtpSession() {
        _isOtpSent.value = false
        _enteredOtp.value = ""
        _otpSuccessMessage.value = null
        _authError.value = null
        otpCountdownJob?.cancel()
        _otpCountdown.value = 0
    }

    private fun startOtpCountdown() {
        otpCountdownJob?.cancel()
        otpCountdownJob = viewModelScope.launch {
            _otpCountdown.value = 60
            while (_otpCountdown.value > 0) {
                delay(1000L)
                _otpCountdown.value -= 1
            }
        }
    }

    fun sendBrevoLoginOtp() {
        val email = _authEmail.value.trim()
        if (email.isBlank() || !email.contains("@") || !email.contains(".")) {
            _authError.value = "Please enter a valid email address (e.g. name@example.com)"
            return
        }

        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            _otpSuccessMessage.value = null

            val existing = repository.loginWithMongo(email, passwordless = true).getOrNull()
                ?: repository.getUserByEmail(email)
            if (existing == null) {
                _isAuthLoading.value = false
                _authError.value = "No account found with this email. Please sign up first."
                return@launch
            }

            val result = brevoOtpManager.sendOtpEmail(email, existing.displayName)
            _isAuthLoading.value = false

            result.onSuccess { msg ->
                _isOtpSent.value = true
                _otpSuccessMessage.value = msg
                _snackbarMessage.emit("Verification code sent to $email!")
                startOtpCountdown()
            }.onFailure { err ->
                _authError.value = err.message ?: "Failed to send verification email"
            }
        }
    }

    fun resendBrevoOtp() {
        if (_otpCountdown.value > 0) return
        if (_authTab.value == AuthTab.SIGN_UP) sendSignupVerificationOtp() else sendBrevoLoginOtp()
    }

    fun verifyBrevoOtpAndLogin() {
        val email = _authEmail.value.trim()
        val code = _enteredOtp.value.trim()

        if (code.length != 6) {
            _authError.value = "Please enter the complete 6-digit verification code"
            return
        }

        val verifyResult = brevoOtpManager.verifyOtp(email, code)
        if (verifyResult.isFailure) {
            _authError.value = verifyResult.exceptionOrNull()?.message ?: "Invalid verification code"
            return
        }

        viewModelScope.launch {
            _isAuthLoading.value = true
            try {
                val user = repository.loginWithMongo(email, passwordless = true).getOrNull()
                    ?: repository.getUserByEmail(email)
                if (user == null) {
                    _authError.value = "No account found with this email. Please sign up first."
                    return@launch
                }

                _snackbarMessage.emit("Welcome back to PlayLoop, ${user.displayName}!")
                _currentUserId.value = user.id
                _isLoggedIn.value = true
                _authError.value = null
                _isOtpSent.value = false
                _enteredOtp.value = ""
                otpCountdownJob?.cancel()

                if (user.role == "OWNER") {
                    _currentScreen.value = Screen.OwnerDashboard
                } else {
                    _currentScreen.value = Screen.Home
                }
            } catch (e: Exception) {
                _authError.value = "Login error: ${e.message}"
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun signIn() {
        val identifier = _authEmail.value.trim()
        val password = _authPassword.value.trim()

        if (identifier.isBlank()) {
            _authError.value = "Please enter your email or username"
            return
        }
        if (password.isBlank()) {
            _authError.value = "Please enter your password"
            return
        }

        viewModelScope.launch {
            _isAuthLoading.value = true
            try {
                val res = repository.loginWithMongo(identifier, password = password, passwordless = false)
                val user = res.getOrElse { err ->
                    _authError.value = err.message ?: "No account found for this email or username. Please sign up first."
                    return@launch
                }

                _currentUserId.value = user.id
                _isLoggedIn.value = true
                _authError.value = null
                _authPassword.value = ""

                _snackbarMessage.emit("Welcome back, ${user.displayName}!")
                if (user.role == "OWNER") {
                    _currentScreen.value = Screen.OwnerDashboard
                } else {
                    _currentScreen.value = Screen.Home
                }
            } catch (e: Exception) {
                _authError.value = "Sign in error: ${e.message}"
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    private fun validateSignUpInputs(): String? {
        val role = _authRole.value
        val name = _authDisplayName.value.trim()
        val username = _authUsername.value.trim().lowercase()
        val email = _authEmail.value.trim()
        val password = _authPassword.value.trim()
        val confirm = _authConfirmPassword.value.trim()

        return when {
            role != "PLAYER" && role != "OWNER" -> "Please select your role (Player or Turf Owner)"
            name.isBlank() -> "Please enter your full name"
            username.isBlank() -> "Please choose a unique username"
            username.length < 3 || username.length > 20 || !username.matches(Regex("^[a-zA-Z0-9_]{3,20}$")) ->
                "Username must be 3-20 characters (letters, numbers, underscores only)"
            email.isBlank() || !email.contains("@") || !email.contains(".") ->
                "Please enter a valid email address (e.g. name@example.com)"
            password.length < 6 -> "Password must be at least 6 characters"
            password != confirm -> "Passwords do not match. Please re-enter."
            else -> null
        }
    }

    fun sendSignupVerificationOtp() {
        val validationError = validateSignUpInputs()
        if (validationError != null) {
            _authError.value = validationError
            return
        }

        val name = _authDisplayName.value.trim()
        val username = _authUsername.value.trim().lowercase()
        val email = _authEmail.value.trim()

        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            _otpSuccessMessage.value = null

            if (repository.isUsernameTaken(username)) {
                _isAuthLoading.value = false
                _authError.value = "Username '@$username' is already taken. Please choose another."
                return@launch
            }
            val existingByEmail = repository.loginWithMongo(email, passwordless = true).getOrNull()
                ?: repository.getUserByEmail(email)
            if (existingByEmail != null) {
                _isAuthLoading.value = false
                _authError.value = "An account with this email already exists. Please Login."
                return@launch
            }

            val result = brevoOtpManager.sendOtpEmail(email, name)
            _isAuthLoading.value = false
            result.onSuccess { msg ->
                _isOtpSent.value = true
                _otpSuccessMessage.value = msg
                _snackbarMessage.emit("Verification code sent to $email!")
                startOtpCountdown()
            }.onFailure { err ->
                _authError.value = err.message ?: "Failed to send verification email"
            }
        }
    }

    fun signUp() {
        val validationError = validateSignUpInputs()
        if (validationError != null) {
            _authError.value = validationError
            return
        }
        if (!_isOtpSent.value) {
            sendSignupVerificationOtp()
            return
        }

        val email = _authEmail.value.trim()
        val code = _enteredOtp.value.trim()
        if (code.length != 6) {
            _authError.value = "Please enter the 6-digit verification code sent to your email"
            return
        }

        val verifyResult = brevoOtpManager.verifyOtp(email, code)
        if (verifyResult.isFailure) {
            _authError.value = verifyResult.exceptionOrNull()?.message ?: "Invalid verification code"
            return
        }

        val name = _authDisplayName.value.trim()
        val username = _authUsername.value.trim().lowercase()
        val password = _authPassword.value.trim()
        val role = _authRole.value

        viewModelScope.launch {
            _isAuthLoading.value = true
            try {
                if (repository.isUsernameTaken(username)) {
                    _authError.value = "Username '@$username' is already taken. Please choose another username."
                    return@launch
                }

                val existing = repository.getUserByEmail(email)
                if (existing != null) {
                    _authError.value = "An account with this email already exists. Please Login."
                    return@launch
                }

                val newId = "user_${UUID.randomUUID().toString().take(8)}"
                val candidate = UserEntity(
                    id = newId,
                    email = email,
                    displayName = name,
                    username = username,
                    role = role,
                    password = password,
                    preferredSports = if (role == "OWNER") "Football,Cricket" else "Cricket,Football,Badminton",
                    locationArea = "Indiranagar, Bangalore"
                )
                val newUser = repository.registerWithMongo(candidate).getOrElse { err ->
                    _authError.value = err.message ?: "Sign up failed"
                    return@launch
                }

                _currentUserId.value = newUser.id
                _isLoggedIn.value = true
                _authError.value = null
                _authPassword.value = ""
                _authConfirmPassword.value = ""
                _isOtpSent.value = false
                _enteredOtp.value = ""
                otpCountdownJob?.cancel()

                _snackbarMessage.emit("Account verified & created! Welcome to PlayLoop, @${newUser.username}.")
                if (newUser.role == "OWNER") {
                    _currentScreen.value = Screen.OwnerDashboard
                } else {
                    _currentScreen.value = Screen.Home
                }
            } catch (e: Exception) {
                _authError.value = "Sign up error: ${e.message}"
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun resetPassword(email: String, newPass: String) {
        val trimmed = email.trim()
        if (trimmed.isBlank() || !trimmed.contains("@")) {
            _authError.value = "Please enter a valid email to reset password"
            return
        }
        if (newPass.length < 6) {
            _authError.value = "New password must be at least 6 characters"
            return
        }
        viewModelScope.launch {
            val res = repository.resetPasswordWithMongo(trimmed, newPass)
            res.fold(
                onSuccess = {
                    _showResetPasswordDialog.value = false
                    _snackbarMessage.emit("Password updated successfully! Please Sign In.")
                },
                onFailure = { err ->
                    _authError.value = err.message ?: "No account found with this email"
                }
            )
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            val result = firebaseAuthManager.signInWithGoogle(activityContext, _authRole.value)
            result.onSuccess { user ->
                _currentUserId.value = user.id
                _isLoggedIn.value = true
                _authError.value = null
                _snackbarMessage.emit("Welcome to PlayLoop, ${user.displayName}!")
                if (user.role == "OWNER") {
                    _currentScreen.value = Screen.OwnerDashboard
                } else {
                    _currentScreen.value = Screen.Home
                }
            }.onFailure { ex ->
                _authError.value = ex.message ?: "Google Sign-In failed"
            }
            _isAuthLoading.value = false
        }
    }

    fun logout() {
        firebaseAuthManager.signOut()
        _isLoggedIn.value = false
        _currentUserId.value = ""
        _authPassword.value = ""
        _authConfirmPassword.value = ""
        _authError.value = null
        _currentScreen.value = Screen.Auth
        viewModelScope.launch {
            _snackbarMessage.emit("Logged out of PlayLoop.")
        }
    }

    // Facility & Slot Selection
    fun selectFacility(facilityId: String) {
        _selectedFacilityId.value = facilityId
        _currentScreen.value = Screen.FacilityDetail
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        _selectedSlot.value = null
    }

    fun selectSlot(slot: SlotEntity) {
        _selectedSlot.value = slot
    }

    fun updateSportFilter(sport: String) {
        _selectedSportFilter.value = sport
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleIndoorFilter() {
        _filterIndoorOnly.value = !_filterIndoorOnly.value
    }

    // Booking Execution
    fun confirmBooking(slot: SlotEntity, sport: String = "") {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val result = repository.bookSlot(
                facilityId = slot.facilityId,
                date = slot.date,
                startTime = slot.startTime,
                endTime = slot.endTime,
                userId = user.id,
                userName = user.displayName,
                sport = sport
            )
            result.fold(
                onSuccess = { booking ->
                    _selectedSlot.value = null
                    _snackbarMessage.emit("⏳ Booking request sent! Ref: ${booking.bookingReference} (awaiting owner confirmation)")
                    _currentScreen.value = Screen.MyBookings
                },
                onFailure = { error ->
                    _snackbarMessage.emit("❌ Booking failed: ${error.message}")
                }
            )
        }
    }

    fun cancelUserBooking(bookingId: String) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.cancelBooking(bookingId, user.id)
            res.fold(
                onSuccess = {
                    _snackbarMessage.emit("Booking cancelled. Slot is now free.")
                },
                onFailure = { err ->
                    _snackbarMessage.emit("Cancellation failed: ${err.message}")
                }
            )
        }
    }

    // Games Management
    fun selectGame(gameId: String) {
        _selectedGameId.value = gameId
        navigateTo(Screen.GameDetail)
    }

    fun openGameChat(gameId: String) {
        _selectedGameId.value = gameId
        _activeChatGameId.value = gameId
        navigateTo(Screen.GameChat)
    }

    fun openChatHub() {
        _activeChatGameId.value = null
        navigateTo(Screen.GameChat)
    }

    fun closeActiveChatRoom() {
        _activeChatGameId.value = null
    }

    fun createGame(
        sport: String,
        title: String,
        facilityId: String?,
        facilityName: String,
        date: String,
        startTime: String,
        endTime: String,
        maxPlayers: Int,
        totalCostRupees: Long,
        skillLevel: String,
        description: String
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val totalCostPaise = totalCostRupees * 100L
            val res = repository.createGame(
                creator = user,
                sport = sport,
                title = title,
                facilityId = facilityId,
                facilityName = facilityName,
                date = date,
                startTime = startTime,
                endTime = endTime,
                maxPlayers = maxPlayers,
                totalCostPaise = totalCostPaise,
                skillLevel = skillLevel,
                description = description
            )
            res.fold(
                onSuccess = { created ->
                    _snackbarMessage.emit("Game '${created.title}' published!")
                    _selectedGameId.value = created.id
                    _currentScreen.value = Screen.GameDetail
                },
                onFailure = { err ->
                    _snackbarMessage.emit("Error: ${err.message}")
                }
            )
        }
    }

    fun requestJoinCurrentGame() {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val gId = _selectedGameId.value ?: return@launch
            val res = repository.requestJoinGame(gId, user)
            res.fold(
                onSuccess = {
                    _snackbarMessage.emit("Join request sent to the game organizer!")
                },
                onFailure = { err ->
                    _snackbarMessage.emit("Notice: ${err.message}")
                }
            )
        }
    }

    fun respondToJoinRequest(memberUserId: String, accept: Boolean) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val gId = _selectedGameId.value ?: return@launch
            val res = repository.respondToJoinRequest(gId, memberUserId, accept, user.id)
            res.fold(
                onSuccess = {
                    _snackbarMessage.emit(if (accept) "Teammate approved! Cost split updated." else "Join request declined.")
                },
                onFailure = { err ->
                    _snackbarMessage.emit("Failed: ${err.message}")
                }
            )
        }
    }

    fun toggleMemberPaymentStatus(gameId: String, memberUserId: String, currentlyPaid: Boolean) {
        viewModelScope.launch {
            repository.updateMemberPayment(gameId, memberUserId, !currentlyPaid)
            _snackbarMessage.emit("Payment tracking status updated!")
        }
    }

    fun leaveGame() {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val gId = _selectedGameId.value ?: return@launch
            val res = repository.leaveGame(gId, user.id)
            res.fold(
                onSuccess = {
                    _snackbarMessage.emit("You left this game.")
                    _currentScreen.value = Screen.FindGames
                },
                onFailure = { err ->
                    _snackbarMessage.emit(err.message ?: "Failed to leave game")
                }
            )
        }
    }

    fun invitePlayerToGame(gameId: String, targetUserId: String) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.sendGameInvitation(gameId, targetUserId, user.displayName, user.id)
            res.fold(
                onSuccess = {
                    _snackbarMessage.emit("Invitation sent to player!")
                },
                onFailure = { err ->
                    _snackbarMessage.emit(err.message ?: "Invite failed")
                }
            )
        }
    }

    fun invitePlayerToSelectedGame(targetUserId: String) {
        val myOpenGame = openGames.value.firstOrNull {
            it.openPositions > 0 && it.status != "COMPLETED" && it.creatorId == currentUser.value?.id
        } ?: openGames.value.firstOrNull { it.openPositions > 0 && it.status != "COMPLETED" }
        if (myOpenGame != null) {
            invitePlayerToGame(myOpenGame.id, targetUserId)
        } else {
            viewModelScope.launch {
                _snackbarMessage.emit("Create an open match first so you can invite teammates to it.")
                startCreateNewGame()
            }
        }
    }

    fun approveJoinRequest(gameId: String, memberUserId: String) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.respondToJoinRequest(gameId, memberUserId, true, user.id)
            res.fold(
                onSuccess = { _snackbarMessage.emit("Player approved and added to team roster!") },
                onFailure = { err -> _snackbarMessage.emit(err.message ?: "Failed to approve request") }
            )
        }
    }

    fun rejectJoinRequest(gameId: String, memberUserId: String) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.respondToJoinRequest(gameId, memberUserId, false, user.id)
            res.fold(
                onSuccess = { _snackbarMessage.emit("Join request declined.") },
                onFailure = { err -> _snackbarMessage.emit(err.message ?: "Failed to decline request") }
            )
        }
    }

    fun respondToJoinRequestFromNotification(
        notificationId: String,
        gameId: String,
        memberUserId: String,
        accept: Boolean
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.respondToJoinRequest(gameId, memberUserId, accept, user.id)
            res.fold(
                onSuccess = {
                    repository.markNotificationAsRead(notificationId)
                    _snackbarMessage.emit(
                        if (accept) "Player approved! Cost split & team chat updated." else "Join request declined."
                    )
                },
                onFailure = { err ->
                    _snackbarMessage.emit(err.message ?: "Failed to process request")
                }
            )
        }
    }

    fun completeCurrentGame() {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val gameId = _selectedGameId.value ?: return@launch
            val res = repository.completeGame(gameId, user.id)
            res.fold(
                onSuccess = { _snackbarMessage.emit("Match completed! Reliability scores updated.") },
                onFailure = { err -> _snackbarMessage.emit(err.message ?: "Failed to complete game") }
            )
        }
    }

    fun updateUserProfile(
        displayName: String,
        locationArea: String,
        preferredSports: String,
        skillLevel: String
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val trimmedName = displayName.trim().ifBlank { user.displayName }
            repository.saveUser(
                user.copy(
                    displayName = trimmedName,
                    locationArea = locationArea.trim().ifBlank { user.locationArea },
                    preferredSports = preferredSports.trim().ifBlank { user.preferredSports },
                    skillLevel = skillLevel.trim().ifBlank { user.skillLevel }
                )
            )
            _snackbarMessage.emit("Profile updated!")
        }
    }

    fun respondToInvitation(notificationId: String, gameId: String, accept: Boolean) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.respondToGameInvitation(notificationId, gameId, user, accept)
            res.fold(
                onSuccess = {
                    val msg = if (accept) "You joined the match! Team chat enabled." else "Invitation declined."
                    _snackbarMessage.emit(msg)
                },
                onFailure = { err ->
                    _snackbarMessage.emit(err.message ?: "Failed to update invitation")
                }
            )
        }
    }

    fun getChatMessages(gameId: String): StateFlow<List<com.example.data.model.ChatMessageEntity>> {
        return repository.getGameChatMessages(gameId).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun sendChatMessage(gameId: String, text: String) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.sendChatMessage(
                gameId = gameId,
                senderId = user.id,
                senderName = user.displayName,
                senderAvatar = user.avatarUrl,
                messageText = text
            )
            res.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "Could not send message")
            }
        }
    }

    // Teammate Rating
    fun submitTeammateRating(
        gameId: String,
        toUserId: String,
        toUserName: String,
        skillStars: Int,
        punctualityStars: Int,
        sportsmanshipStars: Int,
        reviewText: String
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.submitRating(
                gameId = gameId,
                fromUserId = user.id,
                toUserId = toUserId,
                toUserName = toUserName,
                skillStars = skillStars,
                punctualityStars = punctualityStars,
                sportsmanshipStars = sportsmanshipStars,
                feedback = reviewText
            )
            res.fold(
                onSuccess = {
                    _snackbarMessage.emit("Rating submitted! Teammate reliability updated.")
                },
                onFailure = { err ->
                    _snackbarMessage.emit(err.message ?: "Rating failed")
                }
            )
        }
    }

    // Notifications
    fun markNotificationAsRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
        }
    }

    fun markAllNotificationsAsRead() {
        viewModelScope.launch {
            val uid = _currentUserId.value
            repository.markAllNotificationsAsRead(uid)
            _snackbarMessage.emit("All notifications marked as read.")
        }
    }

    // Owner Operations
    fun toggleSlotMaintenance(slotId: String, currentBlocked: Boolean) {
        updateOwnerSlotSettings(slotId = slotId, blocked = !currentBlocked, priceRupees = null)
    }

    fun updateOwnerSlotSettings(slotId: String, blocked: Boolean? = null, priceRupees: Long? = null) {
        viewModelScope.launch {
            val pricePaise = priceRupees?.let { it * 100L }
            val res = repository.updateSlotSettings(slotId, blocked = blocked, pricePaise = pricePaise)
            res.fold(
                onSuccess = {
                    val msg = when {
                        blocked == true -> "Slot marked under maintenance / blocked."
                        blocked == false -> "Slot restored to available."
                        priceRupees != null -> "Slot price updated to ₹$priceRupees."
                        else -> "Slot updated."
                    }
                    _snackbarMessage.emit(msg)
                },
                onFailure = { err ->
                    _snackbarMessage.emit(err.message ?: "Failed to update slot.")
                }
            )
        }
    }

    fun toggleFacilityActive(facility: FacilityEntity, active: Boolean) {
        viewModelScope.launch {
            val updated = facility.copy(isActive = active)
            repository.updateFacilityDetails(updated)
            _snackbarMessage.emit(
                if (active) "'${facility.name}' activated and live for bookings." else "'${facility.name}' paused from player listings."
            )
        }
    }

    fun updateOwnerBookingStatus(bookingId: String, newStatus: String) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val res = repository.updateBookingStatus(bookingId, newStatus, user.id)
            res.fold(
                onSuccess = { _snackbarMessage.emit("Booking updated to $newStatus.") },
                onFailure = { err -> _snackbarMessage.emit(err.message ?: "Failed to update booking") }
            )
        }
    }

    fun deleteFacility(facilityId: String) {
        viewModelScope.launch {
            repository.deleteFacility(facilityId)
            if (_selectedFacilityId.value == facilityId) {
                _selectedFacilityId.value = null
            }
            _snackbarMessage.emit("Facility and its unbooked slots removed.")
        }
    }

    fun saveFacility(
        name: String,
        sports: String,
        address: String,
        area: String,
        priceRupees: Long,
        slotDurationMinutes: Int = 60,
        openTime: String,
        closeTime: String,
        amenities: String,
        isIndoor: Boolean,
        contactPhone: String = "",
        description: String,
        imageUrl: String = "",
        isActive: Boolean = true
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val trimmedName = name.trim()
            val editId = _editingFacilityId.value
            if (editId != null) {
                val existing = repository.getFacilitySync(editId)
                if (existing != null) {
                    val updated = existing.copy(
                        name = trimmedName,
                        description = description.trim(),
                        sports = sports.trim(),
                        address = address.trim(),
                        area = area.trim(),
                        pricePerHourPaise = priceRupees * 100L,
                        slotDurationMinutes = slotDurationMinutes,
                        openTime = openTime.trim(),
                        closeTime = closeTime.trim(),
                        amenities = amenities.trim(),
                        isIndoor = isIndoor,
                        contactPhone = contactPhone.ifBlank { existing.contactPhone },
                        imageUrl = imageUrl.trim(),
                        isActive = isActive
                    )
                    repository.updateFacilityDetails(updated)
                    _editingFacilityId.value = null
                    _snackbarMessage.emit("Updated '${updated.name}' successfully!")
                    _currentScreen.value = Screen.OwnerDashboard
                    return@launch
                }
            }

            val isDuplicate = allFacilities.value.any {
                it.ownerId == user.id && it.name.equals(trimmedName, ignoreCase = true)
            }
            if (isDuplicate) {
                _snackbarMessage.emit("A facility named '$trimmedName' already exists in your account.")
                return@launch
            }
            val newFac = FacilityEntity(
                id = "fac_${UUID.randomUUID().toString().take(8)}",
                ownerId = user.id,
                name = trimmedName,
                description = description.trim(),
                sports = sports.trim(),
                address = address.trim(),
                area = area.trim(),
                latitude = 12.9716,
                longitude = 77.5946,
                pricePerHourPaise = priceRupees * 100L,
                slotDurationMinutes = slotDurationMinutes,
                openTime = openTime.trim(),
                closeTime = closeTime.trim(),
                amenities = amenities.trim(),
                isIndoor = isIndoor,
                rating = 5.0f,
                reviewsCount = 0,
                contactPhone = contactPhone.ifBlank { "+91 98765 43210" },
                imageUrl = imageUrl.trim(),
                isActive = isActive
            )
            // Real registration with slot generation across all available dates
            repository.registerFacilityWithSlots(newFac, availableDates)
            _selectedFacilityId.value = newFac.id
            _snackbarMessage.emit("🎉 '${newFac.name}' successfully registered and open for bookings!")
            _currentScreen.value = Screen.OwnerDashboard
        }
    }

    private fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Radius of earth in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(Math.toRadians(lat2))
        val x = cos(Math.toRadians(lat1)) * sin(Math.toRadians(lat2)) -
                sin(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * cos(dLon)
        val brng = Math.toDegrees(atan2(y, x)).toFloat()
        return (brng + 360f) % 360f
    }

    /**
     * Completely purges all stored accounts, ground details, games, slots, and bookings
     * from the database to start fresh with a clean slate.
     */
    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            firebaseAuthManager.signOut()
            _currentUserId.value = ""
            _isLoggedIn.value = false
            _selectedFacilityId.value = null
            _selectedGameId.value = null
            _currentScreen.value = Screen.Auth
            _snackbarMessage.emit("All games, ground details, accounts, and bookings have been purged.")
        }
    }
}
