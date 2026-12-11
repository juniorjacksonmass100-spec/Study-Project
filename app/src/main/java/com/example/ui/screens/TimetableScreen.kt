package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FreeVenuesFinder
import com.example.data.model.TimetableItem
import com.example.i18n.LocalAppStrings
import com.example.parser.OfflineTimetableParser
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.FreeVenuesDialog
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.LocalTimeThemePalette
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"
    val context = LocalContext.current

    val timetables by viewModel.allTimetables.collectAsState()
    val programs by viewModel.allPrograms.collectAsState()
    val profile by viewModel.userProfile.collectAsState()
    val ifmCampusTimetables by viewModel.ifmCampusTimetables.collectAsState()
    val isSyncingIfmVenues by viewModel.isSyncingIfmVenues.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()
    val isIfmUser = remember(profile.university) {
        FreeVenuesFinder.isSupportedForUniversity(profile.university)
    }

    LaunchedEffect(syncMessage) {
        if (syncMessage != null) {
            Toast.makeText(context, syncMessage, Toast.LENGTH_SHORT).show()
            viewModel.clearSyncMessage()
        }
    }

    var selectedDay by remember {
        val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val initialDay = when (today) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
        mutableIntStateOf(initialDay)
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showFreeVenuesDialog by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<TimetableItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<TimetableItem?>(null) }

    val days = remember(strings) {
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

    val currentDayClasses by remember(timetables, selectedDay) {
        derivedStateOf {
            timetables
                .filter { it.dayOfWeek == selectedDay }
                .sortedBy { it.startTime }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    itemToEdit = null
                    showAddDialog = true
                },
                containerColor = palette.primary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("fab_add_class")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.timetableAddClass)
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
                title = "${strings.timetableTitle} 📅",
                subtitle = strings.timetableSubtitle,
                onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                trailingContent = if (isIfmUser) {
                    {
                        Surface(
                            color = palette.cardBackground,
                            shape = CircleShape,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = { showFreeVenuesDialog = true },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("timetable_free_venues_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MeetingRoom,
                                    contentDescription = strings.freeVenuesTitle,
                                    tint = palette.primary
                                )
                            }
                        }
                    }
                } else null
            )

            // Action Toolbar: Restore Official Stream Schedule + Offline Import
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { viewModel.restoreOfficialTimetable() },
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = palette.primaryContainer,
                        contentColor = palette.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("button_restore_official")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.onPrimaryContainer
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSyncing) strings.timetableRestoring else strings.timetableRestoreOfficial,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { showImportDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("button_import_timetable")
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.timetableImportBtn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            if (profile.isTimetableSuspended) {
                val warnColor = Color(0xFFE17055)
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                    border = BorderStroke(1.dp, warnColor.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("timetable_suspended_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(warnColor.copy(alpha = 0.08f))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = strings.timetableSuspendedTitle,
                            tint = warnColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = strings.timetableSuspendedTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = warnColor
                            )
                            Text(
                                text = profile.timetableSuspensionMessage.ifBlank { strings.timetableSuspendedDefaultBody },
                                fontSize = 12.sp,
                                color = palette.textPrimary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Days Strip Selector
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(days, key = { it.first }) { (dayNum, dayName) ->
                    val isSelected = selectedDay == dayNum
                    val classesCount = remember(timetables, dayNum) { timetables.count { it.dayOfWeek == dayNum } }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) palette.primary
                                else palette.cardBackground
                            )
                            .clickable { selectedDay = dayNum }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = dayName,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isSelected) Color.White else palette.textPrimary
                        )
                        Text(
                            text = strings.timetableClassCount(classesCount),
                            fontSize = 10.sp,
                            color = if (isSelected) Color.White.copy(alpha = 0.85f) else palette.textSecondary
                        )
                    }
                }
            }

            // Timetable Items List
            if (currentDayClasses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Text(text = "📚", fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.timetableNoClassesDay,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = strings.timetableEmptyTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(currentDayClasses, key = { it.id }) { item ->
                        TimetableClassCard(
                            item = item,
                            onEdit = {
                                itemToEdit = item
                                showAddDialog = true
                            },
                            onDelete = { pendingDeleteItem = item },
                            onFocus = {
                                viewModel.setFocusCourse(item.courseCode, item.courseName)
                                viewModel.navigateTo(AppScreen.FOCUS)
                            }
                        )
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog (prevents accidental deletion)
    pendingDeleteItem?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = {
                Text(
                    text = strings.timetableDeleteConfirmTitle,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Text(
                    text = strings.timetableDeleteConfirmBody(target.courseName),
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTimetableItem(target)
                        pendingDeleteItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD63031))
                ) {
                    Text(strings.delete, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text(strings.cancel, color = palette.textSecondary)
                }
            }
        )
    }

    // Add / Edit Class Dialog
    if (showAddDialog) {
        AddEditClassDialog(
            initialItem = itemToEdit,
            initialDay = selectedDay,
            onDismiss = { showAddDialog = false },
            onSave = { savedItem ->
                if (itemToEdit == null) {
                    viewModel.addTimetableItem(savedItem)
                } else {
                    viewModel.updateTimetableItem(savedItem)
                }
                showAddDialog = false
            }
        )
    }

    // Offline Document & OCR Timetable Import Dialog
    if (showImportDialog) {
        ImportTimetableDialog(
            viewModel = viewModel,
            isSw = isSw,
            onDismiss = { showImportDialog = false }
        )
    }

    if (showFreeVenuesDialog && isIfmUser) {
        FreeVenuesDialog(
            university = profile.university,
            programs = programs,
            localTimetables = timetables,
            cloudIfmTimetables = ifmCampusTimetables,
            isSyncing = isSyncingIfmVenues,
            isTimetableSuspended = profile.isTimetableSuspended,
            suspensionMessage = profile.timetableSuspensionMessage,
            onRefreshLive = { force -> viewModel.refreshIfmCampusVenues(force) },
            initialDayOfWeek = selectedDay,
            onDismiss = { showFreeVenuesDialog = false }
        )
    }
}

