package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.theme.LocalTimeThemePalette

@Composable
fun ProgressScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val timetables by viewModel.allTimetables.collectAsState()
    val preparations by viewModel.allPreparations.collectAsState()
    val reminders by viewModel.allReminders.collectAsState()
    val routines by viewModel.allRoutines.collectAsState()
    val checkIns by viewModel.allLectureCheckIns.collectAsState()

    val completedPreps = preparations.count { it.isCompleted }
    val totalPreps = preparations.size
    val prepPercentage = if (totalPreps > 0) (completedPreps * 100 / totalPreps) else 100

    val completedTasks = reminders.count { it.isCompleted }
    val totalTasks = reminders.size
    val taskPercentage = if (totalTasks > 0) (completedTasks * 100 / totalTasks) else 100

    val completedRoutines = routines.count { it.isCompleted }
    val totalRoutines = routines.size
    val routinePercentage = if (totalRoutines > 0) (completedRoutines * 100 / totalRoutines) else 100

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Academic Progress 📈",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "Weekly preparedness, routine habits & task completion",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        // Overall Readiness Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.primaryContainer.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(palette.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${(prepPercentage + taskPercentage) / 2}%",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Semester Readiness",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.onPrimaryContainer
                        )
                        Text(
                            text = "Based on preparation checklists, routine activities, and completed course assignments.",
                            fontSize = 12.sp,
                            color = palette.onPrimaryContainer.copy(alpha = 0.8f),
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        // Detailed Metrics
        item {
            Text(
                text = "Detailed Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }

        item {
            MetricProgressCard(
                title = "Lecture & Tutorial Preparation",
                current = completedPreps,
                total = totalPreps,
                percentage = prepPercentage,
                icon = "🎒",
                palette = palette
            )
        }

        item {
            MetricProgressCard(
                title = "Assignments & Deadlines",
                current = completedTasks,
                total = totalTasks,
                percentage = taskPercentage,
                icon = "📋",
                palette = palette
            )
        }

        item {
            MetricProgressCard(
                title = "Daily Routine & Wellness",
                current = completedRoutines,
                total = totalRoutines,
                percentage = routinePercentage,
                icon = "⏰",
                palette = palette
            )
        }

        // Post-Lecture Check-Ins & Reflections
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Lecture Check-Ins 💬",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${checkIns.size} logged",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary
                        )
                    }

                    if (checkIns.isEmpty()) {
                        Text(
                            text = "After a lecture ends, tap the check-in notification (or tap Check In on a finished class on Home) to log how the session went.",
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            lineHeight = 17.sp
                        )
                    } else {
                        val greatCount = checkIns.count { it.rating == "Great" }
                        val okayCount = checkIns.count { it.rating == "Okay" }
                        val toughCount = checkIns.count { it.rating == "Tough" }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = palette.primary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "🔥 $greatCount Great",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = palette.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "🙂 $okayCount Okay",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = Color(0xFFFF7675).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "😕 $toughCount Tough",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }

                        checkIns.take(4).forEach { entry ->
                            val badge = when (entry.rating) {
                                "Great" -> "🔥 Great"
                                "Okay" -> "🙂 Okay"
                                else -> "😕 Tough"
                            }
                            Surface(
                                color = palette.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = entry.courseName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = badge,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.primary
                                        )
                                    }
                                    if (entry.note.isNotBlank()) {
                                        Text(
                                            text = entry.note,
                                            fontSize = 11.sp,
                                            color = palette.textSecondary,
                                            modifier = Modifier.padding(top = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Motivational Quote Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "⭐ Daily Academic Wisdom",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "“Success is the sum of small efforts, repeated day in and day out. Punctual preparation before lectures turns stress into confidence.”",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricProgressCard(
    title: String,
    current: Int,
    total: Int,
    percentage: Int,
    icon: String,
    palette: com.example.ui.theme.TimeThemePalette
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = icon, fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = "$current / $total ($percentage%)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = palette.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { (percentage / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = palette.primary,
                trackColor = palette.primary.copy(alpha = 0.2f)
            )
        }
    }
}
