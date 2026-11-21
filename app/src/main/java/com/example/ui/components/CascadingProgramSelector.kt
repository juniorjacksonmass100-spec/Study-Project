package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.UniversityTimetablesCatalog
import com.example.data.model.ProgramEntity
import com.example.data.model.UserProfile
import com.example.ui.theme.LocalTimeThemePalette

data class ProgramSelection(
    val university: String,
    val campus: String,
    val course: String,
    val yearLevel: Int,
    val stream: String,
    val groupName: String
)

fun resolveSelectionFromProfile(
    programs: List<ProgramEntity>,
    profile: UserProfile
): ProgramSelection {
    val exact = programs.find { it.stream == profile.stream }
    if (exact != null) {
        val validGroups = exact.availableGroups()
        val chosenGroup = if (profile.groupName in validGroups) profile.groupName else validGroups.first()
        return ProgramSelection(
            university = exact.university,
            campus = exact.campus,
            course = exact.course,
            yearLevel = exact.yearLevel,
            stream = exact.stream,
            groupName = chosenGroup
        )
    }
    val fallback = programs.firstOrNull()
    return if (fallback != null) {
        ProgramSelection(
            university = fallback.university,
            campus = fallback.campus,
            course = fallback.course,
            yearLevel = fallback.yearLevel,
            stream = fallback.stream,
            groupName = fallback.availableGroups().first()
        )
    } else {
        ProgramSelection(
            university = profile.university.ifBlank { "IFM" },
            campus = profile.campus.ifBlank { "Main Campus" },
            course = profile.course.ifBlank { "BEF" },
            yearLevel = profile.yearLevel.coerceIn(1, 4),
            stream = profile.stream.ifBlank { "BEF 2A" },
            groupName = profile.groupName.ifBlank { "G1" }
        )
    }
}

private data class CourseCatalogItem(
    val code: String,
    val name: String,
    val years: List<Int>,
    val streamCount: Int
)

/**
 * Multi-university cascading academic catalogue selector:
 * University (IFM, DIT, DMI...) -> Campus -> Searchable Course Catalogue -> Year -> Stream -> Group.
 * Dynamically adapts to all programmes fetched from cloud + bundled offline catalog.
 */
