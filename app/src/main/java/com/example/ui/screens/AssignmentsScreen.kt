package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.data.model.AssignmentEntity
import com.example.data.model.TimetableItem
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.LocalTimeThemePalette
import java.text.SimpleDateFormat
import java.util.*

data class ModuleOption(
    val courseCode: String,
    val courseName: String,
    val lecturer: String
)

fun buildModuleOptions(timetables: List<TimetableItem>): List<ModuleOption> {
    val grouped = LinkedHashMap<String, ModuleOption>()
    for (item in timetables) {
        val code = item.courseCode.trim()
        val name = item.courseName.trim()
        val key = "${code.uppercase(Locale.US)}|${name.uppercase(Locale.US)}"
        val existing = grouped[key]
        if (existing == null) {
            grouped[key] = ModuleOption(
                courseCode = code,
                courseName = name.ifBlank { code },
                lecturer = item.lecturer.trim()
            )
        } else if (existing.lecturer.isBlank() && item.lecturer.isNotBlank()) {
            grouped[key] = existing.copy(lecturer = item.lecturer.trim())
        }
    }
    return grouped.values.sortedBy { it.courseCode.ifBlank { it.courseName } }
}

@Composable
fun AssignmentsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"

    val assignments by viewModel.allAssignments.collectAsState()
    val timetables by viewModel.allTimetables.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var editingAssignment by remember { mutableStateOf<AssignmentEntity?>(null) }

    val pending = remember(assignments) { assignments.filter { !it.isCompleted } }
    val completed = remember(assignments) { assignments.filter { it.isCompleted } }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            ScreenBackHeader(
                title = "${strings.assignmentsScreenTitle} 📝",
                subtitle = strings.assignmentsScreenSubtitle,
                onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (assignments.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp)
                            ) {
                                Text("📝", fontSize = 36.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = strings.assignmentsEmptyTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.assignmentsEmptyBody,
                                    fontSize = 13.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    if (pending.isNotEmpty()) {
                        item {
                            Text(
                                text = "${strings.assignmentsPendingSection} (${pending.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary
                            )
                        }
                        items(pending, key = { "asg_p_${it.id}" }) { item ->
                            AssignmentCard(
                                item = item,
                                isSw = isSw,
                                onToggle = { viewModel.toggleAssignment(item) },
                                onEdit = {
                                    editingAssignment = item
                                    showDialog = true
                                },
                                onDelete = { viewModel.deleteAssignment(item) }
                            )
                        }
                    }

                    if (completed.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${strings.assignmentsCompletedSection} (${completed.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00B894)
                            )
                        }
                        items(completed, key = { "asg_c_${it.id}" }) { item ->
                            AssignmentCard(
                                item = item,
                                isSw = isSw,
                                onToggle = { viewModel.toggleAssignment(item) },
                                onEdit = {
                                    editingAssignment = item
                                    showDialog = true
                                },
                                onDelete = { viewModel.deleteAssignment(item) }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingAssignment = null
                showDialog = true
            },
            containerColor = palette.primary,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp)
                .testTag("fab_add_assignment")
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.assignmentsAddButton)
        }
    }

    if (showDialog) {
        AddEditAssignmentDialog(
            viewModel = viewModel,
            timetables = timetables,
            existing = editingAssignment,
            onDismiss = { showDialog = false },
            onSave = { title, courseCode, courseName, lecturer, dueMillis, notes, n3d, n1d, n6h, n1h, nDue, sound ->
                val target = editingAssignment
                if (target == null) {
                    viewModel.addAssignment(
                        title = title,
                        courseCode = courseCode,
                        courseName = courseName,
                        lecturer = lecturer,
                        dueDateTimeMillis = dueMillis,
                        notes = notes,
                        notifyThreeDaysBefore = n3d,
                        notifyOneDayBefore = n1d,
                        notifySixHoursBefore = n6h,
                        notifyOneHourBefore = n1h,
                        notifyAtDueTime = nDue,
                        soundKey = sound
                    )
                } else {
                    viewModel.updateAssignment(
                        existing = target,
                        title = title,
                        courseCode = courseCode,
                        courseName = courseName,
                        lecturer = lecturer,
                        dueDateTimeMillis = dueMillis,
                        notes = notes,
                        notifyThreeDaysBefore = n3d,
                        notifyOneDayBefore = n1d,
                        notifySixHoursBefore = n6h,
                        notifyOneHourBefore = n1h,
                        notifyAtDueTime = nDue,
                        soundKey = sound
                    )
                }
                showDialog = false
            }
        )
    }
}

