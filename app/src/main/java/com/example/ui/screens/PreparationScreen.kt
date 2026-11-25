package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PreparationItem
import com.example.data.model.TimetableItem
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
    val timetables by viewModel.allTimetables.collectAsState()
    val preparations by viewModel.allPreparations.collectAsState()

    var selectedClassId by remember(timetables) {
        mutableStateOf(timetables.firstOrNull()?.id)
    }

    var showAddItemDialog by remember { mutableStateOf(false) }

    val selectedClass = timetables.find { it.id == selectedClassId } ?: timetables.firstOrNull()
    val effectiveSelectedKey = selectedClass?.courseCode?.ifBlank { selectedClass.courseName } ?: ""
    val currentPreps = if (selectedClass != null) {
        preparations.filter { it.timetableId == selectedClass.id || it.courseCode == effectiveSelectedKey }
    } else emptyList()

    val completedCount = currentPreps.count { it.isCompleted }
    val totalCount = currentPreps.size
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
                    modifier = Modifier
                        .testTag("fab_add_prep")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Checklist Item")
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
            // Header with Back to Home
            ScreenBackHeader(
                title = "Preparation 🎒",
                subtitle = "Checklists for lectures, tutorials & labs",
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
                                    text = "${item.courseName} (${item.type})",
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
                    Text("No timetable courses found. Add a class in Timetable first.", color = palette.textSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Course Details & Readiness Hero Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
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
                                            text = selectedClass.type.uppercase(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "$completedCount / $totalCount completed",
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
                                    selectedClass.room.takeIf { it.isNotBlank() }?.let { "Room: $it" }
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
                                        text = "Instructor: ${selectedClass.lecturer}",
                                        fontSize = 12.sp,
                                        color = palette.textSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Progress Bar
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

                    // Checklist Section Title
                    item {
                        Text(
                            text = "Preparation Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }

                    // Checklist Items
                    items(currentPreps, key = { it.id }) { prepItem ->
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
                                    Text(
                                        text = prepItem.category,
                                        fontSize = 11.sp,
                                        color = palette.primary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deletePreparation(prepItem) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Delete",
                                        tint = palette.textSecondary.copy(alpha = 0.5f),
                                        modifier = Modifier.size(16.dp)
                                    )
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
                                    text = "A little preparation goes a long way! Packing your notes and reviewing formulas in advance reduces anxiety and boosts grades.",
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

        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = {
                Text(
                    text = "Add Preparation Item",
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newItemText,
                        onValueChange = { newItemText = it },
                        label = { Text("What do you need to prepare?") },
                        placeholder = { Text("e.g. Bring scientific calculator") },
                        modifier = Modifier.fillMaxWidth().testTag("input_prep_title")
                    )

                    Text("Category:", fontSize = 12.sp, color = palette.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Equipment", "Reading", "Notes", "Exercise").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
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
                                category = category
                            )
                            showAddItemDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Add Item", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddItemDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}
