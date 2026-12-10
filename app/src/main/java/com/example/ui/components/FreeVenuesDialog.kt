package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FreeVenuesFinder
import com.example.data.ScheduleStateHelper
import com.example.data.model.ProgramEntity
import com.example.data.model.TimetableItem
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.LocalTimeThemePalette
import java.util.Calendar
import java.util.Locale

@Composable
fun FreeVenuesDialog(
    university: String,
    programs: List<ProgramEntity>,
    localTimetables: List<TimetableItem>,
    initialDayOfWeek: Int = ScheduleStateHelper.calendarDayToIsoDay(Calendar.getInstance().get(Calendar.DAY_OF_WEEK)),
    onDismiss: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val defaultWindow = remember { FreeVenuesFinder.defaultTimeWindow() }
    var selectedDay by remember { mutableIntStateOf(initialDayOfWeek.coerceIn(1, 7)) }
    var selectedWindow by remember { mutableStateOf(defaultWindow) }
    var searchQuery by remember { mutableStateOf("") }
    var showOccupied by remember { mutableStateOf(false) }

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

    val timeWindows = remember(defaultWindow, strings.freeVenuesNowChip) {
        listOf(
            "${strings.freeVenuesNowChip} (${defaultWindow.first}-${defaultWindow.second})" to defaultWindow,
            "08:00-10:00" to ("08:00" to "10:00"),
            "10:00-12:00" to ("10:00" to "12:00"),
            "12:00-14:00" to ("12:00" to "14:00"),
            "14:00-16:00" to ("14:00" to "16:00"),
            "16:00-18:00" to ("16:00" to "18:00"),
            "18:00-20:00" to ("18:00" to "20:00")
        )
    }

    val result = remember(university, programs, localTimetables, selectedDay, selectedWindow) {
        FreeVenuesFinder.findFreeVenues(
            context = context,
            programs = programs,
            localTimetables = localTimetables,
            university = university,
            dayOfWeek = selectedDay,
            slotStartHHmm = selectedWindow.first,
            slotEndHHmm = selectedWindow.second
        )
    }

    val filteredFree = remember(result.freeVenues, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) result.freeVenues
        else result.freeVenues.filter {
            it.roomName.lowercase(Locale.US).contains(q) ||
                it.nextSessionSummary.orEmpty().lowercase(Locale.US).contains(q)
        }
    }

    val filteredOccupied = remember(result.occupiedVenues, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) result.occupiedVenues
        else result.occupiedVenues.filter {
            it.roomName.lowercase(Locale.US).contains(q) ||
                it.courseLabel.lowercase(Locale.US).contains(q) ||
                it.stream.lowercase(Locale.US).contains(q)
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
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f)
                .testTag("free_venues_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = palette.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MeetingRoom,
                                contentDescription = strings.freeVenuesDialogTitle,
                                tint = palette.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.freeVenuesDialogTitle} • ${result.university}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.freeVenuesDialogBody,
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_free_venues_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.close, tint = palette.textPrimary)
                    }
                }

                // Day Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(days, key = { it.first }) { (dayNum, label) ->
                        FilterChip(
                            selected = selectedDay == dayNum,
                            onClick = { selectedDay = dayNum },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                // Time Window Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(timeWindows) { (label, window) ->
                        FilterChip(
                            selected = selectedWindow == window,
                            onClick = { selectedWindow = window },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }

                // Search Room Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text(strings.freeVenuesSearchHint, fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_free_venues_search")
                )

                // Count Header + Occupied Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.freeVenuesFreeCount(filteredFree.size),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF00B894)
                    )
                    if (filteredOccupied.isNotEmpty()) {
                        TextButton(
                            onClick = { showOccupied = !showOccupied },
                            modifier = Modifier.testTag("toggle_occupied_venues")
                        ) {
                            Text(
                                text = if (showOccupied) strings.freeVenuesHideOccupied else strings.freeVenuesShowOccupied(filteredOccupied.size),
                                fontSize = 12.sp,
                                color = palette.primary
                            )
                        }
                    }
                }

                if (result.totalKnownRooms == 0) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Text(
                            text = strings.freeVenuesNoData,
                            fontSize = 13.sp,
                            color = palette.textSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredFree, key = { "free_${it.roomName}" }) { venue ->
                            Surface(
                                color = palette.cardBackground,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(Color(0xFF00B894), shape = RoundedCornerShape(50))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = venue.roomName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = palette.textPrimary
                                        )
                                        val nextHint = venue.nextSessionSummary?.let { " • $it" }.orEmpty()
                                        Text(
                                            text = (venue.freeUntil?.let { strings.freeVenuesFreeUntil(it) } ?: strings.freeVenuesFreeAllDay) + nextHint,
                                            fontSize = 11.sp,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (showOccupied && filteredOccupied.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.freeVenuesOccupiedCount(filteredOccupied.size),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFFE17055)
                                )
                            }
                            items(filteredOccupied, key = { "occ_${it.roomName}_${it.stream}" }) { venue ->
                                Surface(
                                    color = palette.cardBackground.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(Color(0xFFE17055), shape = RoundedCornerShape(50))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = venue.roomName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = "${strings.freeVenuesBusyUntil(venue.busyUntil)} • ${venue.courseLabel} (${venue.stream})",
                                                fontSize = 11.sp,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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
    }
}