@Composable
fun CascadingProgramSelector(
    programs: List<ProgramEntity>,
    selection: ProgramSelection,
    onSelectionChange: (ProgramSelection) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalTimeThemePalette.current
    var showCourseDialog by remember { mutableStateOf(false) }

    val universities = remember(programs) {
        val preferredOrder = listOf("IFM", "DIT", "DMI", "SFUCHAS")
        programs.map { it.university }
            .distinct()
            .sortedWith(
                compareBy<String> {
                    val idx = preferredOrder.indexOf(it.uppercase())
                    if (idx >= 0) idx else 99
                }.thenBy { it }
            )
            .ifEmpty { listOf("IFM") }
    }
    val effectiveUni = if (selection.university in universities) selection.university else universities.first()

    val campuses = remember(programs, effectiveUni) {
        programs.filter { it.university == effectiveUni }
            .map { it.campus }
            .distinct()
            .ifEmpty { listOf("Main Campus") }
    }
    val effectiveCampus = if (selection.campus in campuses) selection.campus else campuses.first()

    val courseCatalog = remember(programs, effectiveUni, effectiveCampus) {
        programs.filter { it.university == effectiveUni && it.campus == effectiveCampus }
            .groupBy { it.course }
            .map { (code, list) ->
                CourseCatalogItem(
                    code = code,
                    name = list.first().courseName,
                    years = list.map { it.yearLevel }.distinct().sorted(),
                    streamCount = list.size
                )
            }
            .sortedBy { it.code }
    }

    val effectiveCourse = if (courseCatalog.any { it.code == selection.course }) {
        selection.course
    } else {
        courseCatalog.firstOrNull()?.code ?: selection.course
    }
    val effectiveCourseName = courseCatalog.find { it.code == effectiveCourse }?.name ?: effectiveCourse

    val years = remember(programs, effectiveUni, effectiveCampus, effectiveCourse) {
        programs.filter {
            it.university == effectiveUni &&
                it.campus == effectiveCampus &&
                it.course == effectiveCourse
        }.map { it.yearLevel }.distinct().sorted().ifEmpty { listOf(1, 2, 3) }
    }
    val effectiveYear = if (selection.yearLevel in years) selection.yearLevel else years.first()

    val matchingPrograms = remember(programs, effectiveUni, effectiveCampus, effectiveCourse, effectiveYear) {
        programs.filter {
            it.university == effectiveUni &&
                it.campus == effectiveCampus &&
                it.course == effectiveCourse &&
                it.yearLevel == effectiveYear
        }
    }
    val selectedProgram = matchingPrograms.find { it.stream == selection.stream } ?: matchingPrograms.firstOrNull()
    val effectiveStream = selectedProgram?.stream ?: selection.stream
    val availableGroups = selectedProgram?.availableGroups() ?: listOf("ALL")
    val effectiveGroup = if (selection.groupName in availableGroups) selection.groupName else availableGroups.first()

    // Ensure parent state stays normalized if upstream list changed
    LaunchedEffect(
        effectiveUni, effectiveCampus, effectiveCourse, effectiveYear, effectiveStream, effectiveGroup
    ) {
        if (selection.university != effectiveUni ||
            selection.campus != effectiveCampus ||
            selection.course != effectiveCourse ||
            selection.yearLevel != effectiveYear ||
            selection.stream != effectiveStream ||
            selection.groupName != effectiveGroup
        ) {
            onSelectionChange(
                ProgramSelection(
                    university = effectiveUni,
                    campus = effectiveCampus,
                    course = effectiveCourse,
                    yearLevel = effectiveYear,
                    stream = effectiveStream,
                    groupName = effectiveGroup
                )
            )
        }
    }

    fun selectHierarchy(
        uni: String = effectiveUni,
        campus: String = effectiveCampus,
        course: String = effectiveCourse,
        year: Int = effectiveYear,
        stream: String = effectiveStream,
        group: String = effectiveGroup
    ) {
        val nextCampuses = programs.filter { it.university == uni }.map { it.campus }.distinct()
        val finalCampus = if (campus in nextCampuses) campus else (nextCampuses.firstOrNull() ?: campus)

        val nextCourses = programs.filter { it.university == uni && it.campus == finalCampus }
            .map { it.course }.distinct()
        val finalCourse = if (course in nextCourses) course else (nextCourses.firstOrNull() ?: course)

        val nextYears = programs.filter {
            it.university == uni && it.campus == finalCampus && it.course == finalCourse
        }.map { it.yearLevel }.distinct().sorted()
        val finalYear = if (year in nextYears) year else (nextYears.firstOrNull() ?: year)

        val nextProgs = programs.filter {
            it.university == uni &&
                it.campus == finalCampus &&
                it.course == finalCourse &&
                it.yearLevel == finalYear
        }
        val finalProg = nextProgs.find { it.stream == stream } ?: nextProgs.firstOrNull()
        val finalStream = finalProg?.stream ?: stream
        val nextGroups = finalProg?.availableGroups() ?: listOf(group)
        val finalGroup = if (group in nextGroups) group else nextGroups.first()

        onSelectionChange(
            ProgramSelection(
                university = uni,
                campus = finalCampus,
                course = finalCourse,
                yearLevel = finalYear,
                stream = finalStream,
                groupName = finalGroup
            )
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. University Institution Cards
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("selector_university"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Select University / Institute",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = "${universities.size} institutions",
                    fontSize = 11.sp,
                    color = palette.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                universities.forEach { uni ->
                    val isSelected = uni == effectiveUni
                    val uniCourseCount = remember(programs, uni) {
                        programs.filter { it.university == uni }.map { it.course }.distinct().size
                    }
                    Surface(
                        color = if (isSelected) palette.primary else palette.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) palette.primary else palette.cardBorder.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = enabled) { selectHierarchy(uni = uni) }
                            .testTag("selector_university_$uni")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = if (isSelected) Color.White else palette.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = uni,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isSelected) Color.White else palette.textPrimary
                                )
                            }
                            Text(
                                text = "$uniCourseCount ${if (uniCourseCount == 1) "course" else "courses"}",
                                fontSize = 10.sp,
                                color = if (isSelected) Color.White.copy(alpha = 0.85f) else palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Full university name + campus badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${UniversityTimetablesCatalog.getUniversityFullName(effectiveUni)} • $effectiveCampus",
                    fontSize = 11.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (campuses.size > 1) {
                    DropdownPickerInline(
                        label = effectiveCampus,
                        options = campuses,
                        enabled = enabled,
                        onSelect = { selectHierarchy(campus = it) },
                        modifier = Modifier.testTag("selector_campus")
                    )
                } else {
                    Box(modifier = Modifier.testTag("selector_campus"))
                }
            }
        }

        // 2. Searchable Course Catalogue Card
        Surface(
            color = palette.surfaceVariant.copy(alpha = if (enabled) 0.55f else 0.35f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.cardBorder.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = enabled && courseCatalog.isNotEmpty()) { showCourseDialog = true }
                .testTag("selector_course")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Course / Degree Programme (${courseCatalog.size} available)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "$effectiveCourse — $effectiveCourseName",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Browse Courses",
                    tint = palette.textSecondary
                )
            }
        }

        // 3. Year of Study (1, 2, 3...)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Year of Study",
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                years.forEach { yr ->
                    val selected = yr == effectiveYear
                    FilterChip(
                        selected = selected,
                        onClick = { if (enabled) selectHierarchy(year = yr) },
                        enabled = enabled,
                        label = {
                            Text(
                                text = "Year $yr",
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("selector_year_$yr")
                    )
                }
            }
        }

        // 4. Stream / Track Selection
        if (matchingPrograms.size > 1 || (matchingPrograms.size == 1 && matchingPrograms.first().streamLabel != "All Students")) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Stream / Track",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                matchingPrograms.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { prog ->
                            val selected = prog.stream == effectiveStream
                            val label = if (prog.streamLabel.startsWith("Track:")) {
                                prog.streamLabel.removePrefix("Track:").trim()
                            } else {
                                prog.stream
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { if (enabled) selectHierarchy(stream = prog.stream) },
                                enabled = enabled,
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 5. Tutorial Group Selection
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Tutorial Group",
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
            if (availableGroups.size == 1 && availableGroups.first() == "ALL") {
                Surface(
                    color = palette.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "All Lectures & Sessions Included ($effectiveStream)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableGroups.forEach { group ->
                        val selected = group == effectiveGroup
                        val label = if (group == "ALL") "All" else "G${group.removePrefix("G")}"
                        FilterChip(
                            selected = selected,
                            onClick = { if (enabled) selectHierarchy(group = group) },
                            enabled = enabled,
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("selector_group_$group")
                        )
                    }
                }
            }
        }
    }

    if (showCourseDialog) {
        CourseCatalogDialog(
            university = effectiveUni,
            campus = effectiveCampus,
            courses = courseCatalog,
            selectedCourseCode = effectiveCourse,
            onSelect = { chosenCode ->
                showCourseDialog = false
                selectHierarchy(course = chosenCode)
            },
            onDismiss = { showCourseDialog = false }
        )
    }
}