@Composable
private fun TimetableClassCard(
    item: TimetableItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onFocus: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current

    val localizedType = when {
        item.type.equals("Tutorial", true) || item.type.equals("Seminar", true) -> strings.typeTutorial
        item.type.contains("Practical", true) || item.type.contains("Lab", true) -> strings.typePractical
        item.type.contains("Self", true) -> strings.typeSelfStudy
        else -> strings.typeLecture
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = if (
                        item.type.equals("Tutorial", ignoreCase = true) ||
                        item.type.equals("Seminar", ignoreCase = true)
                    ) Color(0xFF0984E3) else Color(0xFF6C5CE7),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = localizedType.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            tint = Color(0xFFE17055),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.courseName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            if (item.courseCode.isNotBlank() && !item.courseCode.equals(item.courseName, ignoreCase = true)) {
                Text(
                    text = item.courseCode,
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${item.startTime} – ${item.endTime}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }

                if (item.room.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.room,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            if (item.lecturer.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.lecturerPrefix(item.lecturer),
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onFocus,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.primary),
                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .testTag("timetable_focus_button")
            ) {
                Text(text = "⚡ Focus on this subject", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AddEditClassDialog(
    initialItem: TimetableItem?,
    initialDay: Int,
    onDismiss: () -> Unit,
    onSave: (TimetableItem) -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"

    var courseName by remember { mutableStateOf(initialItem?.courseName ?: "") }
    var courseCode by remember { mutableStateOf(initialItem?.courseCode ?: "") }
    var type by remember { mutableStateOf(initialItem?.type ?: "Lecture") }
    var startTime by remember { mutableStateOf(initialItem?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initialItem?.endTime ?: "11:00") }
    var room by remember { mutableStateOf(initialItem?.room ?: "") }
    var lecturer by remember { mutableStateOf(initialItem?.lecturer ?: "") }
    var dayOfWeek by remember { mutableIntStateOf(initialItem?.dayOfWeek ?: initialDay) }

    val dayChoices = listOf(
        1 to strings.monShort,
        2 to strings.tueShort,
        3 to strings.wedShort,
        4 to strings.thuShort,
        5 to strings.friShort,
        6 to strings.satShort,
        7 to strings.sunShort
    )

    val typeChoices = listOf(
        "Lecture" to strings.typeLecture,
        "Tutorial" to strings.typeTutorial,
        "Practical Lab" to strings.typePractical,
        "Self Study" to strings.typeSelfStudy
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialItem == null) strings.timetableAddDialogTitle else strings.timetableEditDialogTitle,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = courseName,
                    onValueChange = { courseName = it },
                    label = { Text(strings.timetableCourseNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_course_name")
                )
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it },
                    label = { Text(strings.timetableCourseCodeLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.timetableSessionTypeLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(typeChoices) { (rawType, label) ->
                        FilterChip(
                            selected = type.equals(rawType, ignoreCase = true),
                            onClick = { type = rawType },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(dayChoices) { (dayNum, label) ->
                        FilterChip(
                            selected = dayOfWeek == dayNum,
                            onClick = { dayOfWeek = dayNum },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text(if (isSw) "Kuanza (HH:mm)" else "Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text(if (isSw) "Kumaliza (HH:mm)" else "End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text(strings.timetableVenueLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lecturer,
                    onValueChange = { lecturer = it },
                    label = { Text(strings.timetableLecturerLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (courseName.isNotBlank()) {
                        val fallbackVenue = if (isSw) "Itatangazwa" else "TBA"
                        val fallbackLecturer = if (isSw) "Mhadhiri" else "Instructor"
                        val newItem = initialItem?.copy(
                            dayOfWeek = dayOfWeek,
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            type = type,
                            courseCode = courseCode.trim(),
                            courseName = courseName.trim(),
                            room = room.trim().ifEmpty { fallbackVenue },
                            lecturer = lecturer.trim().ifEmpty { fallbackLecturer }
                        ) ?: TimetableItem(
                            dayOfWeek = dayOfWeek,
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            type = type,
                            courseCode = courseCode.trim(),
                            courseName = courseName.trim(),
                            room = room.trim().ifEmpty { fallbackVenue },
                            lecturer = lecturer.trim().ifEmpty { fallbackLecturer }
                        )
                        onSave(newItem)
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
}

@Composable
private fun ImportTimetableDialog(
    viewModel: MainViewModel,
    isSw: Boolean,
    onDismiss: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    var timetableText by remember { mutableStateOf(OfflineTimetableParser.getUniversityDraftText()) }
    var parsedEntries by remember {
        mutableStateOf(OfflineTimetableParser.parseText(OfflineTimetableParser.getUniversityDraftText()))
    }
    var isPreviewMode by remember { mutableStateOf(true) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            timetableText = OfflineTimetableParser.getUniversityDraftText()
            parsedEntries = OfflineTimetableParser.parseText(timetableText)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isSw) "Ingiza Ratiba ya Nje ya Mtandao 📄" else "Offline Timetable Import 📄",
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { docPickerLauncher.launch("*/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isSw) "Chagua Faili" else "Pick File (PDF/IMG)", fontSize = 11.sp, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            timetableText = OfflineTimetableParser.getUniversityDraftText()
                            parsedEntries = OfflineTimetableParser.parseText(timetableText)
                            isPreviewMode = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isSw) "Pakia Rasimu" else "Load Draft", fontSize = 11.sp, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isPreviewMode) {
                    Text(
                        text = if (isSw) "Vipindi vilivyopatikana (${parsedEntries.size}):" else "Extracted Sessions (${parsedEntries.size}):",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(parsedEntries) { entry ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.surfaceVariant),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.dayName} • ${entry.startTime}-${entry.endTime}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = palette.primary
                                        )
                                        Text(
                                            text = "${entry.courseName} (${entry.type})",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${strings.roomPrefix(entry.room)} • ${entry.lecturer}",
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = timetableText,
                        onValueChange = {
                            timetableText = it
                            parsedEntries = OfflineTimetableParser.parseText(it)
                        },
                        label = { Text(if (isSw) "Bandika maandishi ya ratiba" else "Paste Timetable Text") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.importParsedTimetable(parsedEntries)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                modifier = Modifier.testTag("button_confirm_timetable_import")
            ) {
                Text(
                    text = if (isSw) "Hifadhi (${parsedEntries.size})" else "Save Locally (${parsedEntries.size})",
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = palette.textSecondary)
            }
        }
    )
}
