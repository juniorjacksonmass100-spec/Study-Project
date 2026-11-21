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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RoutineItem
import com.example.ui.MainViewModel
import com.example.ui.theme.LocalTimeThemePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val routines by viewModel.allRoutines.collectAsState()
    val timetables by viewModel.allTimetables.collectAsState()

    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<RoutineItem?>(null) }

    fun checkHasOverlap(routine: RoutineItem): Boolean {
        return timetables.any { timetable ->
            routine.startTime < timetable.endTime && routine.endTime > timetable.startTime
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
                modifier = Modifier
                    .padding(bottom = 70.dp)
                    .testTag("fab_add_routine")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Routine Activity")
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
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 12.dp)
            ) {
                Column {
                    Text(
                        text = "Daily Routine ⏰",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Your personal habits, study blocks & daily reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                if (routines.isNotEmpty()) {
                    TextButton(onClick = { viewModel.resetDailyRoutines() }) {
                        Text("Reset Today", color = palette.primary, fontSize = 12.sp)
                    }
                }
            }

            // Routine List or Empty State
            if (routines.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 70.dp),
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
                                text = "Build Your Own Daily Routine",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add only the routines and reminders you want — study blocks, devotion, workouts, or rest windows — with custom categories, times, and alarm tones.",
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
                                Text("Create Custom Routine", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(routines.sortedBy { it.startTime }, key = { it.id }) { item ->
                        val hasOverlap = checkHasOverlap(item)
                        RoutineCard(
                            item = item,
                            hasOverlap = hasOverlap,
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
            onSave = { title, cat, start, end, priority, sound ->
                val target = editingRoutine
                if (target == null) {
                    viewModel.addRoutineItem(title, cat, start, end, priority, sound)
                } else {
                    viewModel.updateRoutineItem(target, title, cat, start, end, priority, sound)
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
    val priorityColor = when (item.priority) {
        "HIGH" -> Color(0xFFE17055)
        "LOW" -> Color(0xFF27AE60)
        else -> Color(0xFFF39C12)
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
                                text = item.priority,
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
                            text = "•  ${item.category}",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                IconButton(onClick = onPlaySound, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.VolumeUp, contentDescription = "Preview Sound", tint = palette.primary, modifier = Modifier.size(18.dp))
                }

                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Routine", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Routine", tint = palette.textSecondary.copy(alpha = 0.65f), modifier = Modifier.size(17.dp))
                }
            }

            // Overlap warning badge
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
                            text = "Schedule overlap detected with university timetable slot",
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

@Composable
private fun AddEditRoutineDialog(
    viewModel: MainViewModel,
    existing: RoutineItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    val palette = LocalTimeThemePalette.current
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Study Session") }
    var startTime by remember(existing) { mutableStateOf(existing?.startTime ?: "18:00") }
    var endTime by remember(existing) { mutableStateOf(existing?.endTime ?: "19:00") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "MEDIUM") }
    var soundKey by remember(existing) { mutableStateOf(existing?.soundKey ?: "sound_soft_piano") }
    var showSoundMenu by remember { mutableStateOf(false) }

    val availableSounds = remember { viewModel.getAvailableSounds() }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Daily Routine" else "Edit Daily Routine",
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
                    label = { Text("Activity Title") },
                    placeholder = { Text("e.g. Evening Engineering Revision") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_routine_title")
                )

                Text("Quick Category (or type custom below):", fontSize = 11.sp, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Study Session", "Devotion", "Exercise", "Personal", "Sleep")) { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Priority:", fontSize = 11.sp, color = palette.textSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HIGH", "MEDIUM", "LOW").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p, fontSize = 11.sp) },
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
                                Text("Alarm Tone", fontSize = 10.sp, color = palette.textSecondary)
                                Text(
                                    text = availableSounds.find { it.key == soundKey }?.displayName ?: "Soft Piano",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.playSoundPreview(soundKey) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Preview tone", tint = palette.primary)
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose tone", tint = palette.textSecondary)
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
                            category.trim().ifBlank { "Personal" },
                            startTime.trim(),
                            endTime.trim(),
                            priority,
                            soundKey
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
            ) {
                Text(if (existing == null) "Save Routine" else "Update Routine", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}
