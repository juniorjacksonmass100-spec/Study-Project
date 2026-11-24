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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloud.TimetableSyncWorker
import com.example.notification.AlarmScheduler
import com.example.notification.NotificationHelper
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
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

        // Create notification channels for academic, routine, and reminder notifications
        NotificationHelper.createNotificationChannels(this)

        // Schedule periodic background sync and reschedule local alarms off the main thread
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
            val pendingCheckIn by viewModel.pendingLectureCheckIn.collectAsState()
            val currentIntent = latestIntentState

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ -> }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            LaunchedEffect(currentIntent) {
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
                }
            }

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
                                        AppScreen.TIMETABLE -> TimetableScreen(viewModel = viewModel)
                                        AppScreen.PREPARATION -> PreparationScreen(viewModel = viewModel)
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

                    // Hidden Administrator Portal (accessible only via secret trigger + PIN)
                    if (showAdminPortal) {
                        AdminPortalDialog(
                            viewModel = viewModel,
                            onDismiss = { viewModel.closeAdminPortal() }
                        )
                    }

                    // Smart Post-Lecture Check-In Dialog ("How was the lecture?")
                    pendingCheckIn?.let { target ->
                        LectureCheckInDialog(
                            target = target,
                            onDismiss = { viewModel.dismissLectureCheckIn() },
                            onSubmit = { rating, note ->
                                viewModel.submitLectureCheckIn(rating = rating, note = note)
                            }
                        )
                    }

                    // In-App Update Notification when a newer APK build is published
                    availableUpdate?.let { update ->
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissUpdateDialog() },
                            title = {
                                Text("Update Available ✨", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            },
                            text = {
                                Text(
                                    text = update.changeSummary.ifBlank {
                                        "A newer version of Timetable Reminder is available with improvements and new features."
                                    },
                                    color = palette.textSecondary
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val parsedUri = runCatching { Uri.parse(update.updateUrl.trim()) }.getOrNull()
                                        val isSafeWebUrl = parsedUri != null &&
                                            parsedUri.scheme?.lowercase() in setOf("http", "https") &&
                                            !parsedUri.host.isNullOrBlank()
                                        if (isSafeWebUrl) {
                                            try {
                                                startActivity(Intent(Intent.ACTION_VIEW, parsedUri))
                                            } catch (_: Exception) {}
                                        }
                                        viewModel.dismissUpdateDialog()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                                ) {
                                    Text("Update Now", color = Color.White)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                                    Text("Later", color = palette.textSecondary)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
