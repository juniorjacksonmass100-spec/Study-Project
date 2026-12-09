package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloud.TimetableSyncWorker
import com.example.data.AppReleaseCatalog
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.notification.AlarmScheduler
import com.example.notification.NotificationHelper
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.DailyStreakCelebrationDialog
import com.example.ui.components.LectureCheckInDialog
import com.example.ui.components.StudySyncBackground
import com.example.ui.screens.*
import com.example.ui.theme.StudySyncTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var latestIntentState by mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        latestIntentState = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        latestIntentState = intent
        enableEdgeToEdge()

        NotificationHelper.createNotificationChannels(this)

        TimetableSyncWorker.schedulePeriodicSync(applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            AlarmScheduler.rescheduleAll(applicationContext)
        }

        setContent {
            val viewModel: MainViewModel = viewModel()
            val palette by viewModel.activePalette.collectAsState()
            val profile by viewModel.userProfile.collectAsState()
            val currentScreen by viewModel.currentScreen.collectAsState()
            val showAdminPortal by viewModel.showAdminPortal.collectAsState()
            val availableUpdate by viewModel.availableUpdate.collectAsState()
            val appReleases by viewModel.appReleases.collectAsState()
            val pendingCheckIn by viewModel.pendingLectureCheckIn.collectAsState()
            val pendingStreakCelebration by viewModel.pendingStreakCelebration.collectAsState()
            val currentIntent = latestIntentState

            val appStrings = remember(profile.language) { stringsFor(profile.language) }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDailyStates()
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ -> }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            LaunchedEffect(currentIntent) {
                val action = currentIntent?.action
                when (action) {
                    com.example.receiver.NotificationActionReceiver.ACTION_FOCUS_PAUSE -> {
                        viewModel.pauseFocusTimer()
                        currentIntent?.action = null
                        latestIntentState = null
                    }
                    com.example.receiver.NotificationActionReceiver.ACTION_FOCUS_RESUME -> {
                        viewModel.startFocusTimer()
                        currentIntent?.action = null
                        latestIntentState = null
                    }
                    com.example.receiver.NotificationActionReceiver.ACTION_FOCUS_STOP -> {
                        viewModel.stopFocusTimer()
                        currentIntent?.action = null
                        latestIntentState = null
                    }
                }

                val courseName = currentIntent?.getStringExtra(NotificationHelper.EXTRA_CHECKIN_COURSE_NAME)
                if (!courseName.isNullOrBlank()) {
                    val courseCode = currentIntent.getStringExtra(NotificationHelper.EXTRA_CHECKIN_COURSE_CODE).orEmpty()
                    val sessionType = currentIntent.getStringExtra(NotificationHelper.EXTRA_CHECKIN_SESSION_TYPE) ?: "Lecture"
                    viewModel.openLectureCheckIn(
                        courseCode = courseCode,
                        courseName = courseName,
                        sessionType = sessionType
                    )
                    currentIntent.removeExtra(NotificationHelper.EXTRA_CHECKIN_COURSE_NAME)
                    latestIntentState = null
                }

                if (currentIntent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_NEWS, false) == true) {
                    viewModel.navigateTo(AppScreen.DASHBOARD)
                    viewModel.requestOpenNewsSheet()
                    currentIntent.removeExtra(NotificationHelper.EXTRA_OPEN_NEWS)
                    latestIntentState = null
                }

                if (currentIntent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_ASSIGNMENTS, false) == true) {
                    viewModel.navigateTo(AppScreen.ASSIGNMENTS)
                    currentIntent.removeExtra(NotificationHelper.EXTRA_OPEN_ASSIGNMENTS)
                    latestIntentState = null
                }
            }

            CompositionLocalProvider(LocalAppStrings provides appStrings) {
                StudySyncTheme(palette = palette) {
                    StudySyncBackground(profile = profile) {
                        if (!profile.isLoggedIn) {
                            AuthScreen(
                                viewModel = viewModel,
                                onRequestAdminPortal = { viewModel.openAdminPortal() }
                            )
                        } else {
                            BackHandler(enabled = currentScreen != AppScreen.DASHBOARD) {
                                viewModel.navigateTo(AppScreen.DASHBOARD)
                            }

                            Scaffold(
                                containerColor = Color.Transparent
                            ) { _ ->
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AnimatedContent(
                                        targetState = currentScreen,
                                        transitionSpec = {
                                            fadeIn(animationSpec = tween(160)) togetherWith
                                                fadeOut(animationSpec = tween(160))
                                        },
                                        label = "screen_transition"
                                    ) { screen ->
                                        when (screen) {
                                            AppScreen.DASHBOARD -> DashboardScreen(viewModel = viewModel)
                                            AppScreen.FOCUS -> FocusScreen(viewModel = viewModel)
                                            AppScreen.TIMETABLE -> TimetableScreen(viewModel = viewModel)
                                            AppScreen.ASSIGNMENTS -> AssignmentsScreen(viewModel = viewModel)
                                            AppScreen.REMINDERS -> RemindersScreen(viewModel = viewModel)
                                            AppScreen.ROUTINE -> RoutineScreen(viewModel = viewModel)
                                            AppScreen.CALENDAR -> CalendarScreen(viewModel = viewModel)
                                            AppScreen.PROGRESS -> ProgressScreen(viewModel = viewModel)
                                            AppScreen.PERSONALISATION -> PersonalisationScreen(viewModel = viewModel)
                                            AppScreen.SETTINGS -> SettingsScreen(viewModel = viewModel)
                                        }
                                    }
                                }
                            }
                        }

                        if (showAdminPortal) {
                            AdminPortalDialog(
                                viewModel = viewModel,
                                onDismiss = { viewModel.closeAdminPortal() }
                            )
                        }

                        pendingCheckIn?.let { target ->
                            LectureCheckInDialog(
                                target = target,
                                onDismiss = { viewModel.dismissLectureCheckIn() },
                                onSubmit = { rating, note ->
                                    viewModel.submitLectureCheckIn(rating = rating, note = note)
                                }
                            )
                        }

                        if (profile.isLoggedIn && pendingCheckIn == null && !showAdminPortal) {
                            pendingStreakCelebration?.let { streakOutcome ->
                                DailyStreakCelebrationDialog(
                                    outcome = streakOutcome,
                                    reducedMotion = profile.reducedMotion,
                                    onDismiss = { viewModel.dismissStreakCelebration() }
                                )
                            }
                        }

                        availableUpdate?.let { update ->
                            val isMandatoryMigration = update.minAppVersion > BuildConfig.VERSION_CODE
                            val matchingRelease = appReleases.firstOrNull { it.versionCode == update.latestAppVersion }
                            val versionLabel = matchingRelease?.versionName
                                ?.takeIf { it.isNotBlank() }
                                ?: update.latestAppVersion.toString()
                            val cleanReleaseSummary = matchingRelease?.changesSummary?.takeIf {
                                it.isNotBlank() &&
                                    !it.contains("DraftTHREE", ignoreCase = true) &&
                                    !it.contains("Draft 3", ignoreCase = true)
                            }
                            val cleanUpdateSummary = update.changeSummary.takeIf {
                                it.isNotBlank() &&
                                    !it.contains("DraftTHREE", ignoreCase = true) &&
                                    !it.contains("Draft 3", ignoreCase = true) &&
                                    !it.contains("Timetable (", ignoreCase = true)
                            }
                            AlertDialog(
                                onDismissRequest = {
                                    if (!isMandatoryMigration) viewModel.dismissUpdateDialog()
                                },
                                properties = DialogProperties(
                                    dismissOnBackPress = !isMandatoryMigration,
                                    dismissOnClickOutside = !isMandatoryMigration
                                ),
                                title = {
                                    Text(
                                        text = if (isMandatoryMigration) {
                                            "${appStrings.playMigrationTitle} 🚀"
                                        } else {
                                            "${appStrings.updatesRecommendedTitle(versionLabel)} ✨"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (isMandatoryMigration) {
                                            appStrings.playMigrationBody
                                        } else {
                                            cleanReleaseSummary
                                                ?: cleanUpdateSummary
                                                ?: if (appStrings.languageCode == "sw") {
                                                    "Toleo jipya la Kumbusho la Ratiba linapatikana Google Play. Gusa Sasisha Sasa kusasisha au Baadaye kuendelea."
                                                } else {
                                                    "A new update for Timetable Reminder is available on Google Play. Tap Update Now to continue or Later to dismiss."
                                                }
                                        },
                                        color = palette.textSecondary
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            val playUrl = AppReleaseCatalog.resolvePlayStoreUpdateUrl(update.updateUrl)
                                            val targetUri = if (playUrl == AppReleaseCatalog.PLAY_STORE_URL) {
                                                Uri.parse(AppReleaseCatalog.PLAY_MARKET_URI)
                                            } else {
                                                Uri.parse(playUrl)
                                            }
                                            try {
                                                startActivity(Intent(Intent.ACTION_VIEW, targetUri))
                                            } catch (_: Exception) {
                                                try {
                                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(playUrl)))
                                                } catch (_: Exception) {}
                                            }
                                            if (!isMandatoryMigration) {
                                                viewModel.dismissUpdateDialog()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                                    ) {
                                        Text(
                                            text = if (isMandatoryMigration) {
                                                appStrings.playMigrationCta
                                            } else {
                                                appStrings.updatesUpdateNow
                                            },
                                            color = Color.White
                                        )
                                    }
                                },
                                dismissButton = if (!isMandatoryMigration) {
                                    {
                                        TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                                            Text(appStrings.updatesLater, color = palette.textSecondary)
                                        }
                                    }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
