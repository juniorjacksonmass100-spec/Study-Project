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
    val profile by viewModel.userProfile.collectAsState()
    val initialFilterRequest by viewModel.assignmentsInitialFilter.collectAsState()
    val officialTestsPaused = profile.isTimetableSuspended || !profile.officialTestsEnabled

    var showDialog by remember { mutableStateOf(false) }
    var editingAssignment by remember { mutableStateOf<AssignmentEntity?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") } // ALL, ASSIGNMENT, EXAM

    LaunchedEffect(initialFilterRequest) {
        val pendingFilter = viewModel.consumeAssignmentsFilter()
        if (pendingFilter != null) {
            selectedCategoryFilter = pendingFilter
        }
    }

    val filteredAssignments = remember(assignments, selectedCategoryFilter) {
        when (selectedCategoryFilter) {
            "ASSIGNMENT" -> assignments.filter { it.itemCategory.equals("ASSIGNMENT", ignoreCase = true) }
            "EXAM" -> assignments.filter {
                it.itemCategory.equals("CAT", ignoreCase = true) ||
                    it.itemCategory.equals("UE_EXAM", ignoreCase = true)
            }
            else -> assignments
        }
    }
    val pending = remember(filteredAssignments) { filteredAssignments.filter { !it.isCompleted } }
    val completed = remember(filteredAssignments) { filteredAssignments.filter { it.isCompleted } }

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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to strings.assignmentsFilterAll,
                    "ASSIGNMENT" to strings.assignmentsFilterTasks,
                    "EXAM" to strings.assignmentsFilterExams
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCategoryFilter == key,
                        onClick = { selectedCategoryFilter = key },
                        label = { Text(label, fontSize = 12.sp, maxLines = 1) },
                        modifier = Modifier.testTag("filter_assignments_${key.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (officialTestsPaused && selectedCategoryFilter != "ASSIGNMENT") {
                    item(key = "official_tests_suspended_notice") {
                        val warnColor = Color(0xFFE17055)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                            border = androidx.compose.foundation.BorderStroke(1.dp, warnColor.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assignments_suspended_notice")
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(warnColor.copy(alpha = 0.08f))
                                    .padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = strings.timetableSuspendedTitle,
                                    tint = warnColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = profile.timetableSuspensionMessage.ifBlank { strings.timetableSuspendedTestsNotice },
                                    fontSize = 12.sp,
                                    color = palette.textPrimary,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
                if (filteredAssignments.isEmpty()) {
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
            onSave = { title, courseCode, courseName, lecturer, dueMillis, notes, n3d, n1d, n6h, n1h, nDue, sound, itemCategory, venue, n7d, n2h ->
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
                        soundKey = sound,
                        itemCategory = itemCategory,
                        venue = venue,
                        notifySevenDaysBefore = n7d,
                        notifyTwoHoursBefore = n2h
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
                        soundKey = sound,
                        itemCategory = itemCategory,
                        venue = venue,
                        notifySevenDaysBefore = n7d,
                        notifyTwoHoursBefore = n2h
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
    val nowMillis = System.currentTimeMillis()
    val isOverdue = !item.isCompleted && item.dueDateTimeMillis < nowMillis
    val countdownLabel = remember(item.dueDateTimeMillis, item.isCompleted, nowMillis, strings) {
        if (item.isCompleted) null
        else {
            val diff = item.dueDateTimeMillis - nowMillis
            when {
                diff < 0 -> strings.countdownOverdue
                diff < 3_600_000L -> strings.countdownUnderHour
                diff < 86_400_000L -> strings.countdownHoursLeft((diff / 3_600_000L).toInt().coerceAtLeast(1))
                else -> {
                    val days = (diff / 86_400_000L).toInt()
                    val remHours = ((diff % 86_400_000L) / 3_600_000L).toInt()
                    if (days == 1 && remHours == 0) strings.countdownTomorrow
                    else strings.countdownDaysHours(days, remHours)
                }
            }
        }
    }
    val categoryBadge = when (item.itemCategory.uppercase()) {
        "CAT" -> "CAT" to Color(0xFFE17055)
        "UE_EXAM" -> strings.assignmentTypeExam to Color(0xFFD63031)
        else -> null
    }
    val moduleLabel = listOf(item.courseCode, item.courseName)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" • ")

    val enabledStages = buildList {
        if (item.notifySevenDaysBefore) add("7d")
        if (item.notifyThreeDaysBefore) add("3d")
        if (item.notifyOneDayBefore) add("1d")
        if (item.notifySixHoursBefore) add("6h")
        if (item.notifyTwoHoursBefore) add("2h")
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
                val isOfficial = item.officialKey.isNotBlank()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isOfficial) {
                        Surface(
                            color = palette.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = strings.officialBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (categoryBadge != null) {
                        Surface(
                            color = categoryBadge.second.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = categoryBadge.first,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = categoryBadge.second,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (countdownLabel != null) {
                        Surface(
                            color = if (isOverdue) Color(0xFFD63031).copy(alpha = 0.14f) else palette.secondary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "⏱ $countdownLabel",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOverdue) Color(0xFFD63031) else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (isOfficial || categoryBadge != null || countdownLabel != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                }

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

                val metaParts = listOfNotNull(
                    item.venue.takeIf { it.isNotBlank() }?.let { strings.roomPrefix(it) },
                    item.lecturer.takeIf { it.isNotBlank() }?.let { strings.lecturerPrefix(it) }
                )
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        fontSize = 11.sp,
                        color = palette.textSecondary,
                        maxLines = if (isOfficial) 3 else 1,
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
                        maxLines = if (isOfficial) 4 else 2,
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
            if (item.officialKey.isBlank()) {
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
        soundKey: String,
        itemCategory: String,
        venue: String,
        notifySevenDaysBefore: Boolean,
        notifyTwoHoursBefore: Boolean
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

    var itemCategory by remember(existing) { mutableStateOf(existing?.itemCategory ?: "ASSIGNMENT") }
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
    var venue by remember(existing) { mutableStateOf(existing?.venue ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var dueDateMillis by remember(existing) { mutableLongStateOf(defaultDueMillis) }

    var notify7d by remember(existing) { mutableStateOf(existing?.notifySevenDaysBefore ?: false) }
    var notify3d by remember(existing) { mutableStateOf(existing?.notifyThreeDaysBefore ?: true) }
    var notify1d by remember(existing) { mutableStateOf(existing?.notifyOneDayBefore ?: true) }
    var notify6h by remember(existing) { mutableStateOf(existing?.notifySixHoursBefore ?: false) }
    var notify2h by remember(existing) { mutableStateOf(existing?.notifyTwoHoursBefore ?: false) }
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
                Text(
                    text = strings.assignmentTypeLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ASSIGNMENT" to strings.assignmentTypeTask,
                        "CAT" to strings.assignmentTypeCat,
                        "UE_EXAM" to strings.assignmentTypeExam
                    ).forEach { (catKey, catLabel) ->
                        FilterChip(
                            selected = itemCategory.equals(catKey, ignoreCase = true),
                            onClick = {
                                itemCategory = catKey
                                if (existing == null && (catKey == "CAT" || catKey == "UE_EXAM")) {
                                    notify7d = true
                                    notify3d = true
                                    notify1d = true
                                    notify2h = true
                                }
                            },
                            label = { Text(catLabel, fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.assignmentsTitleLabel) },
                    placeholder = {
                        Text(
                            when (itemCategory) {
                                "CAT" -> if (isSw) "mf. Jaribio la Kwanza (CAT 1)" else "e.g. Midterm CAT 1"
                                "UE_EXAM" -> if (isSw) "mf. Mtihani wa Mwisho (UE)" else "e.g. Final UE Exam"
                                else -> if (isSw) "mf. Kazi ya Kikundi #1" else "e.g. Group Case Study #1"
                            }
                        )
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

                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text(strings.assignmentVenueLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_assignment_venue")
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
                            selected = notify7d,
                            onClick = { notify7d = !notify7d },
                            label = { Text(strings.assignmentsStage7d, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = notify3d,
                            onClick = { notify3d = !notify3d },
                            label = { Text(strings.assignmentsStage3d, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = notify1d,
                            onClick = { notify1d = !notify1d },
                            label = { Text(strings.assignmentsStage1d, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = notify6h,
                            onClick = { notify6h = !notify6h },
                            label = { Text(strings.assignmentsStage6h, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = notify2h,
                            onClick = { notify2h = !notify2h },
                            label = { Text(strings.assignmentsStage2h, fontSize = 11.sp) },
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
                            selectedSound,
                            itemCategory,
                            venue.trim(),
                            notify7d,
                            notify2h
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
