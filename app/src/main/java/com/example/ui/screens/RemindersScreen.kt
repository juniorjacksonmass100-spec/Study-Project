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
import com.example.data.model.ReminderItem
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.LocalTimeThemePalette
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"
    val reminders by viewModel.allReminders.collectAsState()

    var activeTab by remember { mutableStateOf("UPCOMING") } // "UPCOMING", "COMPLETED", "ALL"
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderItem?>(null) }

    val filteredReminders = when (activeTab) {
        "UPCOMING" -> reminders.filter { !it.isCompleted }.sortedBy { it.dueDateTimeMillis }
        "COMPLETED" -> reminders.filter { it.isCompleted }.sortedByDescending { it.dueDateTimeMillis }
        else -> reminders.sortedBy { it.dueDateTimeMillis }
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
                modifier = Modifier.testTag("fab_add_reminder")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.remindersAddButton)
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
                title = "${strings.remindersTitle} 🔔",
                subtitle = strings.remindersSubtitle,
                onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
            )

            // Filter Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "UPCOMING" to strings.remindersPendingSection,
                    "COMPLETED" to strings.remindersCompletedSection,
                    "ALL" to strings.all
                ).forEach { (tabKey, tabLabel) ->
                    val isSelected = activeTab == tabKey
                    FilterChip(
                        selected = isSelected,
                        onClick = { activeTab = tabKey },
                        label = {
                            Text(
                                text = tabLabel,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
            }

            if (filteredReminders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 16.dp),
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
                                text = if (activeTab == "UPCOMING") strings.remindersEmptyTitle else {
                                    if (isSw) "Hakuna vikumbusho katika sehemu hii" else "No reminders in this tab"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = strings.remindersEmptyBody,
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
                                Text(strings.remindersAddButton, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp),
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
            onSave = { title, desc, cat, dueMillis, priority, sound, repeatRule ->
                val target = editingReminder
                if (target == null) {
                    viewModel.addReminder(title, desc, cat, dueMillis, priority, sound, repeatRule)
                } else {
                    viewModel.updateReminder(target, title, desc, cat, dueMillis, priority, sound, repeatRule)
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
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"
    val locale = remember(isSw) { if (isSw) Locale("sw") else Locale.getDefault() }
    val dateStr = remember(item.dueDateTimeMillis, locale) {
        SimpleDateFormat("EEE, d MMM • HH:mm", locale).format(Date(item.dueDateTimeMillis))
    }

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
                        color = priorityColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = localizedPriority(item.priority, strings),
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = dateStr,
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                    Surface(
                        color = palette.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = localizedReminderCategory(item.category, strings),
                            fontSize = 10.sp,
                            color = palette.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color(0xFF00B894).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "⏰ ${strings.remindersFullAlarmBadge}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF00B894),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (!item.repeatRule.equals("NONE", ignoreCase = true)) {
                        Surface(
                            color = palette.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "🔁 ${localizedRepeatRule(item.repeatRule, strings)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onPlaySound, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = strings.remindersSoundLabel,
                    tint = palette.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = strings.edit,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = strings.delete,
                    tint = palette.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditReminderDialog(
    viewModel: MainViewModel,
    existing: ReminderItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String, String, String) -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"
    val locale = remember(isSw) { if (isSw) Locale("sw") else Locale.getDefault() }

    val initialDueMillis = remember(existing) {
        existing?.dueDateTimeMillis?.takeIf { it > System.currentTimeMillis() - 60_000L }
            ?: (System.currentTimeMillis() + 3600_000L)
    }

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Assignment") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "HIGH") }
    var repeatRule by remember(existing) { mutableStateOf(existing?.repeatRule ?: "NONE") }
    var selectedSound by remember(existing) { mutableStateOf(existing?.soundKey ?: "sound_cute_notification") }
    var dueDateMillis by remember(existing) { mutableLongStateOf(initialDueMillis) }

    var showSoundMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val availableSounds = remember { viewModel.getAvailableSounds() }
    val scrollState = rememberScrollState()

    val dateDisplay = remember(dueDateMillis, locale) {
        SimpleDateFormat("EEE, d MMM yyyy", locale).format(Date(dueDateMillis))
    }
    val timeDisplay = remember(dueDateMillis, locale) {
        SimpleDateFormat("HH:mm", locale).format(Date(dueDateMillis))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) strings.remindersDialogAddTitle else strings.remindersDialogEditTitle,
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
                    label = { Text(strings.remindersTitleField) },
                    placeholder = {
                        Text(if (isSw) "mf. Wasilisha kazi ya darasa" else "e.g. Submit Land Survey Lab Report")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_reminder_title")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.remindersNotesField) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("${strings.remindersCategoryLabel}:", fontSize = 11.sp, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Assignment", "Exam", "Meeting", "Personal")) { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(localizedReminderCategory(cat, strings), fontSize = 11.sp) }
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
                            label = { Text(localizedPriority(p, strings), fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Exact Date & Time Picker Section
                Text("${strings.remindersDateTimeLabel}:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        AssistChip(
                            onClick = { dueDateMillis = System.currentTimeMillis() + 30 * 60_000L },
                            label = { Text(strings.remindersQuick30m, fontSize = 11.sp) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { dueDateMillis = System.currentTimeMillis() + 60 * 60_000L },
                            label = { Text(strings.remindersQuick1h, fontSize = 11.sp) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    add(Calendar.DAY_OF_YEAR, 1)
                                    set(Calendar.HOUR_OF_DAY, 8)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                dueDateMillis = cal.timeInMillis
                            },
                            label = { Text(strings.remindersQuickTomorrow8, fontSize = 11.sp) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = dueDateMillis
                                    add(Calendar.DAY_OF_YEAR, 7)
                                }
                                dueDateMillis = cal.timeInMillis
                            },
                            label = { Text(strings.remindersQuickNextWeek, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_reminder_pick_date")
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = strings.remindersPickDate, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(dateDisplay, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_reminder_pick_time")
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = strings.remindersPickTime, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(timeDisplay, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Repeat Rule
                Text("${strings.remindersRepeatLabel}:", fontSize = 11.sp, color = palette.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("NONE", "DAILY", "WEEKLY").forEach { rule ->
                        FilterChip(
                            selected = repeatRule == rule,
                            onClick = { repeatRule = rule },
                            label = { Text(localizedRepeatRule(rule, strings), fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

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
                                Text(strings.remindersSoundLabel, fontSize = 10.sp, color = palette.textSecondary)
                                Text(
                                    text = availableSounds.find { it.key == selectedSound }?.displayName ?: strings.remindersSoundLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.playSoundPreview(selectedSound) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = strings.remindersSoundLabel, tint = palette.primary)
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = strings.remindersSoundLabel, tint = palette.textSecondary)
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
                        onSave(
                            title.trim(),
                            description.trim(),
                            category.trim().ifBlank { "Personal" },
                            dueDateMillis,
                            priority,
                            selectedSound,
                            repeatRule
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

    if (showDatePicker) {
        val localCal = remember(dueDateMillis) {
            Calendar.getInstance().apply { timeInMillis = dueDateMillis }
        }
        val utcInitMillis = remember(localCal) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utcInitMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedUtc = datePickerState.selectedDateMillis
                        if (pickedUtc != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = pickedUtc
                            }
                            val merged = Calendar.getInstance().apply {
                                timeInMillis = dueDateMillis
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            dueDateMillis = merged.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.ok, color = palette.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel, color = palette.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember(dueDateMillis) {
            Calendar.getInstance().apply { timeInMillis = dueDateMillis }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = {
                Text(strings.remindersPickTime, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            },
            text = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = dueDateMillis
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        dueDateMillis = updated.timeInMillis
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text(strings.ok, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(strings.cancel, color = palette.textSecondary)
                }
            }
        )
    }
}

private fun localizedPriority(priority: String, strings: AppStrings): String {
    return when (priority.uppercase()) {
        "HIGH" -> strings.priorityHigh
        "MEDIUM" -> strings.priorityMedium
        "LOW" -> strings.priorityLow
        else -> priority
    }
}

private fun localizedReminderCategory(cat: String, strings: AppStrings): String {
    return when {
        cat.equals("Assignment", true) -> strings.catAssignment
        cat.equals("Exam", true) -> strings.catExam
        cat.equals("Meeting", true) -> strings.catMeeting
        cat.equals("Personal", true) || cat.equals("Task", true) -> strings.catPersonal
        cat.equals("Practical", true) -> strings.typePractical
        else -> cat
    }
}

private fun localizedRepeatRule(rule: String, strings: AppStrings): String {
    return when (rule.uppercase()) {
        "DAILY" -> strings.repeatDaily
        "WEEKLY" -> strings.repeatWeekly
        else -> strings.repeatNone
    }
}
