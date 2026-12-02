package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.LocalTimeThemePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreparationScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"

    val timetables by viewModel.allTimetables.collectAsState()
    val preparations by viewModel.allPreparations.collectAsState()
    val checkIns by viewModel.allLectureCheckIns.collectAsState()

    var selectedClassId by remember(timetables) {
        mutableStateOf(timetables.firstOrNull()?.id)
    }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Weekly Session Prep, 1 = Persistent Course Tasks
    var showAddItemDialog by remember { mutableStateOf(false) }

    val selectedClass = timetables.find { it.id == selectedClassId } ?: timetables.firstOrNull()
    val effectiveSelectedKey = selectedClass?.courseCode?.ifBlank { selectedClass.courseName } ?: ""
    val coursePreps = if (selectedClass != null) {
        preparations.filter {
            it.timetableId == selectedClass.id ||
                (effectiveSelectedKey.isNotBlank() && it.courseCode.equals(effectiveSelectedKey, ignoreCase = true))
        }
    } else emptyList()

    val filteredPreps = remember(coursePreps, selectedTab) {
        if (selectedTab == 0) coursePreps.filter { it.isRecurringWeekly }
        else coursePreps.filter { !it.isRecurringWeekly }
    }

    val latestToughCheckIn = remember(checkIns, selectedClass) {
        if (selectedClass == null) null
        else {
            val cutoff = System.currentTimeMillis() - (14L * 24 * 60 * 60 * 1000L)
            checkIns.firstOrNull { entry ->
                entry.rating.equals("Tough", ignoreCase = true) &&
                    entry.createdAtMillis >= cutoff &&
                    (entry.courseName.equals(selectedClass.courseName, ignoreCase = true) ||
                        (selectedClass.courseCode.isNotBlank() &&
                            entry.courseCode.equals(selectedClass.courseCode, ignoreCase = true)))
            }
        }
    }

    val completedCount = filteredPreps.count { it.isCompleted }
    val totalCount = filteredPreps.size
    val progressFraction = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(targetValue = progressFraction, label = "prep_progress")

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (selectedClass != null) {
                FloatingActionButton(
                    onClick = { showAddItemDialog = true },
                    containerColor = palette.primary,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.testTag("fab_add_prep")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.prepAddTaskButton)
                }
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
                title = "${strings.prepScreenTitle} 🎒",
                subtitle = strings.prepScreenSubtitle,
                onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
            )

            // Course Selector Chips
            if (timetables.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    items(timetables, key = { it.id }) { item ->
                        val isSelected = (selectedClass?.id == item.id)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedClassId = item.id },
                            label = {
                                Text(
                                    text = "${item.courseName} (${localizedPrepSessionType(item.type, strings)})",
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            if (selectedClass == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(strings.prepNoCoursesFound, color = palette.textSecondary)
                }
            } else {
                // Weekly Reset vs Persistent Course Tasks Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = {
                            Text(
                                text = strings.prepTabSessionWeekly,
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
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
                            .testTag("prep_tab_weekly")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = {
                            Text(
                                text = strings.prepTabCourseTasks,
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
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
                            .testTag("prep_tab_persistent")
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Course Details & Readiness Hero Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                            shape = RoundedCornerShape(22.dp),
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
                                            selectedClass.type.equals("Tutorial", ignoreCase = true) ||
                                            selectedClass.type.equals("Seminar", ignoreCase = true)
                                        ) Color(0xFF0984E3) else Color(0xFF6C5CE7),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = localizedPrepSessionType(selectedClass.type, strings).uppercase(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isSw) {
                                            "$completedCount / $totalCount zimekamilika"
                                        } else {
                                            "$completedCount / $totalCount completed"
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = palette.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = selectedClass.courseName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                val prepSubline = listOfNotNull(
                                    selectedClass.courseCode.takeIf {
                                        it.isNotBlank() && !it.equals(selectedClass.courseName, ignoreCase = true)
                                    },
                                    selectedClass.room.takeIf { it.isNotBlank() }?.let { strings.roomPrefix(it) }
                                ).joinToString(" • ")
                                if (prepSubline.isNotEmpty()) {
                                    Text(
                                        text = prepSubline,
                                        fontSize = 13.sp,
                                        color = palette.textSecondary
                                    )
                                }

                                if (selectedClass.lecturer.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = strings.lecturerPrefix(selectedClass.lecturer),
                                        fontSize = 12.sp,
                                        color = palette.textSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                LinearProgressIndicator(
                                    progress = { animatedProgress },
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

                    // Tough Lecture Check-In Note Callout (if any recent "Tough" check-in exists for this course)
                    if (latestToughCheckIn != null) {
                        item {
                            Surface(
                                color = Color(0xFFF39C12).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color(0xFFF39C12).copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(text = "😕", fontSize = 20.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = strings.prepToughNoteBannerTitle,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFD35400)
                                        )
                                        Text(
                                            text = latestToughCheckIn.note.ifBlank {
                                                if (isSw) {
                                                    "Kipindi kilichopita kilikuwa kigumu — pitia mada kabla ya kipindi kijacho."
                                                } else {
                                                    "Marked tough in your last lecture check-in — review key notes before class."
                                                }
                                            },
                                            fontSize = 12.sp,
                                            color = palette.textPrimary,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Auto-reset explainer banner on Weekly Session tab
                    if (selectedTab == 0) {
                        item {
                            Surface(
                                color = palette.primary.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Autorenew,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.prepAutoResetBanner,
                                        fontSize = 11.sp,
                                        color = palette.textSecondary,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    if (filteredPreps.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                ) {
                                    Text(
                                        text = if (selectedTab == 0) strings.prepEmptySessionList else strings.prepEmptyPersistentList,
                                        fontSize = 13.sp,
                                        color = palette.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { showAddItemDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.prepAddTaskButton, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredPreps, key = { it.id }) { prepItem ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (prepItem.isCompleted) palette.cardBackground.copy(alpha = 0.6f)
                                    else palette.cardBackground
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.togglePreparation(prepItem) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Checkbox(
                                        checked = prepItem.isCompleted,
                                        onCheckedChange = { viewModel.togglePreparation(prepItem) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = palette.primary,
                                            uncheckedColor = palette.cardBorder
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prepItem.title,
                                            fontWeight = if (prepItem.isCompleted) FontWeight.Normal else FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = if (prepItem.isCompleted) palette.textSecondary else palette.textPrimary,
                                            textDecoration = if (prepItem.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = localizedPrepCategory(prepItem.category, strings),
                                                fontSize = 11.sp,
                                                color = palette.primary
                                            )
                                            if (prepItem.isRecurringWeekly) {
                                                Text(
                                                    text = "• ${if (isSw) "Hujirudia kila wiki" else "Weekly reset"}",
                                                    fontSize = 10.sp,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.deletePreparation(prepItem) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.delete,
                                            tint = palette.textSecondary.copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Motivational Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.primaryContainer.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(text = "💡", fontSize = 24.sp, modifier = Modifier.padding(end = 12.dp))
                                Text(
                                    text = strings.prepMotivationalTip,
                                    fontSize = 12.sp,
                                    color = palette.onPrimaryContainer,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Checklist Item Dialog
    if (showAddItemDialog && selectedClass != null) {
        var newItemText by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Equipment") }
        var isRecurringWeekly by remember(selectedTab) { mutableStateOf(selectedTab == 0) }

        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = {
                Text(
                    text = strings.prepAddDialogTitle,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newItemText,
                        onValueChange = { newItemText = it },
                        label = { Text(strings.prepTaskTitleLabel) },
                        placeholder = {
                            Text(if (isSw) "mf. Beba kikokotoo au daftari" else "e.g. Bring scientific calculator")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_prep_title")
                    )

                    Text("${strings.prepCategoryLabel}:", fontSize = 12.sp, color = palette.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Equipment", "Reading", "Notes", "Exercise").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = {
                                    Text(
                                        text = localizedPrepCategory(cat, strings),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Surface(
                        color = palette.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.prepRecurringToggleLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = strings.prepRecurringToggleDesc,
                                    fontSize = 10.sp,
                                    color = palette.textSecondary,
                                    lineHeight = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = isRecurringWeekly,
                                onCheckedChange = { isRecurringWeekly = it }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newItemText.isNotBlank()) {
                            viewModel.addPreparation(
                                timetableId = selectedClass.id,
                                courseCode = selectedClass.courseCode.ifBlank { selectedClass.courseName },
                                title = newItemText.trim(),
                                category = category,
                                isRecurringWeekly = isRecurringWeekly
                            )
                            showAddItemDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text(strings.add, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddItemDialog = false }) {
                    Text(strings.cancel, color = palette.textSecondary)
                }
            }
        )
    }
}

private fun localizedPrepCategory(category: String, strings: AppStrings): String {
    return when {
        category.equals("Equipment", ignoreCase = true) -> strings.prepCategoryEquipment
        category.equals("Reading", ignoreCase = true) -> strings.prepCategoryReading
        category.equals("Notes", ignoreCase = true) -> strings.prepCategoryNotes
        category.equals("Exercise", ignoreCase = true) -> strings.prepCategoryExercise
        else -> category
    }
}

private fun localizedPrepSessionType(type: String, strings: AppStrings): String {
    return when {
        type.equals("Lecture", ignoreCase = true) || type.equals("Theory", ignoreCase = true) -> strings.typeLecture
        type.equals("Tutorial", ignoreCase = true) || type.equals("Seminar", ignoreCase = true) -> strings.typeTutorial
        type.contains("Practical", ignoreCase = true) -> strings.typePractical
        type.equals("Self Study", ignoreCase = true) -> strings.typeSelfStudy
        else -> type
    }
}
