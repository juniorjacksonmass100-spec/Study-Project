package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.SoundInfo
import com.example.audio.SoundPlayer
import com.example.cloud.CloudVersionInfo
import com.example.data.AppDatabase
import com.example.data.AuthActionResult
import com.example.data.Repository
import com.example.data.model.*
import com.example.notification.NotificationHelper
import com.example.parser.OfflineTimetableParser
import com.example.parser.ParsedTimetableEntry
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppScreen(val title: String, val icon: String) {
    DASHBOARD("Home", "🏠"),
    TIMETABLE("Timetable", "📅"),
    PREPARATION("Preparation", "📝"),
    REMINDERS("Reminders", "🔔"),
    ROUTINE("My Routine", "⏰"),
    CALENDAR("Calendar", "📆"),
    PROGRESS("Progress", "📈"),
    PERSONALISATION("Personalisation", "🎨"),
    SETTINGS("Settings", "⚙️")
}

sealed class AuthUiState {
    data object Idle : AuthUiState()
    data class Loading(val message: String) : AuthUiState()
    data class Info(val message: String) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: Repository = Repository(
        AppDatabase.getInstance(application).appDao(),
        application
    )

    private val _currentScreen = MutableStateFlow(AppScreen.DASHBOARD)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _authUiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _availableUpdate = MutableStateFlow<CloudVersionInfo?>(null)
    val availableUpdate: StateFlow<CloudVersionInfo?> = _availableUpdate.asStateFlow()

    private val _showAdminPortal = MutableStateFlow(false)
    val showAdminPortal: StateFlow<Boolean> = _showAdminPortal.asStateFlow()