@Composable
private fun DropdownPickerInline(
    label: String,
    options: List<String>,
    enabled: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        TextButton(
            onClick = { if (enabled) expanded = true },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.heightIn(min = 32.dp)
        ) {
            Text(text = "Change", fontSize = 11.sp, color = palette.primary, fontWeight = FontWeight.Bold)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(palette.surface)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontSize = 13.sp,
                            fontWeight = if (option == label) FontWeight.Bold else FontWeight.Normal,
                            color = if (option == label) palette.primary else palette.textPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun CourseCatalogDialog(
    university: String,
    campus: String,
    courses: List<CourseCatalogItem>,
    selectedCourseCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    var query by remember { mutableStateOf("") }

    val filteredCourses = remember(courses, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) courses
        else courses.filter {
            it.code.lowercase().contains(q) || it.name.lowercase().contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$university Course Catalogue",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${UniversityTimetablesCatalog.getUniversityFullName(university)} • $campus",
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search course code or title...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(filteredCourses, key = { it.code }) { item ->
                        val isSelected = item.code == selectedCourseCode
                        val yrsText = if (item.years.size == 1) {
                            "Year ${item.years.first()}"
                        } else {
                            "Years ${item.years.first()}–${item.years.last()}"
                        }
                        Surface(
                            color = if (isSelected) palette.primaryContainer else palette.cardBackground,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) palette.primary else palette.cardBorder.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(item.code) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Surface(
                                    color = palette.primary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = item.code,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = palette.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "$yrsText • ${item.streamCount} ${if (item.streamCount == 1) "stream" else "streams"}",
                                        fontSize = 11.sp,
                                        color = palette.textSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = palette.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
