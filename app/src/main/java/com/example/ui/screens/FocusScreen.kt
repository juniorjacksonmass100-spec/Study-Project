package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundPlayer
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.LocalTimeThemePalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FocusScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val focusState by viewModel.focusUiState.collectAsState()
    val timetables by viewModel.allTimetables.collectAsState()
    val focusSessions by viewModel.allFocusSessions.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    if (focusState.showDndPermissionPrompt) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDndPermissionPrompt() },
            title = { Text("Enable Auto Do Not Disturb 🌙", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = { Text("To automatically silence calls and notifications during your study focus sessions, Timetable Reminder needs permission to manage Do Not Disturb. You only need to grant this once!", color = palette.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissDndPermissionPrompt()
                        try {
                            val intent = android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Grant DND Access", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDndPermissionPrompt() }) {
                    Text("Later", color = palette.textSecondary)
                }
            }
        )
    }

    var showCustomControls by remember { mutableStateOf(false) }
    var customMinutes by remember(focusState.durationMinutes) {
        mutableFloatStateOf(focusState.durationMinutes.coerceIn(5, 120).toFloat())
    }

    val distinctCourses = remember(timetables) {
        timetables
            .distinctBy { it.courseCode.ifBlank { it.courseName }.lowercase() }
            .sortedBy { it.courseName }
    }

    val totalSeconds = (focusState.durationMinutes.coerceAtLeast(1) * 60).toFloat()
    val rawProgress = if (totalSeconds > 0f) {
        (focusState.remainingSeconds / totalSeconds).coerceIn(0f, 1f)
    } else 1f
    val animatedRingProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 350),
        label = "focus_ring_progress"
    )

    val minsLeft = (focusState.remainingSeconds / 60).coerceAtLeast(0)
    val secsLeft = (focusState.remainingSeconds % 60).coerceAtLeast(0)
    val timerDisplay = remember(minsLeft, secsLeft) {
        String.format(Locale.getDefault(), "%02d:%02d", minsLeft, secsLeft)
    }

    val totalCompletedSessions = focusSessions.size
    val totalFocusMinutes = remember(focusSessions) { focusSessions.sumOf { it.durationMinutes } }
    val dateFmt = remember { SimpleDateFormat("EEE, d MMM • HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenBackHeader(
                title = "${strings.focusModeTitle} 🎯",
                subtitle = strings.focusModeSubtitle,
                onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
            )
        }

        // Celebration Banner on completion
        focusState.completedBannerMinutes?.let { completedMins ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF00B894).copy(alpha = 0.18f)),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFF00B894).copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus_completed_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(text = "🎉", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.focusCompletedBanner(completedMins),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.dismissFocusCompletedBanner() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Circular Timer Hero Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_timer_hero_card")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Surface(
                        color = palette.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = focusState.linkedCourseName.ifBlank { strings.focusGeneralStudy },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(210.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 14.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = palette.primary.copy(alpha = 0.15f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(palette.primary, palette.secondary, palette.primary)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedRingProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = timerDisplay,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = when {
                                    focusState.isRunning -> strings.focusRunningStatus
                                    focusState.isPaused -> strings.focusPausedStatus
                                    else -> strings.focusReadyStatus
                                },
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!focusState.isRunning) {
                            Button(
                                onClick = { viewModel.startFocusTimer() },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_start_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (focusState.isPaused) strings.focusResumeButton else strings.focusStartButton,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Button(
                                onClick = { viewModel.pauseFocusTimer() },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.secondary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_pause_button")
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.focusPauseButton, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (focusState.isRunning || focusState.isPaused) {
                            OutlinedButton(
                                onClick = { viewModel.stopFocusTimer() },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFD63031).copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD63031)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_stop_button")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.focusStopButton, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Preset Durations + Custom Minutes
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val timerLocked = focusState.isRunning || focusState.isPaused
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sprintSelected = !showCustomControls && focusState.durationMinutes == 15
                        val pomoSelected = !showCustomControls && focusState.durationMinutes == 25
                        FilterChip(
                            selected = sprintSelected,
                            onClick = {
                                showCustomControls = false
                                viewModel.selectFocusPreset(15, strings.focusPresetSprint)
                            },
                            enabled = !timerLocked,
                            label = { Text(strings.focusPresetSprint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("focus_preset_15")
                        )
                        FilterChip(
                            selected = pomoSelected,
                            onClick = {
                                showCustomControls = false
                                viewModel.selectFocusPreset(25, strings.focusPresetPomodoro)
                            },
                            enabled = !timerLocked,
                            label = { Text(strings.focusPresetPomodoro, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("focus_preset_25")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val deepSelected = !showCustomControls && focusState.durationMinutes == 50
                        FilterChip(
                            selected = deepSelected,
                            onClick = {
                                showCustomControls = false
                                viewModel.selectFocusPreset(50, strings.focusPresetDeep)
                            },
                            enabled = !timerLocked,
                            label = { Text(strings.focusPresetDeep, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("focus_preset_50")
                        )
                        FilterChip(
                            selected = showCustomControls,
                            onClick = {
                                showCustomControls = true
                                viewModel.selectFocusPreset(customMinutes.roundToInt(), strings.focusPresetCustom)
                            },
                            enabled = !timerLocked,
                            label = { Text(strings.focusPresetCustom, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("focus_preset_custom")
                        )
                    }

                    AnimatedVisibility(visible = showCustomControls && !timerLocked) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.focusCustomMinutesLabel(customMinutes.roundToInt()),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val next = (customMinutes.roundToInt() - 5).coerceIn(5, 120)
                                        customMinutes = next.toFloat()
                                        viewModel.selectFocusPreset(next, strings.focusPresetCustom)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("-5")
                                }
                                Slider(
                                    value = customMinutes,
                                    onValueChange = {
                                        customMinutes = it
                                        viewModel.selectFocusPreset(it.roundToInt(), strings.focusPresetCustom)
                                    },
                                    valueRange = 5f..120f,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val next = (customMinutes.roundToInt() + 5).coerceIn(5, 120)
                                        customMinutes = next.toFloat()
                                        viewModel.selectFocusPreset(next, strings.focusPresetCustom)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("+5")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Link to Course (Optional)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.focusLinkCourseLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val generalSelected = focusState.linkedCourseCode.isBlank() && focusState.linkedCourseName.isBlank()
                            FilterChip(
                                selected = generalSelected,
                                onClick = { viewModel.setFocusCourse("", "") },
                                label = { Text(strings.focusGeneralStudy, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        items(distinctCourses, key = { it.id }) { item ->
                            val code = item.courseCode.ifBlank { item.courseName }
                            val selected = focusState.linkedCourseName == item.courseName &&
                                focusState.linkedCourseCode == code
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setFocusCourse(code, item.courseName) },
                                label = {
                                    Text(
                                        text = if (item.courseCode.isNotBlank() && !item.courseCode.equals(item.courseName, true)) {
                                            "${item.courseCode} • ${item.courseName}"
                                        } else item.courseName,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // Focus Audio Mode + Ambient Track Selector
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.focusSoundModeLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    val modes = listOf(
                        "CHIME" to strings.focusSoundChimeOnly,
                        "AMBIENT_AND_CHIME" to strings.focusSoundAmbientAndChime,
                        "VIBRATE_ONLY" to strings.focusSoundVibrateOnly
                    )
                    modes.forEach { (modeKey, modeLabel) ->
                        val isSelected = focusState.soundMode == modeKey
                        Surface(
                            color = if (isSelected) palette.primary.copy(alpha = 0.14f) else palette.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) palette.primary else palette.cardBorder.copy(alpha = 0.25f)
                            ),
                            onClick = { viewModel.setFocusSoundMode(modeKey) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = when (modeKey) {
                                        "AMBIENT_AND_CHIME" -> Icons.Default.MusicNote
                                        "VIBRATE_ONLY" -> Icons.Default.Vibration
                                        else -> Icons.Default.NotificationsActive
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) palette.primary else palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = modeLabel,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) palette.primary else palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = focusState.soundMode == "AMBIENT_AND_CHIME") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.focusAmbientTrackLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(SoundPlayer.FOCUS_AMBIENT_KEYS) { key ->
                                    val soundName = SoundPlayer.BUILT_IN_SOUNDS.find { it.key == key }?.displayName ?: key
                                    val selected = focusState.ambientSoundKey == key
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            viewModel.setFocusAmbientSoundKey(key)
                                            viewModel.playSoundPreview(key)
                                        },
                                        label = { Text(soundName, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.primary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Focus History Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.focusRecentSessionsTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = strings.focusStatsSummary(totalCompletedSessions, totalFocusMinutes),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary
                        )
                    }

                    if (focusSessions.isEmpty()) {
                        Text(
                            text = strings.focusNoSessionsYet,
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            lineHeight = 18.sp
                        )
                    } else {
                        focusSessions.take(6).forEach { session ->
                            Surface(
                                color = palette.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = null,
                                            tint = palette.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.courseName.ifBlank { strings.focusGeneralStudy },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${session.modeLabel} • ${dateFmt.format(Date(session.completedAtMillis))}",
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Surface(
                                        color = Color(0xFF00B894).copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "${session.durationMinutes} ${strings.focusMinutesUnit}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF00B894),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
