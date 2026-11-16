package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.School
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
            yearLevel = profile.yearLevel.coerceIn(1, 3),
            stream = profile.stream.ifBlank { "BEF 2A" },
            groupName = profile.groupName.ifBlank { "G1" }
        )
    }
}

/**
 * Clean cascading selector:
 * University -> Campus -> Course -> Year -> Stream / Track -> Tutorial Group.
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

    val universities = remember(programs) {
        programs.map { it.university }.distinct().ifEmpty { listOf("IFM") }
    }
    val effectiveUni = if (selection.university in universities) selection.university else universities.first()

    val campuses = remember(programs, effectiveUni) {
        programs.filter { it.university == effectiveUni }
            .map { it.campus }
            .distinct()
            .ifEmpty { listOf("Main Campus") }
    }
    val effectiveCampus = if (selection.campus in campuses) selection.campus else campuses.first()

    val courses = remember(programs, effectiveUni, effectiveCampus) {
        programs.filter { it.university == effectiveUni && it.campus == effectiveCampus }
            .map { it.course to it.courseName }
            .distinctBy { it.first }
    }
    val effectiveCourse = if (courses.any { it.first == selection.course }) {
        selection.course
    } else {
        courses.firstOrNull()?.first ?: selection.course
    }
    val effectiveCourseName = courses.find { it.first == effectiveCourse }?.second ?: effectiveCourse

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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. University & Campus Row (clean pill when single, interactive dropdown when expanded with new campuses/universities)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DropdownPickerBox(
                label = "University",
                selectedText = effectiveUni,
                options = universities.map { it to it },
                enabled = enabled && universities.size > 1,
                onSelect = { newUni -> selectHierarchy(uni = newUni) },
                modifier = Modifier.weight(1f).testTag("selector_university")
            )
            DropdownPickerBox(
                label = "Campus",
                selectedText = effectiveCampus,
                options = campuses.map { it to it },
                enabled = enabled && campuses.size > 1,
                onSelect = { newCampus -> selectHierarchy(campus = newCampus) },
                modifier = Modifier.weight(1f).testTag("selector_campus")
            )
        }

        // 2. Course / Degree Programme Picker
        DropdownPickerBox(
            label = "Course / Programme",
            selectedText = "$effectiveCourse — $effectiveCourseName",
            options = courses.map { (code, name) -> code to "$code — $name" },
            enabled = enabled && courses.isNotEmpty(),
            onSelect = { newCourse -> selectHierarchy(course = newCourse) },
            leadingIcon = Icons.Default.School,
            modifier = Modifier.fillMaxWidth().testTag("selector_course")
        )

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
                        text = "All Sessions Included ($effectiveStream)",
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
}

@Composable
private fun DropdownPickerBox(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val palette = LocalTimeThemePalette.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            color = palette.surfaceVariant.copy(alpha = if (enabled) 0.55f else 0.35f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = enabled && options.size > 1) { expanded = true }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary
                    )
                    Text(
                        text = selectedText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (options.size > 1) {
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Choose $label",
                        tint = palette.textSecondary
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 240.dp, max = 340.dp)
                .heightIn(max = 360.dp)
                .background(palette.surface)
        ) {
            options.forEach { (key, display) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = display,
                            fontSize = 13.sp,
                            fontWeight = if (display == selectedText) FontWeight.Bold else FontWeight.Normal,
                            color = if (display == selectedText) palette.primary else palette.textPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(key)
                    }
                )
            }
        }
    }
}