@Composable
private fun AssignmentCard(
    item: AssignmentEntity,
    isSw: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val locale = remember(isSw) { if (isSw) Locale.forLanguageTag("sw-TZ") else Locale.getDefault() }
    val dateStr = remember(item.dueDateTimeMillis, locale) {
        SimpleDateFormat("EEE, d MMM • HH:mm", locale).format(Date(item.dueDateTimeMillis))
    }
    val isOverdue = !item.isCompleted && item.dueDateTimeMillis < System.currentTimeMillis()
    val moduleLabel = listOf(item.courseCode, item.courseName)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" • ")

    val enabledStages = buildList {
        if (item.notifyThreeDaysBefore) add("3d")
        if (item.notifyOneDayBefore) add("1d")
        if (item.notifySixHoursBefore) add("6h")
        if (item.notifyOneHourBefore) add("1h")
        if (item.notifyAtDueTime) add("Due")
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (item.isCompleted) palette.cardBackground.copy(alpha = 0.72f) else palette.cardBackground
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assignment_card_${item.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_assignment_${item.id}")
            ) {
                Icon(
                    imageVector = if (item.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (item.isCompleted) strings.done else strings.notifActionMarkDone,
                    tint = if (item.isCompleted) Color(0xFF00B894) else palette.primary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (item.isCompleted) palette.textSecondary else palette.textPrimary,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (moduleLabel.isNotBlank()) {
                    Text(
                        text = moduleLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.lecturer.isNotBlank()) {
                    Text(
                        text = strings.lecturerPrefix(item.lecturer),
                        fontSize = 11.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = if (isOverdue) Color(0xFFE17055).copy(alpha = 0.16f) else palette.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isOverdue) "${strings.assignmentsOverdueBadge} • $dateStr" else strings.assignmentsDueAt(dateStr),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOverdue) Color(0xFFE17055) else palette.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (!item.isCompleted && enabledStages.isNotEmpty()) {
                        Surface(
                            color = Color(0xFF00B894).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "🔔 ${enabledStages.joinToString("/")}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF00B894),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (item.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.notes,
                        fontSize = 11.sp,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = strings.edit,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = strings.delete,
                    tint = palette.textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAssignmentDialog(
    viewModel: MainViewModel,
    timetables: List<TimetableItem>,
    existing: AssignmentEntity? = null,
    initialCourseCode: String = "",
    initialCourseName: String = "",
    initialLecturer: String = "",
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        courseCode: String,
        courseName: String,
        lecturer: String,
        dueMillis: Long,
        notes: String,
        notifyThreeDaysBefore: Boolean,
        notifyOneDayBefore: Boolean,
        notifySixHoursBefore: Boolean,
        notifyOneHourBefore: Boolean,
        notifyAtDueTime: Boolean,
        soundKey: String
    ) -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"
    val locale = remember(isSw) { if (isSw) Locale.forLanguageTag("sw-TZ") else Locale.getDefault() }

    val moduleOptions = remember(timetables) { buildModuleOptions(timetables) }

    val defaultDueMillis = remember(existing) {
        existing?.dueDateTimeMillis ?: Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 4)
            set(Calendar.HOUR_OF_DAY, 17)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val initialModule = remember(existing, initialCourseCode, initialCourseName, moduleOptions) {
        when {
            existing != null -> moduleOptions.find {
                it.courseName.equals(existing.courseName, true) ||
                    (existing.courseCode.isNotBlank() && it.courseCode.equals(existing.courseCode, true))
            } ?: ModuleOption(existing.courseCode, existing.courseName, existing.lecturer)
            initialCourseName.isNotBlank() || initialCourseCode.isNotBlank() -> moduleOptions.find {
                (initialCourseName.isNotBlank() && it.courseName.equals(initialCourseName, true)) ||
                    (initialCourseCode.isNotBlank() && it.courseCode.equals(initialCourseCode, true))
            } ?: ModuleOption(initialCourseCode, initialCourseName, initialLecturer)
            else -> moduleOptions.firstOrNull()
        }
    }

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var courseCode by remember(existing, initialModule) {
        mutableStateOf(existing?.courseCode ?: initialModule?.courseCode.orEmpty())
    }
    var courseName by remember(existing, initialModule) {
        mutableStateOf(existing?.courseName ?: initialModule?.courseName.orEmpty())
    }
    var lecturer by remember(existing, initialModule) {
        mutableStateOf(existing?.lecturer ?: initialModule?.lecturer.orEmpty())
    }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var dueDateMillis by remember(existing) { mutableLongStateOf(defaultDueMillis) }

    var notify3d by remember(existing) { mutableStateOf(existing?.notifyThreeDaysBefore ?: true) }
    var notify1d by remember(existing) { mutableStateOf(existing?.notifyOneDayBefore ?: true) }
    var notify6h by remember(existing) { mutableStateOf(existing?.notifySixHoursBefore ?: false) }
    var notify1h by remember(existing) { mutableStateOf(existing?.notifyOneHourBefore ?: true) }
    var notifyDue by remember(existing) { mutableStateOf(existing?.notifyAtDueTime ?: false) }
    var selectedSound by remember(existing) { mutableStateOf(existing?.soundKey ?: "sound_cute_notification") }

    var showModuleMenu by remember { mutableStateOf(false) }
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
                text = if (existing == null) strings.assignmentsDialogAddTitle else strings.assignmentsDialogEditTitle,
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
                    label = { Text(strings.assignmentsTitleLabel) },
                    placeholder = {
                        Text(if (isSw) "mf. Kazi ya Kikundi #1" else "e.g. Group Case Study #1")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_assignment_title")
                )

                // Module Picker (auto-fills Lecturer)
                Box(modifier = Modifier.fillMaxWidth()) {
                    val selectedModuleLabel = listOf(courseCode, courseName)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" — ")
                        .ifBlank { if (isSw) "Chagua somo" else "Select module" }

                    Surface(
                        color = palette.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = moduleOptions.isNotEmpty()) { showModuleMenu = true }
                            .testTag("picker_assignment_module")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.assignmentsModuleLabel, fontSize = 10.sp, color = palette.textSecondary)
                                Text(
                                    text = selectedModuleLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (moduleOptions.isNotEmpty()) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = strings.assignmentsModuleLabel, tint = palette.textSecondary)
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = showModuleMenu,
                        onDismissRequest = { showModuleMenu = false },
                        modifier = Modifier.background(palette.surface)
                    ) {
                        moduleOptions.forEach { mod ->
                            val label = listOf(mod.courseCode, mod.courseName)
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString(" — ")
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(label, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                        if (mod.lecturer.isNotBlank()) {
                                            Text(mod.lecturer, fontSize = 11.sp, color = palette.textSecondary)
                                        }
                                    }
                                },
                                onClick = {
                                    courseCode = mod.courseCode
                                    courseName = mod.courseName
                                    if (mod.lecturer.isNotBlank()) {
                                        lecturer = mod.lecturer
                                    }
                                    showModuleMenu = false
                                }
                            )
                        }
                    }
                }

                if (moduleOptions.isEmpty()) {
                    OutlinedTextField(
                        value = courseName,
                        onValueChange = { courseName = it },
                        label = { Text(strings.assignmentsModuleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = lecturer,
                    onValueChange = { lecturer = it },
                    label = { Text(strings.assignmentsLecturerLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_assignment_lecturer")
                )

                Text(
                    text = "${strings.assignmentsDueDateLabel}:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )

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
                            .testTag("btn_assignment_pick_date")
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
                            .testTag("btn_assignment_pick_time")
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = strings.remindersPickTime, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(timeDisplay, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = "${strings.assignmentsReminderStagesLabel}:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = notify3d,
                            onClick = { notify3d = !notify3d },
                            label = { Text(strings.assignmentsStage3d, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = notify1d,
                            onClick = { notify1d = !notify1d },
                            label = { Text(strings.assignmentsStage1d, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = notify6h,
                            onClick = { notify6h = !notify6h },
                            label = { Text(strings.assignmentsStage6h, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = notify1h,
                            onClick = { notify1h = !notify1h },
                            label = { Text(strings.assignmentsStage1h, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FilterChip(
                        selected = notifyDue,
                        onClick = { notifyDue = !notifyDue },
                        label = { Text(strings.assignmentsStageDue, fontSize = 11.sp) }
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.remindersNotesField) },
                    modifier = Modifier.fillMaxWidth()
                )

                // Alert sound picker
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
                    val effectiveCourse = courseName.trim().ifBlank { courseCode.trim() }
                    if (title.isNotBlank() && effectiveCourse.isNotBlank()) {
                        onSave(
                            title.trim(),
                            courseCode.trim(),
                            effectiveCourse,
                            lecturer.trim(),
                            dueDateMillis,
                            notes.trim(),
                            notify3d,
                            notify1d,
                            notify6h,
                            notify1h,
                            notifyDue,
                            selectedSound
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                modifier = Modifier.testTag("btn_save_assignment")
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