    val userProfile: StateFlow<UserProfile> = repository.userProfile
        .map { it ?: UserProfile() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val allTimetables: StateFlow<List<TimetableItem>> = repository.allTimetableItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPreparations: StateFlow<List<PreparationItem>> = repository.allPreparationItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRoutines: StateFlow<List<RoutineItem>> = repository.allRoutineItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReminders: StateFlow<List<ReminderItem>> = repository.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val academicSettings: StateFlow<AcademicNotificationSettings> = repository.academicSettings
        .map { it ?: AcademicNotificationSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AcademicNotificationSettings())

    private val _currentCategory = MutableStateFlow(TimeThemeEngine.getCurrentCategory())
    val currentCategory: StateFlow<TimeCategory> = _currentCategory.asStateFlow()

    val activePalette: StateFlow<TimeThemePalette> = combine(
        userProfile,
        _currentCategory
    ) { profile, category ->
        when (profile.themeMode) {
            "PERMANENT_LIGHT" -> getThemePaletteForTime(category, isDark = false)
            "PERMANENT_DARK" -> getThemePaletteForTime(category, isDark = true)
            else -> {
                val isNightOrDawn = category == TimeCategory.NIGHT || category == TimeCategory.DAWN
                getThemePaletteForTime(category, isDark = isNightOrDawn)
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        getThemePaletteForTime(TimeThemeEngine.getCurrentCategory(), isDark = true)
    )

    private val _currentPlayingSound = MutableStateFlow<String?>(null)
    val currentPlayingSound: StateFlow<String?> = _currentPlayingSound.asStateFlow()

    init {
        // Lightweight clock check every 60s
        viewModelScope.launch {
            while (isActive) {
                _currentCategory.value = TimeThemeEngine.getCurrentCategory()
                delay(60000L)
            }
        }

        // Silent background check for timetable/app updates on launch
        viewModelScope.launch(Dispatchers.IO) {
            checkForUpdatesInternal(manual = false)
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    // --- Authentication & Auto-Provisioning ---
    fun clearAuthStatus() {
        _authUiState.value = AuthUiState.Idle
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authUiState.value = AuthUiState.Error("Please enter both email and password.")
            return
        }
        viewModelScope.launch {
            _authUiState.value = AuthUiState.Loading("Signing you in...")
            when (val result = repository.signIn(email, password)) {
                is AuthActionResult.Success -> {
                    _authUiState.value = AuthUiState.Idle
                    _currentScreen.value = AppScreen.DASHBOARD
                }
                is AuthActionResult.InfoMessage -> {
                    _authUiState.value = AuthUiState.Info(result.message)
                }
                is AuthActionResult.Error -> {
                    _authUiState.value = AuthUiState.Error(result.message)
                }
            }
        }
    }

    fun signUp(
        fullName: String,
        email: String,
        password: String,
        stream: String,
        groupName: String
    ) {
        if (fullName.isBlank()) {
            _authUiState.value = AuthUiState.Error("Please enter your full name.")
            return
        }
        if (email.isBlank() || !email.contains("@")) {
            _authUiState.value = AuthUiState.Error("Please enter a valid email address.")
            return
        }
        if (password.length < 6) {
            _authUiState.value = AuthUiState.Error("Password must be at least 6 characters.")
            return
        }
        viewModelScope.launch {
            _authUiState.value = AuthUiState.Loading("Setting up your $stream ($groupName) timetable...")
            when (val result = repository.signUp(email, password, fullName, stream, groupName)) {
                is AuthActionResult.Success -> {
                    _authUiState.value = AuthUiState.Idle
                    _currentScreen.value = AppScreen.DASHBOARD
                }
                is AuthActionResult.InfoMessage -> {
                    _authUiState.value = AuthUiState.Info(result.message)
                }
                is AuthActionResult.Error -> {
                    _authUiState.value = AuthUiState.Error(result.message)
                }
            }
        }
    }

    fun switchStreamAndGroup(newStream: String, newGroup: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.switchStreamAndGroup(newStream, newGroup)
            _syncMessage.value = "Updated schedule to $newStream • $newGroup"
            _isSyncing.value = false
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            checkForUpdatesInternal(manual = manual)
        }
    }

    private suspend fun checkForUpdatesInternal(manual: Boolean) {
        if (manual) _isSyncing.value = true
        try {
            val info = repository.checkForRemoteUpdates(notifyOnUpdate = !manual)
            if (info != null && info.latestAppVersion > BuildConfig.VERSION_CODE && info.updateUrl.isNotBlank()) {
                _availableUpdate.value = info
            }
            if (manual) {
                val p = repository.getUserProfileSync()
                if (p != null) {
                    repository.provisionTimetableForUser(p.stream, p.groupName, p.accessToken, notifyOnUpdate = false)
                }
                _syncMessage.value = "Your schedule is up to date."
            }
        } catch (_: Exception) {
            if (manual) {
                _syncMessage.value = "Offline mode active. Using saved schedule."
            }
        } finally {
            if (manual) _isSyncing.value = false
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _currentScreen.value = AppScreen.DASHBOARD
        }
    }

    // --- Hidden Admin Portal ---
    fun openAdminPortal() {
        _showAdminPortal.value = true
    }

    fun closeAdminPortal() {
        _showAdminPortal.value = false
        // Refresh local student schedule after admin edits
        checkForUpdates(manual = false)
    }

    // --- Profile & Personalisation ---
    fun updateName(newName: String) {
        viewModelScope.launch {
            repository.saveUserProfile(userProfile.value.copy(name = newName))
        }
    }

    fun setAvatarUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.copyImageToAppStorage(uri, "avatar_${System.currentTimeMillis()}.jpg")
            if (savedPath != null) {
                repository.saveUserProfile(userProfile.value.copy(avatarUri = savedPath))
            }
        }
    }

    fun removeAvatar() {
        viewModelScope.launch {
            repository.saveUserProfile(userProfile.value.copy(avatarUri = null))
        }
    }

    fun setCustomBackground(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.copyImageToAppStorage(uri, "bg_${System.currentTimeMillis()}.jpg")
            if (savedPath != null) {
                repository.saveUserProfile(userProfile.value.copy(customBackgroundUri = savedPath))
            }
        }
    }

    fun setBuiltinBackground(drawableName: String) {
        viewModelScope.launch {
            repository.saveUserProfile(userProfile.value.copy(customBackgroundUri = drawableName))
        }
    }

    fun resetBackgroundToDefault() {
        viewModelScope.launch {
            repository.saveUserProfile(userProfile.value.copy(customBackgroundUri = null))
        }
    }

    fun updateBackgroundEffects(blur: Float, brightness: Float) {
        viewModelScope.launch {
            repository.saveUserProfile(
                userProfile.value.copy(
                    backgroundBlur = blur,
                    backgroundBrightness = brightness
                )
            )
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repository.saveUserProfile(userProfile.value.copy(themeMode = mode))
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            repository.saveUserProfile(userProfile.value.copy(reducedMotion = enabled))
        }
    }

