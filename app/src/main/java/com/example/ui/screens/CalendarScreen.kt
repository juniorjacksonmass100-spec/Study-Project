package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.LocalTimeThemePalette
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CalendarScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"

    val timetables by viewModel.allTimetables.collectAsState()
    val reminders by viewModel.allReminders.collectAsState()
    val assignments by viewModel.allAssignments.collectAsState()

    var currentCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }

    val locale = remember(isSw) {
        if (isSw) Locale.forLanguageTag("sw-TZ") else Locale.getDefault()
    }
    val monthFormatter = remember(locale) { SimpleDateFormat("MMMM yyyy", locale) }
    val selectedDateFormatter = remember(locale) { SimpleDateFormat("EEEE, d MMMM yyyy", locale) }
    val timeFormatter = remember(locale) { SimpleDateFormat("HH:mm", locale) }
    val monthFormat = remember(currentCalendar.timeInMillis, monthFormatter) {
        monthFormatter.format(currentCalendar.time)
    }

    // Generate days of current month
    val daysInMonth = remember(currentCalendar.get(Calendar.MONTH), currentCalendar.get(Calendar.YEAR)) {
        val cal = currentCalendar.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sunday=1, Monday=2
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val list = mutableListOf<Int?>()
        val offset = (firstDayOfWeek + 5) % 7
        repeat(offset) { list.add(null) }
        for (i in 1..maxDays) { list.add(i) }
        list
    }

    val weekdaysWithClasses = remember(timetables) {
        timetables.map { it.dayOfWeek }.toSet()
    }

    // Map "YYYY-MM-DD" -> count of active/all reminders on that day
    val reminderDateKeys = remember(reminders, assignments) {
        val remKeys = reminders.filter { !it.isCompleted }.map { rem ->
            val c = Calendar.getInstance().apply { timeInMillis = rem.dueDateTimeMillis }
            "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH)}-${c.get(Calendar.DAY_OF_MONTH)}"
        }
        val asgKeys = assignments.filter { !it.isCompleted }.map { asg ->
            val c = Calendar.getInstance().apply { timeInMillis = asg.dueDateTimeMillis }
            "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH)}-${c.get(Calendar.DAY_OF_MONTH)}"
        }
        (remKeys + asgKeys).toSet()
    }

    val selectedDayOfWeek = remember(selectedDate.timeInMillis) {
        when (selectedDate.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    val selectedDayClasses by remember(timetables, selectedDayOfWeek) {
        derivedStateOf {
            timetables.filter { it.dayOfWeek == selectedDayOfWeek }.sortedBy { it.startTime }
        }
    }

    val selectedDayReminders by remember(reminders, selectedDate.timeInMillis) {
        derivedStateOf {
            val targetYear = selectedDate.get(Calendar.YEAR)
            val targetMonth = selectedDate.get(Calendar.MONTH)
            val targetDay = selectedDate.get(Calendar.DAY_OF_MONTH)
            reminders.filter { rem ->
                val c = Calendar.getInstance().apply { timeInMillis = rem.dueDateTimeMillis }
                c.get(Calendar.YEAR) == targetYear &&
                    c.get(Calendar.MONTH) == targetMonth &&
                    c.get(Calendar.DAY_OF_MONTH) == targetDay
            }.sortedBy { it.dueDateTimeMillis }
        }
    }

    val selectedDayAssignments by remember(assignments, selectedDate.timeInMillis) {
        derivedStateOf {
            val targetYear = selectedDate.get(Calendar.YEAR)
            val targetMonth = selectedDate.get(Calendar.MONTH)
            val targetDay = selectedDate.get(Calendar.DAY_OF_MONTH)
            assignments.filter { asg ->
                val c = Calendar.getInstance().apply { timeInMillis = asg.dueDateTimeMillis }
                c.get(Calendar.YEAR) == targetYear &&
                    c.get(Calendar.MONTH) == targetMonth &&
                    c.get(Calendar.DAY_OF_MONTH) == targetDay
            }.sortedBy { it.dueDateTimeMillis }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        ScreenBackHeader(
            title = "${strings.calendarTitle} 📆",
            subtitle = strings.calendarSubtitle,
            onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
        )

        // Month Navigation Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            val newCal = currentCalendar.clone() as Calendar
                            newCal.add(Calendar.MONTH, -1)
                            currentCalendar = newCal
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = if (isSw) "Mwezi uliopita" else "Previous month",
                            tint = palette.primary
                        )
                    }

                    Text(
                        text = monthFormat.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )

                    IconButton(
                        onClick = {
                            val newCal = currentCalendar.clone() as Calendar
                            newCal.add(Calendar.MONTH, 1)
                            currentCalendar = newCal
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = if (isSw) "Mwezi ujao" else "Next month",
                            tint = palette.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf(
                        strings.monShort,
                        strings.tueShort,
                        strings.wedShort,
                        strings.thuShort,
                        strings.friShort,
                        strings.satShort,
                        strings.sunShort
                    ).forEach { day ->
                        Text(
                            text = day,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.height(216.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(daysInMonth) { dayNum ->
                        if (dayNum != null) {
                            val cellCal = (currentCalendar.clone() as Calendar).apply {
                                set(Calendar.DAY_OF_MONTH, dayNum)
                            }
                            val cellDow = when (cellCal.get(Calendar.DAY_OF_WEEK)) {
                                Calendar.MONDAY -> 1
                                Calendar.TUESDAY -> 2
                                Calendar.WEDNESDAY -> 3
                                Calendar.THURSDAY -> 4
                                Calendar.FRIDAY -> 5
                                Calendar.SATURDAY -> 6
                                Calendar.SUNDAY -> 7
                                else -> 1
                            }
                            val cellKey = "${cellCal.get(Calendar.YEAR)}-${cellCal.get(Calendar.MONTH)}-$dayNum"
                            val hasEvents = weekdaysWithClasses.contains(cellDow) || reminderDateKeys.contains(cellKey)

                            val isSelected = selectedDate.get(Calendar.DAY_OF_MONTH) == dayNum &&
                                selectedDate.get(Calendar.MONTH) == currentCalendar.get(Calendar.MONTH) &&
                                selectedDate.get(Calendar.YEAR) == currentCalendar.get(Calendar.YEAR)

                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(if (isSelected) palette.primary else Color.Transparent)
                                    .clickable { selectedDate = cellCal },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$dayNum",
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else palette.textPrimary
                                    )
                                    if (hasEvents) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else palette.secondary)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.aspectRatio(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val selectedFormat = remember(selectedDate.timeInMillis, selectedDateFormatter) {
            selectedDateFormatter.format(selectedDate.time).replaceFirstChar { it.uppercase() }
        }
        Text(
            text = selectedFormat,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (selectedDayClasses.isEmpty() && selectedDayReminders.isEmpty() && selectedDayAssignments.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.calendarNothingScheduled,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedDayClasses.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.calendarClassesSection,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary
                        )
                    }
                    items(selectedDayClasses, key = { "cls_${it.id}" }) { item ->
                        val localizedType = when {
                            item.type.equals("Tutorial", true) || item.type.equals("Seminar", true) -> strings.typeTutorial
                            item.type.contains("Practical", true) || item.type.contains("Lab", true) -> strings.typePractical
                            item.type.contains("Self", true) -> strings.typeSelfStudy
                            else -> strings.typeLecture
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.startTime} – ${item.endTime}  •  $localizedType",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = palette.primary
                                    )
                                    Text(
                                        text = item.courseName,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary
                                    )
                                    val metaLine = listOfNotNull(
                                        item.room.takeIf { it.isNotBlank() }?.let { strings.roomPrefix(it) },
                                        item.lecturer.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (metaLine.isNotEmpty()) {
                                        Text(
                                            text = metaLine,
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedDayAssignments.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.calendarAssignmentsSection,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary
                        )
                    }
                    items(selectedDayAssignments, key = { "asg_${it.id}" }) { asg ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = if (asg.isCompleted) Icons.Default.CheckCircle else Icons.Default.Assignment,
                                    contentDescription = null,
                                    tint = if (asg.isCompleted) Color(0xFF00B894) else palette.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val catTag = when (asg.itemCategory.uppercase()) {
                                        "CAT" -> "CAT • "
                                        "UE_EXAM" -> "${strings.assignmentTypeExam} • "
                                        else -> ""
                                    }
                                    val modLine = listOf(asg.courseCode, asg.courseName)
                                        .filter { it.isNotBlank() }
                                        .distinct()
                                        .joinToString(" • ")
                                    Text(
                                        text = "$catTag${timeFormatter.format(Date(asg.dueDateTimeMillis))} • $modLine",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (asg.itemCategory == "ASSIGNMENT") palette.primary else Color(0xFFE17055)
                                    )
                                    Text(
                                        text = asg.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary
                                    )
                                    val metaParts = listOfNotNull(
                                        asg.venue.takeIf { it.isNotBlank() }?.let { strings.roomPrefix(it) },
                                        asg.lecturer.takeIf { it.isNotBlank() }?.let { strings.lecturerPrefix(it) }
                                    )
                                    if (metaParts.isNotEmpty()) {
                                        Text(
                                            text = metaParts.joinToString(" • "),
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedDayReminders.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.calendarRemindersSection,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE17055)
                        )
                    }
                    items(selectedDayReminders, key = { "rem_${it.id}" }) { rem ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = if (rem.isCompleted) Icons.Default.CheckCircle else Icons.Default.Alarm,
                                    contentDescription = null,
                                    tint = if (rem.isCompleted) Color(0xFF00B894) else Color(0xFFE17055),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = timeFormatter.format(Date(rem.dueDateTimeMillis)),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFFE17055)
                                    )
                                    Text(
                                        text = rem.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary
                                    )
                                    if (rem.description.isNotBlank()) {
                                        Text(
                                            text = rem.description,
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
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
