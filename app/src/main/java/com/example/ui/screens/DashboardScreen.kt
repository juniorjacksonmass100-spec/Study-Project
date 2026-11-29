package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.R
import com.example.data.HeroScheduleState
import com.example.data.ScheduleStateHelper
import com.example.data.model.TimetableItem
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.AppUpdatesDialog
import com.example.ui.components.AppUpdatesQuickActionCard
import com.example.ui.components.CampusNewsBottomSheet
import com.example.ui.components.CascadingProgramSelector
import com.example.ui.components.DeveloperContactCard
import com.example.ui.components.EndOfDayCompanion
import com.example.ui.components.FreeVenuesComingSoonDialog
import com.example.ui.components.NewsTickerBanner
import com.example.ui.components.NotificationStatusStrip
import com.example.ui.components.ReportErrorQuickActionCard
import com.example.ui.components.resolveSelectionFromProfile
import com.example.ui.theme.LocalTimeThemePalette
import com.example.ui.theme.TimeThemeEngine
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val context = LocalContext.current
    val profile by viewModel.userProfile.collectAsState()
    val programs by viewModel.allPrograms.collectAsState()
    val timetables by viewModel.allTimetables.collectAsState()
    val reminders by viewModel.allReminders.collectAsState()
    val routines by viewModel.allRoutines.collectAsState()
    val announcements by viewModel.activeAnnouncements.collectAsState()
    val category by viewModel.currentCategory.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()
    val appReleases by viewModel.appReleases.collectAsState()
    val latestUpdateCandidate by viewModel.latestUpdateCandidate.collectAsState()
    val availableUpdate by viewModel.availableUpdate.collectAsState()

    var showSwitchGroupDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showNewsSheet by remember { mutableStateOf(false) }
    var showFreeVenuesDialog by remember { mutableStateOf(false) }
    var showAppUpdatesDialog by remember { mutableStateOf(false) }

    val hasAppUpdateAvailable = remember(appReleases, latestUpdateCandidate, availableUpdate) {
        val newestRemoteCode = maxOf(
            latestUpdateCandidate?.latestAppVersion ?: 0,
            availableUpdate?.latestAppVersion ?: 0,
            appReleases.firstOrNull()?.versionCode ?: 0
        )
        newestRemoteCode > BuildConfig.VERSION_CODE
    }

    LaunchedEffect(syncMessage) {
        if (syncMessage != null) {
            Toast.makeText(context, syncMessage, Toast.LENGTH_SHORT).show()
            viewModel.clearSyncMessage()
        }
    }

    val currentDayOfWeek = remember(category) {
        ScheduleStateHelper.calendarDayToIsoDay(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }

    val todayTimetables by remember(timetables, currentDayOfWeek) {
        derivedStateOf {
            timetables
                .filter { it.dayOfWeek == currentDayOfWeek && it.isEnabled }
                .sortedBy { it.startTime }
        }
    }

    val lecturesCount by remember(todayTimetables) {
        derivedStateOf {
            todayTimetables.count {
                it.type.equals("Lecture", ignoreCase = true) ||
                    it.type.equals("Theory", ignoreCase = true)
            }
        }
    }
    val tutorialsCount by remember(todayTimetables) {
        derivedStateOf {
            todayTimetables.count {
                it.type.equals("Tutorial", ignoreCase = true) ||
                    it.type.equals("Seminar", ignoreCase = true) ||
                    it.type.contains("Practical", ignoreCase = true)
            }
        }
    }
    val pendingRemindersCount by remember(reminders) {
        derivedStateOf { reminders.count { !it.isCompleted } }
    }
    val doneCount by remember(reminders, routines) {
        derivedStateOf { reminders.count { it.isCompleted } + routines.count { it.isCompleted } }
    }

    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()) }
    val hhmmFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val now = remember(category) { Date() }
    val currentTimeStr = remember(now) { hhmmFmt.format(now) }
    val timeFormat = remember(now) { timeFmt.format(now) }
    val dateFormat = remember(now) { dateFmt.format(now) }

    val heroState by remember(timetables, currentDayOfWeek, currentTimeStr) {
        derivedStateOf {
            ScheduleStateHelper.computeHeroState(
                allTimetables = timetables,
                currentDayOfWeek = currentDayOfWeek,
                currentTimeStr = currentTimeStr
            )
        }
    }

    val displayName = profile.name.ifBlank { "Student" }
    val groupSummary = if (profile.groupName == "ALL") "All" else "Group ${profile.groupName.removePrefix("G")}"
    val greetingMessage = remember(category, displayName) {
        TimeThemeEngine.getRandomGreeting(category, displayName)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Personal Welcome Header
        item(key = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .border(2.dp, palette.primary, CircleShape)
                        .clickable { viewModel.navigateTo(AppScreen.PERSONALISATION) }
                        .testTag("dashboard_profile_avatar"),
                    contentAlignment = Alignment.Center
                ) {
                    val avatarPath = profile.avatarUri
                    val avatarFile = remember(avatarPath) { avatarPath?.let { File(it) } }
                    if (avatarFile != null && avatarFile.exists()) {
                        AsyncImage(
                            model = remember(avatarFile.absolutePath) {
                                ImageRequest.Builder(context)
                                    .data(avatarFile)
                                    .size(200, 200)
                                    .build()
                            },
                            contentDescription = "Avatar",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.avatar_student),
                            contentDescription = "Default Avatar",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, $displayName! ${category.icon}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${profile.stream} • $groupSummary • $dateFormat • $timeFormat",
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                }

                IconButton(
                    onClick = { viewModel.sendTestNotification() },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .testTag("dashboard_notification_bell")
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notification Bell",
                        tint = palette.primary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { showSignOutDialog = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .testTag("dashboard_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = Color(0xFFD63031)
                    )
                }
            }
        }

        // 1a-pre. WhatsApp-Style Category Status Strip (Online Announcements + Offline Cache & Today's Classes)
        item(key = "notification_status_strip") {
            NotificationStatusStrip(
                announcements = announcements,
                todayClasses = todayTimetables,
                currentTimeStr = currentTimeStr,
                universityLabel = profile.university,
                hasAppUpdateAvailable = hasAppUpdateAvailable,
                reducedMotion = profile.reducedMotion,
                onMarkAnnouncementRead = { announcementId ->
                    viewModel.markAnnouncementRead(announcementId)
                },
                onOpenNewsSheet = {
                    showNewsSheet = true
                    viewModel.markAllAnnouncementsRead()
                },
                onOpenAppUpdates = { showAppUpdatesDialog = true },
                onOpenTimetable = { viewModel.navigateTo(AppScreen.TIMETABLE) }
            )
        }

        // 1a. Slim News & Live Schedule Ticker Banner (Online Admin Broadcasts + Offline Today Feed)
        item(key = "news_ticker") {
            NewsTickerBanner(
                announcements = announcements,
                todayClasses = todayTimetables,
                currentTimeStr = currentTimeStr,
                reducedMotion = profile.reducedMotion,
                onClick = {
                    showNewsSheet = true
                    viewModel.markAllAnnouncementsRead()
                }
            )
        }

        // 1b. Quick Stream & Group Switcher + Timetable Access Bar
        item(key = "stream_switcher") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${profile.university} • ${profile.campus} • Year ${profile.yearLevel}",
                                fontSize = 11.sp,
                                color = palette.textSecondary
                            )
                            Text(
                                text = "${profile.stream} • $groupSummary",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                        Surface(
                            color = palette.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = profile.stream,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showSwitchGroupDialog = true },
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_change_stream_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSyncing) "Syncing..." else "Change Stream",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = { viewModel.navigateTo(AppScreen.TIMETABLE) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_open_timetable_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "View Timetable",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. Greeting Banner
        item(key = "greeting") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                shape = RoundedCornerShape(20.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.linearGradient(listOf(palette.cardBorder, Color.Transparent))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = greetingMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        // 3. Today's Overview Grid
        item(key = "overview") {
            Text(
                text = "Today's Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewStatCard("Lectures", "$lecturesCount", "📖", Modifier.weight(1f))
                OverviewStatCard("Tut / Lab", "$tutorialsCount", "🎓", Modifier.weight(1f))
                OverviewStatCard("Tasks", "$pendingRemindersCount", "📋", Modifier.weight(1f))
                OverviewStatCard("Done", "$doneCount", "✅", Modifier.weight(1f))
            }
        }

        // 4. Smart Hero Card (Live/Upcoming OR Supportive End-of-Day Card with Cute Looping Animation)
        item(key = "next_up") {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = palette.primaryContainer.copy(alpha = 0.9f)
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_next_up")
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    when (val state = heroState) {
                        is HeroScheduleState.UpcomingOrActive -> {
                            val currentNext = state.item
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = if (state.isLiveNow) Color(0xFF00B894) else palette.primary,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = if (state.isLiveNow) "IN PROGRESS NOW" else "NEXT UP",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = currentNext.type,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onPrimaryContainer
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = currentNext.courseName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.onPrimaryContainer
                            )
                            if (currentNext.courseCode.isNotBlank() && !currentNext.courseCode.equals(currentNext.courseName, ignoreCase = true)) {
                                Text(
                                    text = currentNext.courseCode,
                                    fontSize = 13.sp,
                                    color = palette.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = palette.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${currentNext.startTime} – ${currentNext.endTime}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.onPrimaryContainer
                                    )
                                }

                                if (currentNext.room.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Place,
                                            contentDescription = null,
                                            tint = palette.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = currentNext.room,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            if (currentNext.lecturer.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Lecturer: ${currentNext.lecturer}",
                                    fontSize = 12.sp,
                                    color = palette.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        is HeroScheduleState.AllDoneForToday -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = Color(0xFF00B894),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "ALL DONE FOR TODAY 🎉",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Well done today, $displayName!",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onPrimaryContainer
                                    )
                                    Text(
                                        text = "You wrapped up all ${state.completedTodayCount} scheduled ${if (state.completedTodayCount == 1) "session" else "sessions"} for today. Rest well or jot down a quick lecture check-in below.",
                                        fontSize = 13.sp,
                                        color = palette.onPrimaryContainer.copy(alpha = 0.85f),
                                        lineHeight = 18.sp,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                EndOfDayCompanion(
                                    reducedMotion = profile.reducedMotion,
                                    size = 88.dp
                                )
                            }

                            state.nextDayFirstClass?.let { nextUp ->
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    color = palette.cardBackground.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Next scheduled: ${state.nextScheduledDayName} at ${nextUp.startTime} • ${nextUp.courseName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        is HeroScheduleState.NoClassesToday -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = palette.primary,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "FREE DAY ✨",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No Classes Scheduled Today 🌸",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Great opportunity to catch up on personal study or recharge.",
                                        fontSize = 13.sp,
                                        color = palette.onPrimaryContainer.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                EndOfDayCompanion(
                                    reducedMotion = profile.reducedMotion,
                                    size = 76.dp
                                )
                            }
                            state.nextDayFirstClass?.let { nextUp ->
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    color = palette.cardBackground.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Up next: ${state.nextScheduledDayName} at ${nextUp.startTime} • ${nextUp.courseName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Quick Actions 3x3 Grid (all app sections neatly accessible from Home)
        item(key = "quick_actions") {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionButton(
                        icon = "📅",
                        title = "Timetable",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_timetable")
                    ) { viewModel.navigateTo(AppScreen.TIMETABLE) }
                    QuickActionButton(
                        icon = "🎒",
                        title = "Preparation",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_preparation")
                    ) { viewModel.navigateTo(AppScreen.PREPARATION) }
                    QuickActionButton(
                        icon = "🔔",
                        title = "Reminders",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_reminders")
                    ) { viewModel.navigateTo(AppScreen.REMINDERS) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionButton(
                        icon = "⏰",
                        title = "Routine",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_routine")
                    ) { viewModel.navigateTo(AppScreen.ROUTINE) }
                    QuickActionButton(
                        icon = "📆",
                        title = "Calendar",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_calendar")
                    ) { viewModel.navigateTo(AppScreen.CALENDAR) }
                    QuickActionButton(
                        icon = "📈",
                        title = "Progress",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_progress")
                    ) { viewModel.navigateTo(AppScreen.PROGRESS) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionButton(
                        icon = "🎨",
                        title = "Personalise",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_personalisation")
                    ) { viewModel.navigateTo(AppScreen.PERSONALISATION) }
                    QuickActionButton(
                        icon = "⚙️",
                        title = "Settings",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_settings")
                    ) { viewModel.navigateTo(AppScreen.SETTINGS) }
                    QuickActionButton(
                        icon = "🏛️",
                        title = "Free Venues",
                        badgeText = "SOON",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_free_venues")
                    ) { showFreeVenuesDialog = true }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppUpdatesQuickActionCard(
                        hasUpdateAvailable = hasAppUpdateAvailable,
                        modifier = Modifier.weight(1f),
                        onClick = { showAppUpdatesDialog = true }
                    )
                    ReportErrorQuickActionCard(
                        profile = profile,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6. Today's Academic Timeline Header
        item(key = "timeline_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Today's Timeline",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                TextButton(onClick = { viewModel.navigateTo(AppScreen.TIMETABLE) }) {
                    Text("View Full Week", color = palette.primary, fontSize = 13.sp)
                }
            }
        }

        if (todayTimetables.isEmpty()) {
            item(key = "empty_timeline") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No university classes on the schedule for today. Enjoy your day! 🌸",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        } else {
            items(todayTimetables, key = { it.id }) { item ->
                ClassTimelineCard(
                    item = item,
                    isEnded = item.endTime <= currentTimeStr,
                    onCheckPreparation = { viewModel.navigateTo(AppScreen.PREPARATION) },
                    onCheckIn = {
                        viewModel.openLectureCheckIn(
                            courseCode = item.courseCode,
                            courseName = item.courseName,
                            sessionType = item.type
                        )
                    }
                )
            }
        }

        // 7. One-Tap WhatsApp Developer Contact Footer
        item(key = "developer_footer") {
            DeveloperContactCard()
        }
    }

    if (showSwitchGroupDialog) {
        var selection by remember(profile, programs) {
            mutableStateOf(resolveSelectionFromProfile(programs, profile))
        }

        AlertDialog(
            onDismissRequest = { showSwitchGroupDialog = false },
            title = {
                Text("Switch Academic Programme", fontWeight = FontWeight.Bold, color = palette.textPrimary)
            },
            text = {
                Box(modifier = Modifier.heightIn(max = 420.dp)) {
                    CascadingProgramSelector(
                        programs = programs,
                        selection = selection,
                        onSelectionChange = { selection = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.switchProgramSelection(
                            university = selection.university,
                            campus = selection.campus,
                            course = selection.course,
                            yearLevel = selection.yearLevel,
                            newStream = selection.stream,
                            newGroup = selection.groupName
                        )
                        showSwitchGroupDialog = false
                        viewModel.navigateTo(AppScreen.TIMETABLE)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Switch & View", color = Color.White)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showSwitchGroupDialog = false }) {
                        Text("Cancel", color = palette.textSecondary)
                    }
                    TextButton(
                        onClick = {
                            viewModel.switchProgramSelection(
                                university = selection.university,
                                campus = selection.campus,
                                course = selection.course,
                                yearLevel = selection.yearLevel,
                                newStream = selection.stream,
                                newGroup = selection.groupName
                            )
                            showSwitchGroupDialog = false
                        }
                    ) {
                        Text("Apply", color = palette.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                Text("Sign Out", fontWeight = FontWeight.Bold, color = palette.textPrimary)
            },
            text = {
                val accountLabel = profile.phoneNumber.ifBlank { profile.email }.ifBlank { "your account" }
                Text(
                    text = "Are you sure you want to sign out of $accountLabel?",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        viewModel.signOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD63031))
                ) {
                    Text("Sign Out", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    if (showNewsSheet) {
        CampusNewsBottomSheet(
            announcements = announcements,
            todayClasses = todayTimetables,
            currentTimeStr = currentTimeStr,
            streamName = profile.stream,
            onDismiss = { showNewsSheet = false }
        )
    }

    if (showFreeVenuesDialog) {
        FreeVenuesComingSoonDialog(
            onDismiss = { showFreeVenuesDialog = false }
        )
    }

    if (showAppUpdatesDialog) {
        AppUpdatesDialog(
            releases = appReleases,
            availableUpdate = latestUpdateCandidate ?: availableUpdate,
            isChecking = isSyncing,
            onCheckNow = { viewModel.checkForUpdates(manual = true) },
            onDismiss = { showAppUpdatesDialog = false }
        )
    }
}

@Composable
private fun OverviewStatCard(
    title: String,
    count: String,
    icon: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.heightIn(min = 96.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp)
        ) {
            Text(text = icon, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: String,
    title: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
        shape = RoundedCornerShape(16.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(
                listOf(palette.cardBorder.copy(alpha = 0.35f), palette.cardBorder.copy(alpha = 0.15f))
            )
        ),
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (badgeText != null) {
                Surface(
                    color = palette.primary.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 10.dp, horizontal = 6.dp)
            ) {
                Text(text = icon, fontSize = 22.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ClassTimelineCard(
    item: TimetableItem,
    isEnded: Boolean,
    onCheckPreparation: () -> Unit,
    onCheckIn: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.primary.copy(alpha = 0.15f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = item.startTime,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.primary
                )
                Text(
                    text = item.endTime,
                    fontSize = 11.sp,
                    color = palette.textSecondary
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.courseName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (
                            item.type.equals("Tutorial", ignoreCase = true) ||
                            item.type.equals("Seminar", ignoreCase = true)
                        ) Color(0xFF0984E3) else Color(0xFF6C5CE7),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.type,
                            fontSize = 10.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                val metaLine = listOfNotNull(
                    item.room.takeIf { it.isNotBlank() }?.let { "Room $it" },
                    item.lecturer.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (metaLine.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = metaLine,
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
            }

            if (isEnded) {
                IconButton(onClick = onCheckIn) {
                    Icon(
                        imageVector = Icons.Default.RateReview,
                        contentDescription = "How was the lecture?",
                        tint = Color(0xFF00B894)
                    )
                }
            }

            IconButton(onClick = onCheckPreparation) {
                Icon(
                    imageVector = Icons.Default.CheckCircleOutline,
                    contentDescription = "Preparation",
                    tint = palette.primary
                )
            }
        }
    }
}
