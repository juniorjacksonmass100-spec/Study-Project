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
import com.example.data.model.ReminderItem
import com.example.ui.MainViewModel
import com.example.ui.theme.LocalTimeThemePalette
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val reminders by viewModel.allReminders.collectAsState()

    var activeTab by remember { mutableStateOf("Upcoming") } // "Upcoming", "Completed", "All"
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderItem?>(null) }

    val filteredReminders = when (activeTab) {
        "Upcoming" -> reminders.filter { !it.isCompleted }
        "Completed" -> reminders.filter { it.isCompleted }
        else -> reminders
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingReminder = null
                    showAddEditDialog = true
                },
                containerColor = palette.primary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .padding(bottom = 70.dp)
                    .testTag("fab_add_reminder")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Reminder")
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
            Column(modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)) {
                Text(
                    text = "Reminders & Tasks 🔔",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "Custom assignments, exam alerts & personal tasks",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            // Filter Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Upcoming", "Completed", "All").forEach { tab ->
                    val isSelected = activeTab == tab
                    FilterChip(
                        selected = isSelected,
                        onClick = { activeTab = tab },
                        label = { Text(tab, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Reminders List
            if (filteredReminders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 70.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminders_empty_state")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(28.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (activeTab == "Upcoming") "No Custom Reminders Yet" else "No reminders in this tab",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Create your own reminders for lab reports, assignments, exams, or personal errands with custom tones.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = {
                                    editingReminder = null
                                    showAddEditDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_empty_add_reminder")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Custom Reminder", color = Color.White, fontWeight = FontWeight.Bold)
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
                    items(filteredReminders, key = { it.id }) { reminder ->
                        ReminderCard(
                            item = reminder,
                            onToggle = { viewModel.toggleReminder(reminder) },
                            onEdit = {
                                editingReminder = reminder
                                showAddEditDialog = true
                            },
                            onDelete = { viewModel.deleteReminder(reminder) },
                            onPlaySound = { viewModel.playSoundPreview(reminder.soundKey) }
                        )
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        AddEditReminderDialog(
            viewModel = viewModel,
            existing = editingReminder,
            onDismiss = {
                showAddEditDialog = false
                editingReminder = null
            },
            onSave = { title, desc, cat, dueMillis, priority, sound ->
                val target = editingReminder
                if (target == null) {
                    viewModel.addReminder(title, desc, cat, dueMillis, priority, sound)
                } else {
                    viewModel.updateReminder(target, title, desc, cat, dueMillis, priority, sound)
                }
                showAddEditDialog = false
                editingReminder = null
            }
        )
    }
}

@Composable
private fun ReminderCard(
    item: ReminderItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPlaySound: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val dateStr = SimpleDateFormat("EEE, d MMM • h:mm a", Locale.getDefault()).format(Date(item.dueDateTimeMillis))

    val priorityColor = when (item.priority) {
        "HIGH" -> Color(0xFFE17055)
        "MEDIUM" -> Color(0xFFF39C12)
        else -> Color(0xFF27AE60)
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        color = priorityColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.priority,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = priorityColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (item.description.isNotEmpty()) {
                    Text(
                        text = item.description,
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = dateStr,
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        color = palette.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = item.category,
                            fontSize = 10.sp,
                            color = palette.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onPlaySound, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = "Preview Sound",
                    tint = palette.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Reminder",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Reminder",
                    tint = palette.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun AddEditReminderDialog(
    viewModel: MainViewModel,
    existing: ReminderItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String, String) -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val initialHours = remember(existing) {
        if (existing == null) 24f
        else (((existing.dueDateTimeMillis - System.currentTimeMillis()).coerceAtLeast(3600_000L)) / 3600_000f)
            .coerceIn(1f, 168f)
    }

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Assignment") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "HIGH") }
    var hoursAhead by remember(existing) { mutableFloatStateOf(initialHours) }
    var selectedSound by remember(existing) { mutableStateOf(existing?.soundKey ?: "sound_cute_notification") }
    var showSoundMenu by remember { mutableStateOf(false) }

    val availableSounds = remember { viewModel.getAvailableSounds() }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Custom Reminder" else "Edit Reminder",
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
                    label = { Text("Task Title") },
                    placeholder = { Text("e.g. Submit Land Survey Lab Report") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_reminder_title")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes / Description") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Quick Category (or type custom below):", fontSize = 11.sp, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Assignment", "Exam", "Practical", "Task", "Personal")) { cat ->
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

                Text("Priority:", fontSize = 11.sp, color = palette.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("HIGH", "MEDIUM", "LOW").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Due in: ${hoursAhead.roundToInt()} hours", fontSize = 12.sp, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(1f to "1h", 3f to "3h", 12f to "12h", 24f to "24h", 48f to "48h", 168f to "7d")) { (hrs, lbl) ->
                        FilterChip(
                            selected = hoursAhead.roundToInt() == hrs.toInt(),
                            onClick = { hoursAhead = hrs },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
                Slider(
                    value = hoursAhead,
                    onValueChange = { hoursAhead = it },
                    valueRange = 1f..168f,
                    steps = 23
                )

                // Interactive Sound Picker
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
                                Text("Reminder Tone", fontSize = 10.sp, color = palette.textSecondary)
                                Text(
                                    text = availableSounds.find { it.key == selectedSound }?.displayName ?: "Cute Notification",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.playSoundPreview(selectedSound) },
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
                                        fontWeight = if (sound.key == selectedSound) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sound.key == selectedSound) palette.primary else palette.textPrimary
                                    )
                                },
                                onClick = {
                                    selectedSound = sound.key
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
                        val dueMillis = System.currentTimeMillis() + (hoursAhead.roundToInt().toLong() * 3600 * 1000L)
                        onSave(
                            title.trim(),
                            description.trim(),
                            category.trim().ifBlank { "Task" },
                            dueMillis,
                            priority,
                            selectedSound
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
            ) {
                Text(if (existing == null) "Create Reminder" else "Update Reminder", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}