    // --- Timetable ---
    fun addTimetableItem(item: TimetableItem) {
        viewModelScope.launch {
            repository.insertTimetableItem(item)
        }
    }

    fun updateTimetableItem(item: TimetableItem) {
        viewModelScope.launch {
            repository.updateTimetableItem(item)
        }
    }

    fun deleteTimetableItem(item: TimetableItem) {
        viewModelScope.launch {
            repository.deleteTimetableItem(item)
        }
    }

    fun importParsedTimetable(entries: List<ParsedTimetableEntry>) {
        viewModelScope.launch {
            val items = OfflineTimetableParser.toTimetableItems(entries)
            repository.replaceTimetable(items)
        }
    }

    // --- Preparation ---
    fun addPreparation(timetableId: Long, courseCode: String, title: String, category: String) {
        viewModelScope.launch {
            repository.insertPreparationItem(
                PreparationItem(
                    timetableId = timetableId,
                    courseCode = courseCode,
                    title = title,
                    category = category
                )
            )
        }
    }

    fun togglePreparation(item: PreparationItem) {
        viewModelScope.launch {
            repository.togglePreparation(item)
        }
    }

    fun deletePreparation(item: PreparationItem) {
        viewModelScope.launch {
            repository.deletePreparation(item)
        }
    }

    // --- Daily Routine ---
    fun addRoutineItem(
        title: String,
        category: String,
        startTime: String,
        endTime: String,
        priority: String,
        soundKey: String
    ) {
        viewModelScope.launch {
            repository.insertRoutineItem(
                RoutineItem(
                    title = title,
                    category = category,
                    startTime = startTime,
                    endTime = endTime,
                    priority = priority,
                    soundKey = soundKey
                )
            )
        }
    }

    fun toggleRoutine(item: RoutineItem) {
        viewModelScope.launch {
            repository.toggleRoutine(item)
        }
    }

    fun deleteRoutine(item: RoutineItem) {
        viewModelScope.launch {
            repository.deleteRoutineItem(item)
        }
    }

    fun resetDailyRoutines() {
        viewModelScope.launch {
            repository.resetAllRoutines()
        }
    }

    // --- Reminders & Tasks ---
    fun addReminder(
        title: String,
        description: String,
        category: String,
        dueMillis: Long,
        priority: String,
        soundKey: String
    ) {
        viewModelScope.launch {
            repository.insertReminder(
                ReminderItem(
                    title = title,
                    description = description,
                    category = category,
                    dueDateTimeMillis = dueMillis,
                    priority = priority,
                    soundKey = soundKey
                )
            )
        }
    }

    fun toggleReminder(item: ReminderItem) {
        viewModelScope.launch {
            repository.toggleReminder(item)
        }
    }

    fun deleteReminder(item: ReminderItem) {
        viewModelScope.launch {
            repository.deleteReminder(item)
        }
    }

    // --- Academic Notification Settings ---
    fun updateAcademicSettings(settings: AcademicNotificationSettings) {
        viewModelScope.launch {
            repository.saveAcademicSettings(settings)
        }
    }

    fun toggleAutoAcademicNotifications(enabled: Boolean) {
        viewModelScope.launch {
            repository.saveAcademicSettings(
                academicSettings.value.copy(autoAcademicNotificationsEnabled = enabled)
            )
        }
    }

    // --- Audio Playback ---
    fun getAvailableSounds(): List<SoundInfo> {
        return SoundPlayer.getAllAvailableSounds(getApplication())
    }

    fun playSoundPreview(soundKey: String) {
        _currentPlayingSound.value = soundKey
        SoundPlayer.playSound(getApplication(), soundKey)
    }

    fun stopSoundPreview() {
        _currentPlayingSound.value = null
        SoundPlayer.stopSound()
    }

    fun saveCustomAudio(uri: Uri, fileName: String) {
        val soundKey = SoundPlayer.saveCustomAudio(getApplication(), uri, fileName)
        if (soundKey != null) {
            playSoundPreview(soundKey)
        }
    }

    fun sendTestNotification() {
        NotificationHelper.showTestNotification(getApplication())
    }

    suspend fun exportJsonBackup(): String {
        return repository.exportDataToJson()
    }
}
