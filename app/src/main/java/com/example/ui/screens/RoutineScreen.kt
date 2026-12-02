package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ScheduleStateHelper
import com.example.data.model.RoutineItem
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.LocalTimeThemePalette
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val routines by viewModel.allRoutines.collectAsState()
    val timetables by viewModel.allTimetables.collectAsState()

    var filterTodayOnly by remember { mutableStateOf(true) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<RoutineItem?>(null) }

    val todayIso = remember {
        ScheduleStateHelper.calendarDayToIsoDay(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }

    val todayRoutines = remember(routines, todayIso) {
        routines.filter { it.isActiveOnDay(todayIso) }.sortedBy { it.startTime }
    }
    val displayedRoutines = remember(routines, todayRoutines, filterTodayOnly) {
        if (filterTodayOnly) todayRoutines else routines.sortedBy { it.startTime }
    }
    val todayCompletedCount = remember(todayRoutines) { todayRoutines.count { it.isCompleted } }

    fun checkHasOverlap(routine: RoutineItem): Boolean {
        val activeDays = routine.enabledDaysSet()
        return timetables.any { timetable ->
            timetable.dayOfWeek in activeDays &&
                routine.startTime < timetable.endTime &&
                routine.endTime > timetable.startTime
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingRoutine = null
                    showAddEditDialog = true
                },
                containerColor = palette.primary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("fab_add_routine")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.routineAddButton)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            ScreenBackHeader(
                title = "${strings.routineTitle} ⏰",
                subtitle = strings.routineSubtitle,
                onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                trailingContent = if (routines.isNotEmpty()) {
                    {
                        TextButton(onClick = { viewModel.resetDailyRoutines() }) {
                            Text(strings.routineResetToday, color = palette.primary, fontSize = 12.sp)
                        }
                    }
                } else null
            )

            // Filter Pills: Today vs All Routines
            if (routines.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterTodayOnly,
                        onClick = { filterTodayOnly = true },
                        label = {
                            Text(
                                text = "${strings.routineFilterToday} (${todayRoutines.size})",
                                fontSize = 12.sp,
                                fontWeight = if (filterTodayOnly) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = !filterTodayOnly,
                        onClick = { filterTodayOnly = false },
                        label = {
                            Text(
                                text = "${strings.routineFilterAll} (${routines.size})",
                                fontSize = 12.sp,
                                fontWeight = if (!filterTodayOnly) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                }

                // Today's habit completion progress banner
                if (todayRoutines.isNotEmpty()) {
                    val progress = todayCompletedCount.toFloat() / todayRoutines.size.toFloat()
                    Surface(
                        color = palette.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.routineCompletedTodayBanner(todayCompletedCount, todayRoutines.size),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.onPrimaryContainer
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = palette.primary,
                                trackColor = palette.primary.copy(alpha = 0.18f)
                            )
                        }
                    }
                }
            }

            if (displayedRoutines.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routine_empty_state")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AlarmAdd,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = strings.routineEmptyTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.routineEmptyBody,
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                lineHeight = 19.sp
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = {
                                    editingRoutine = null
                                    showAddEditDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_empty_add_routine")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.routineAddButton, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayedRoutines, key = { it.id }) { item ->
                        RoutineCard(
                            item = item,
                            hasOverlap = checkHasOverlap(item),
                            onToggle = { viewModel.toggleRoutine(item) },
                            onEdit = {
                                editingRoutine = item
                                showAddEditDialog = true
                            },
                            onDelete = { viewModel.deleteRoutine(item) },
                            onPlaySound = { viewModel.playSoundPreview(item.soundKey) }
                        )
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        AddEditRoutineDialog(
            viewModel = viewModel,
            existing = editingRoutine,
            onDismiss = {
                showAddEditDialog = false
                editingRoutine = null
            },
            onSave = { title, cat, start, end, priority, sound, daysCsv ->
                val target = editingRoutine
                if (target == null) {
                    viewModel.addRoutineItem(title, cat, start, end, priority, sound, daysCsv)
                } else {
                    viewModel.updateRoutineItem(target, title, cat, start, end, priority, sound, daysCsv)
                }
                showAddEditDialog = false
                editingRoutine = null
            }
        )
    }
}

@Composable
private fun RoutineCard(
    item: RoutineItem,
    hasOverlap: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPlaySound: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val priorityColor = when (item.priority) {
        "HIGH" -> Color(0xFFE17055)
        "LOW" -> Color(0xFF27AE60)
        else -> Color(0xFFF39C12)
    }
    val daysSummary = remember(item.daysCsv, strings.languageCode) {
        formatRoutineDaysSummary(item.enabledDaysSet(), strings)
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (item.isCompleted) palette.cardBackground.copy(alpha = 0.6f)
            else palette.cardBackground
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = item.isCompleted,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = palette.primary,
                        uncheckedColor = palette.cardBorder
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.title,
                            fontWeight = if (item.isCompleted) FontWeight.Normal else FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (item.isCompleted) palette.textSecondary else palette.textPrimary,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = priorityColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = when (item.priority) {
                                    "HIGH" -> strings.priorityHigh
                                    "LOW" -> strings.priorityLow
                                    else -> strings.priorityMedium
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = priorityColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = "${item.startTime} – ${item.endTime}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "• ${localizedRoutineCategory(item.category, strings)}",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = palette.primary.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = daysSummary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                IconButton(onClick = onPlaySound, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.VolumeUp, contentDescription = strings.routineSoundLabel, tint = palette.primary, modifier = Modifier.size(18.dp))
                }

                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = strings.edit, tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = palette.textSecondary.copy(alpha = 0.65f), modifier = Modifier.size(17.dp))
                }
            }

            if (hasOverlap) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color(0xFFFF7675).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFD63031),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.routineOverlapWarning,
                            fontSize = 11.sp,
                            color = Color(0xFFD63031),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditRoutineDialog(
    viewModel: MainViewModel,
    existing: RoutineItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Study Session") }
    var startTime by remember(existing) { mutableStateOf(existing?.startTime ?: "18:00") }
    var endTime by remember(existing) { mutableStateOf(existing?.endTime ?: "19:00") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "MEDIUM") }
    var soundKey by remember(existing) { mutableStateOf(existing?.soundKey ?: "sound_soft_piano") }
    var selectedDays by remember(existing) {
        mutableStateOf(existing?.enabledDaysSet() ?: setOf(1, 2, 3, 4, 5, 6, 7))
    }

    var showSoundMenu by remember { mutableStateOf(false) }
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    val availableSounds = remember { viewModel.getAvailableSounds() }
    val scrollState = rememberScrollState()

    val dayLabels = remember(strings) {
        listOf(
            1 to strings.monShort,
            2 to strings.tueShort,
            3 to strings.wedShort,
            4 to strings.thuShort,
            5 to strings.friShort,
            6 to strings.satShort,
            7 to strings.sunShort
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) strings.routineDialogAddTitle else strings.routineDialogEditTitle,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.routineNameLabel) },
                    placeholder = {
                        Text(if (isSw) "mf. Muda wa kujisomea jioni" else "e.g. Evening Study Revision")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_routine_title")
                )

                Text("${strings.remindersCategoryLabel}:", fontSize = 11.sp, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Study Session", "Devotion", "Health", "Rest")) { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(localizedRoutineCategory(cat, strings), fontSize = 11.sp) }
                        )
                    }
                }

                // M3 Time Pickers for Start & End
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingStartTime = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.routineStartTimeLabel, fontSize = 10.sp, color = palette.textSecondary)
                            Text(startTime, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.primary)
                        }
                    }
                    OutlinedButton(
                        onClick = { pickingEndTime = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.routineEndTimeLabel, fontSize = 10.sp, color = palette.textSecondary)
                            Text(endTime, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.primary)
                        }
                    }
                }

                // Active Days Multi-select
                Text("${strings.routineActiveDaysLabel}:", fontSize = 11.sp, color = palette.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedDays == setOf(1, 2, 3, 4, 5, 6, 7),
                        onClick = { selectedDays = setOf(1, 2, 3, 4, 5, 6, 7) },
                        label = { Text(strings.everyDay, fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedDays == setOf(1, 2, 3, 4, 5),
                        onClick = { selectedDays = setOf(1, 2, 3, 4, 5) },
                        label = { Text(strings.weekdaysOnly, fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(dayLabels) { (iso, lbl) ->
                        val isDayOn = iso in selectedDays
                        FilterChip(
                            selected = isDayOn,
                            onClick = {
                                val next = selectedDays.toMutableSet()
                                if (isDayOn) {
                                    if (next.size > 1) next.remove(iso)
                                } else {
                                    next.add(iso)
                                }
                                selectedDays = next
                            },
                            label = { Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }

                Text("${strings.remindersPriorityLabel}:", fontSize = 11.sp, color = palette.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("HIGH", "MEDIUM", "LOW").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = {
                                Text(
                                    when (p) {
                                        "HIGH" -> strings.priorityHigh
                                        "LOW" -> strings.priorityLow
                                        else -> strings.priorityMedium
                                    },
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Sound Picker + Preview
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = palette.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSoundMenu = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.routineSoundLabel, fontSize = 10.sp, color = palette.textSecondary)
                                Text(
                                    text = availableSounds.find { it.key == soundKey }?.displayName ?: strings.routineSoundLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.playSoundPreview(soundKey) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = strings.routineSoundLabel, tint = palette.primary)
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = strings.routineSoundLabel, tint = palette.textSecondary)
                        }
                    }

                    DropdownMenu(
                        expanded = showSoundMenu,
                        onDismissRequest = { showSoundMenu = false },
                        modifier = Modifier.background(palette.surface)
                    ) {
                        availableSounds.forEach { sound ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = sound.displayName,
                                        fontWeight = if (sound.key == soundKey) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sound.key == soundKey) palette.primary else palette.textPrimary
                                    )
                                },
                                onClick = {
                                    soundKey = sound.key
                                    showSoundMenu = false
                                    viewModel.playSoundPreview(sound.key)
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title.trim(),
                            category.trim().ifBlank { "Study Session" },
                            startTime.trim(),
                            endTime.trim(),
                            priority,
                            soundKey,
                            selectedDays.sorted().joinToString(",")
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
            ) {
                Text(strings.save, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = palette.textSecondary)
            }
        }
    )

    if (pickingStartTime || pickingEndTime) {
        val currentHm = (if (pickingStartTime) startTime else endTime).split(":")
        val initHour = currentHm.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 18
        val initMin = currentHm.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val tpState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMin,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = {
                pickingStartTime = false
                pickingEndTime = false
            },
            title = {
                Text(
                    text = if (pickingStartTime) strings.routineStartTimeLabel else strings.routineEndTimeLabel,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    TimePicker(state = tpState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val formatted = String.format(Locale.US, "%02d:%02d", tpState.hour, tpState.minute)
                        if (pickingStartTime) startTime = formatted else endTime = formatted
                        pickingStartTime = false
                        pickingEndTime = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text(strings.ok, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pickingStartTime = false
                        pickingEndTime = false
                    }
                ) {
                    Text(strings.cancel, color = palette.textSecondary)
                }
            }
        )
    }
}

private fun formatRoutineDaysSummary(days: Set<Int>, strings: AppStrings): String {
    if (days == setOf(1, 2, 3, 4, 5, 6, 7)) return strings.everyDay
    if (days == setOf(1, 2, 3, 4, 5)) return strings.weekdaysOnly
    val shortMap = mapOf(
        1 to strings.monShort,
        2 to strings.tueShort,
        3 to strings.wedShort,
        4 to strings.thuShort,
        5 to strings.friShort,
        6 to strings.satShort,
        7 to strings.sunShort
    )
    return days.sorted().mapNotNull { shortMap[it] }.joinToString(" • ")
}

private fun localizedRoutineCategory(cat: String, strings: AppStrings): String {
    return when {
        cat.equals("Devotion", true) -> strings.catDevotion
        cat.contains("Study", true) -> strings.catStudy
        cat.equals("Health", true) || cat.equals("Exercise", true) -> strings.catHealth
        cat.equals("Rest", true) || cat.equals("Sleep", true) -> strings.catRest
        cat.equals("Personal", true) -> strings.catPersonal
        else -> cat
    }
}
