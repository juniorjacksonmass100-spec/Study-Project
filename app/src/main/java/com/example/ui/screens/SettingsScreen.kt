package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.BuildConfig
import com.example.audio.SoundInfo
import com.example.notification.AlarmScheduler
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.CascadingProgramSelector
import com.example.ui.components.DeveloperContactCard
import com.example.ui.components.ScreenBackHeader
import com.example.ui.components.resolveSelectionFromProfile
import com.example.ui.theme.LocalTimeThemePalette
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalTimeThemePalette.current
    val academicSettings by viewModel.academicSettings.collectAsState()
    val profile by viewModel.userProfile.collectAsState()
    val programs by viewModel.allPrograms.collectAsState()
    val currentPlayingSound by viewModel.currentPlayingSound.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()

    var versionTapCount by remember { mutableIntStateOf(0) }
    var showSwitchGroupDialog by remember { mutableStateOf(false) }
    var reliability by remember { mutableStateOf(AlarmScheduler.getReliabilityStatus(context)) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        reliability = AlarmScheduler.getReliabilityStatus(context)
    }

    val availableSounds = remember { viewModel.getAvailableSounds() }

    LaunchedEffect(syncMessage) {
        if (syncMessage != null) {
            Toast.makeText(context, syncMessage, Toast.LENGTH_SHORT).show()
            viewModel.clearSyncMessage()
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.saveCustomAudio(uri, "custom_audio_${System.currentTimeMillis()}.mp3")
            Toast.makeText(context, "Custom audio saved to local storage!", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenBackHeader(
                title = "Settings & Controls ⚙️",
                subtitle = "Notification engine, audio management and system options",
                onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
            )
        }

        // 1. MASTER TOGGLE: AUTOMATIC ACADEMIC NOTIFICATIONS
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (academicSettings.autoAcademicNotificationsEnabled)
                        palette.primaryContainer.copy(alpha = 0.85f)
                    else palette.cardBackground
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AUTOMATIC ACADEMIC NOTIFICATIONS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (academicSettings.autoAcademicNotificationsEnabled)
                                    palette.onPrimaryContainer else palette.textPrimary
                            )
                            Text(
                                text = if (academicSettings.autoAcademicNotificationsEnabled)
                                    "Actively scheduling punctual alarms for lectures & tutorials"
                                else "Automatic academic notifications are stopped",
                                fontSize = 12.sp,
                                color = if (academicSettings.autoAcademicNotificationsEnabled)
                                    palette.onPrimaryContainer.copy(alpha = 0.8f) else palette.textSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        Switch(
                            checked = academicSettings.autoAcademicNotificationsEnabled,
                            onCheckedChange = { viewModel.toggleAutoAcademicNotifications(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.primary
                            ),
                            modifier = Modifier.testTag("toggle_auto_academic_notifications")
                        )
                    }

                    // Granular Timing Checkboxes
                    if (academicSettings.autoAcademicNotificationsEnabled) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider(color = palette.onPrimaryContainer.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Notification Timing Options",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.onPrimaryContainer
                        )

                        TimingToggleRow(
                            label = "Previous evening at 7:00 PM",
                            subtext = "Get tomorrow's lecture overview & preparation reminder",
                            checked = academicSettings.notifyPreviousEvening,
                            onCheckedChange = {
                                viewModel.updateAcademicSettings(academicSettings.copy(notifyPreviousEvening = it))
                            },
                            textColor = palette.onPrimaryContainer
                        )

                        TimingToggleRow(
                            label = "Morning of the class at 7:00 AM",
                            subtext = "Wake up with today's classes and lecture room venues",
                            checked = academicSettings.notifyDayMorning,
                            onCheckedChange = {
                                viewModel.updateAcademicSettings(academicSettings.copy(notifyDayMorning = it))
                            },
                            textColor = palette.onPrimaryContainer
                        )

                        TimingToggleRow(
                            label = "1 Hour before class starts",
                            subtext = "Pack materials and head to university",
                            checked = academicSettings.notifyOneHourBefore,
                            onCheckedChange = {
                                viewModel.updateAcademicSettings(academicSettings.copy(notifyOneHourBefore = it))
                            },
                            textColor = palette.onPrimaryContainer
                        )

                        TimingToggleRow(
                            label = "30 Minutes before class starts",
                            subtext = "Walk into venue / lecture hall",
                            checked = academicSettings.notifyThirtyMinBefore,
                            onCheckedChange = {
                                viewModel.updateAcademicSettings(academicSettings.copy(notifyThirtyMinBefore = it))
                            },
                            textColor = palette.onPrimaryContainer
                        )

                        TimingToggleRow(
                            label = "At starting time",
                            subtext = "Class is starting now prompt",
                            checked = academicSettings.notifyAtStartTime,
                            onCheckedChange = {
                                viewModel.updateAcademicSettings(academicSettings.copy(notifyAtStartTime = it))
                            },
                            textColor = palette.onPrimaryContainer
                        )

                        TimingToggleRow(
                            label = "After lecture ends (Check-in)",
                            subtext = "Ask \"How was the lecture?\" when a session finishes",
                            checked = academicSettings.notifyAfterLectureEnd,
                            onCheckedChange = {
                                viewModel.updateAcademicSettings(academicSettings.copy(notifyAfterLectureEnd = it))
                            },
                            textColor = palette.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // 2. Real Native Notification Testing
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Real Android Notification Verification",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Trigger a real Android system notification right now to verify lock-screen and shade behavior.",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )

                    Button(
                        onClick = {
                            viewModel.sendTestNotification()
                            Toast.makeText(context, "Test Notification Sent to System Shade!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        modifier = Modifier.fillMaxWidth().testTag("button_test_notification")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Test Notification Now 🔔", color = Color.White)
                    }
                }
            }
        }

        // 2b. Notification Reliability & Zero-Delay Persistence Diagnostics (Settings only)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_notification_reliability")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Zero-Delay Notification Engine",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (reliability.allOptimal)
                                    "All exact alarm & background protections are active"
                                else
                                    "Enable recommended system settings to eliminate delays",
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }
                        Surface(
                            color = if (reliability.allOptimal) Color(0xFF00B894).copy(alpha = 0.16f)
                            else Color(0xFFE17055).copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (reliability.allOptimal) "OPTIMAL" else "CHECK",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (reliability.allOptimal) Color(0xFF00B894) else Color(0xFFD63031),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    ReliabilityStatusRow(
                        title = "System Notifications",
                        subtitle = "Allows instant lecture & admin news alerts",
                        isGranted = reliability.notificationsEnabled,
                        actionLabel = "Enable",
                        onAction = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            } else {
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}")
                                )
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        }
                    )

                    ReliabilityStatusRow(
                        title = "Exact Alarm Precision",
                        subtitle = "Fires lecture alerts on the exact minute without Doze batching",
                        isGranted = reliability.exactAlarmsAllowed,
                        actionLabel = "Allow",
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:${context.packageName}")
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                        }
                    )

                    ReliabilityStatusRow(
                        title = "Unrestricted Battery Usage",
                        subtitle = "Prevents phone battery savers from pausing alarms",
                        isGranted = reliability.batteryUnrestricted,
                        actionLabel = "Unrestrict",
                        onAction = {
                            val optIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            val fallbackIntent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            )
                            try {
                                context.startActivity(optIntent)
                            } catch (_: Exception) {
                                try {
                                    context.startActivity(fallbackIntent)
                                } catch (_: Exception) {}
                            }
                        }
                    )
                }
            }
        }

        // 3. Audio & Sound Management Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Playable Built-in & Custom Audio 🎵",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = palette.textPrimary
                        )

                        FilledTonalButton(
                            onClick = { audioPickerLauncher.launch("audio/*") },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Upload MP3", fontSize = 11.sp)
                        }
                    }

                    Text(
                        text = "Tap any sound below to listen to its real audio waveform.",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                    )

                    availableSounds.forEach { sound ->
                        val isPlaying = currentPlayingSound == sound.key
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isPlaying) palette.primary.copy(alpha = 0.15f)
                                    else palette.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isPlaying) {
                                        viewModel.stopSoundPreview()
                                    } else {
                                        viewModel.playSoundPreview(sound.key)
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Stop",
                                    tint = palette.primary
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sound.displayName,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = sound.description,
                                    fontSize = 11.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Sound Assignment Preferences
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Sound Assignments",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Assign distinct melodic chimes for different academic categories.",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    SoundSelectorRow(
                        label = "Lectures Sound",
                        currentSoundKey = academicSettings.lectureSoundKey,
                        sounds = availableSounds,
                        onSelect = { viewModel.updateAcademicSettings(academicSettings.copy(lectureSoundKey = it)) },
                        palette = palette
                    )

                    SoundSelectorRow(
                        label = "Tutorials Sound",
                        currentSoundKey = academicSettings.tutorialSoundKey,
                        sounds = availableSounds,
                        onSelect = { viewModel.updateAcademicSettings(academicSettings.copy(tutorialSoundKey = it)) },
                        palette = palette
                    )

                    SoundSelectorRow(
                        label = "Assignments Sound",
                        currentSoundKey = academicSettings.assignmentSoundKey,
                        sounds = availableSounds,
                        onSelect = { viewModel.updateAcademicSettings(academicSettings.copy(assignmentSoundKey = it)) },
                        palette = palette
                    )

                    SoundSelectorRow(
                        label = "Personal Reminders Sound",
                        currentSoundKey = academicSettings.personalSoundKey,
                        sounds = availableSounds,
                        onSelect = { viewModel.updateAcademicSettings(academicSettings.copy(personalSoundKey = it)) },
                        palette = palette
                    )
                }
            }
        }

        // 5. Theme Mode & Reduced Motion
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Appearance & Motion",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "AUTO_TIME" to "Auto Time 🌅",
                            "PERMANENT_LIGHT" to "Light ☀️",
                            "PERMANENT_DARK" to "Dark 🌙"
                        ).forEach { (mode, label) ->
                            val isSelected = profile.themeMode == mode
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reduced Motion",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Disables background atmospheric particles & transitions",
                                fontSize = 11.sp,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = profile.reducedMotion,
                            onCheckedChange = { viewModel.setReducedMotion(it) }
                        )
                    }
                }
            }
        }

        // 6. Offline Backup & Data Export
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Offline Backup & Local Export",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "100% offline local SQLite storage. You can export all your timetables, checklists and routine data to JSON.",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )

                    Button(
                        onClick = {
                            scope.launch {
                                val json = viewModel.exportJsonBackup()
                                Toast.makeText(context, "Exported successfully (${json.length} bytes)", Toast.LENGTH_LONG).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Local JSON Backup", color = Color.White)
                    }
                }
            }
        }

        // 7. Academic Group, Schedule Sync & Account
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Academic Group & Account",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    )
                    val grpText = if (profile.groupName == "ALL") "All" else "Group ${profile.groupName.removePrefix("G")}"
                    val accountLabel = profile.phoneNumber.ifBlank { profile.email }.ifBlank { "Active Session" }
                    Text(
                        text = "${profile.university} (${profile.campus}) • ${profile.stream} • $grpText ($accountLabel)",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSwitchGroupDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Change Group", fontSize = 12.sp, maxLines = 1)
                        }
                        Button(
                            onClick = { viewModel.checkForUpdates(manual = true) },
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (isSyncing) "Updating..." else "Check Updates",
                                fontSize = 12.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.signOut() },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFD63031).copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD63031)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Developer WhatsApp Card + Subtle Version Footer (5-tap version for Admin Portal)
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DeveloperContactCard()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            versionTapCount++
                            if (versionTapCount >= 5) {
                                versionTapCount = 0
                                viewModel.openAdminPortal()
                            }
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Timetable Reminder • v${BuildConfig.VERSION_NAME}",
                        fontSize = 11.sp,
                        color = palette.textSecondary.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }

    if (showSwitchGroupDialog) {
        var selection by remember(profile, programs) {
            mutableStateOf(resolveSelectionFromProfile(programs, profile))
        }

        AlertDialog(
            onDismissRequest = { showSwitchGroupDialog = false },
            title = {
                Text("Switch Academic Programme", fontWeight = FontWeight.Bold, color = palette.textPrimary)
            },
            text = {
                Box(modifier = Modifier.heightIn(max = 420.dp)) {
                    CascadingProgramSelector(
                        programs = programs,
                        selection = selection,
                        onSelectionChange = { selection = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.switchProgramSelection(
                            university = selection.university,
                            campus = selection.campus,
                            course = selection.course,
                            yearLevel = selection.yearLevel,
                            newStream = selection.stream,
                            newGroup = selection.groupName
                        )
                        showSwitchGroupDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Apply Schedule", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSwitchGroupDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun TimingToggleRow(
    label: String,
    subtext: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = textColor)
            Text(text = subtext, fontSize = 11.sp, color = textColor.copy(alpha = 0.75f))
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SoundSelectorRow(
    label: String,
    currentSoundKey: String,
    sounds: List<SoundInfo>,
    onSelect: (String) -> Unit,
    palette: com.example.ui.theme.TimeThemePalette
) {
    var expanded by remember { mutableStateOf(false) }
    val currentSoundName = sounds.find { it.key == currentSoundKey }?.displayName ?: "Selected Sound"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(text = label, fontSize = 13.sp, color = palette.textPrimary)
        Box {
            FilledTonalButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(text = currentSoundName, fontSize = 12.sp)
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                sounds.forEach { s ->
                    DropdownMenuItem(
                        text = { Text(s.displayName, fontSize = 13.sp) },
                        onClick = {
                            onSelect(s.key)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReliabilityStatusRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (isGranted) Color(0xFF00B894) else Color(0xFFE17055),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = palette.textSecondary
                )
            }
        }
        if (isGranted) {
            Text(
                text = "Active",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00B894)
            )
        } else {
            FilledTonalButton(
                onClick = onAction,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Text(actionLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
