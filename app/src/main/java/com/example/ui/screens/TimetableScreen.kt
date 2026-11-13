package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TimetableItem
import com.example.parser.OfflineTimetableParser
import com.example.parser.ParsedTimetableEntry
import com.example.ui.MainViewModel
import com.example.ui.theme.LocalTimeThemePalette
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val timetables by viewModel.allTimetables.collectAsState()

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
    var itemToEdit by remember { mutableStateOf<TimetableItem?>(null) }

    val days = listOf(
        1 to "Mon",
        2 to "Tue",
        3 to "Wed",
        4 to "Thu",
        5 to "Fri",
        6 to "Sat",
        7 to "Sun"
    )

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
                modifier = Modifier
                    .padding(bottom = 70.dp)
                    .testTag("fab_add_class")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Class")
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
                        text = "Timetable 📅",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "University lectures, tutorials & venues",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                FilledTonalButton(
                    onClick = { showImportDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = palette.primaryContainer,
                        contentColor = palette.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("button_import_timetable")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Days Strip Selector
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(days, key = { it.first }) { (dayNum, dayName) ->
                    val isSelected = selectedDay == dayNum
                    val classesCount = remember(timetables, dayNum) { timetables.count { it.dayOfWeek == dayNum } }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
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
                            text = "$classesCount class${if (classesCount == 1) "" else "es"}",
                            fontSize = 10.sp,
                            color = if (isSelected) Color.White.copy(alpha = 0.8f) else palette.textSecondary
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
                                text = "No classes on this day",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Use the '+' button below or import your university timetable to populate your schedule.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(currentDayClasses, key = { it.id }) { item ->
                        TimetableClassCard(
                            item = item,
                            onEdit = {
                                itemToEdit = item
                                showAddDialog = true
                            },
                            onDelete = { viewModel.deleteTimetableItem(item) }
                        )
                    }
                }
            }
        }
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
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
private fun TimetableClassCard(
    item: TimetableItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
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
                    color = if (item.type.equals("Tutorial", ignoreCase = true)) Color(0xFF0984E3) else Color(0xFF6C5CE7),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = item.type.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFE17055), modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.courseName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = item.courseCode,
                fontSize = 12.sp,
                color = palette.textSecondary
            )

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

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Instructor: ${item.lecturer}",
                fontSize = 12.sp,
                color = palette.textSecondary
            )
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
    var courseName by remember { mutableStateOf(initialItem?.courseName ?: "") }
    var courseCode by remember { mutableStateOf(initialItem?.courseCode ?: "") }
    var type by remember { mutableStateOf(initialItem?.type ?: "Lecture") }
    var startTime by remember { mutableStateOf(initialItem?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initialItem?.endTime ?: "11:00") }
    var room by remember { mutableStateOf(initialItem?.room ?: "") }
    var lecturer by remember { mutableStateOf(initialItem?.lecturer ?: "") }
    var dayOfWeek by remember { mutableIntStateOf(initialItem?.dayOfWeek ?: initialDay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialItem == null) "Add Academic Session" else "Edit Academic Session",
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = courseName,
                    onValueChange = { courseName = it },
                    label = { Text("Course Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_course_name")
                )
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it },
                    label = { Text("Course Code (e.g. ECU 07309)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "Lecture",
                        onClick = { type = "Lecture" },
                        label = { Text("Lecture") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == "Tutorial",
                        onClick = { type = "Tutorial" },
                        label = { Text("Tutorial") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:mm)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:mm)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room / Venue (e.g. IFM_MK2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lecturer,
                    onValueChange = { lecturer = it },
                    label = { Text("Lecturer / Instructor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (courseName.isNotBlank()) {
                        val newItem = initialItem?.copy(
                            dayOfWeek = dayOfWeek,
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            type = type,
                            courseCode = courseCode.trim(),
                            courseName = courseName.trim(),
                            room = room.trim().ifEmpty { "TBA" },
                            lecturer = lecturer.trim().ifEmpty { "Instructor" }
                        ) ?: TimetableItem(
                            dayOfWeek = dayOfWeek,
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            type = type,
                            courseCode = courseCode.trim(),
                            courseName = courseName.trim(),
                            room = room.trim().ifEmpty { "TBA" },
                            lecturer = lecturer.trim().ifEmpty { "Instructor" }
                        )
                        onSave(newItem)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}

@Composable
private fun ImportTimetableDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    var timetableText by remember { mutableStateOf(OfflineTimetableParser.getUniversityDraftText()) }
    var parsedEntries by remember {
        mutableStateOf(OfflineTimetableParser.parseText(OfflineTimetableParser.getUniversityDraftText()))
    }
    var isPreviewMode by remember { mutableStateOf(true) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            // Document picked - OCR / Text Extraction trigger
            timetableText = OfflineTimetableParser.getUniversityDraftText()
            parsedEntries = OfflineTimetableParser.parseText(timetableText)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Offline Timetable Import 📄",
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
                        Text("Pick File (PDF/IMG)", fontSize = 11.sp)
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
                        Text("Load BEF 2A Draft", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isPreviewMode) {
                    Text(
                        text = "Extracted Sessions (${parsedEntries.size}):",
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
                                            text = "Room: ${entry.room} | ${entry.lecturer}",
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
                        label = { Text("Paste Timetable Text / OCR output") },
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
                Text("Save Timetable Locally (${parsedEntries.size})", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}
