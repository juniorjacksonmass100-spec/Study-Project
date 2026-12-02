package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.R
import com.example.data.HeroScheduleState
import com.example.data.ScheduleStateHelper
import com.example.data.model.TimetableItem
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.FocusUiState
import com.example.ui.MainViewModel
import com.example.ui.components.AppUpdatesDialog
import com.example.ui.components.AppUpdatesQuickActionCard
import com.example.ui.components.CampusNewsBottomSheet
import com.example.ui.components.CascadingProgramSelector
import com.example.ui.components.DeveloperContactCard
import com.example.ui.components.DeveloperSupportQuickActionCard
import com.example.ui.components.EndOfDayCompanion
import com.example.ui.components.FreeVenuesComingSoonDialog
import com.example.ui.components.NewsTickerBanner
import com.example.ui.components.ReportErrorQuickActionCard
import com.example.ui.components.StatusUpdatesCategoryDialog
import com.example.ui.components.StatusUpdatesQuickActionCard
import com.example.ui.components.rememberStatusUpdatesState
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
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"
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
    val focusState by viewModel.focusUiState.collectAsState()
    val activeUsersCount by viewModel.activeUsersCount.collectAsState()

    var showQuickActionsMenu by remember { mutableStateOf(false) }
    var showSwitchGroupDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showNewsSheet by remember { mutableStateOf(false) }
    var showFreeVenuesDialog by remember { mutableStateOf(false) }
    var showAppUpdatesDialog by remember { mutableStateOf(false) }
    var showStatusUpdatesDialog by remember { mutableStateOf(false) }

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

    val displayLocale = remember(strings.languageCode) {
        if (isSw) Locale("sw") else Locale.getDefault()
    }
    val timeFmt = remember(displayLocale) { SimpleDateFormat("h:mm a", displayLocale) }
    val dateFmt = remember(displayLocale) { SimpleDateFormat("EEE, d MMM yyyy", displayLocale) }
    val hhmmFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

    val now = remember(category) { Date() }
    val currentTimeStr = remember(now) { hhmmFmt.format(now) }
    val timeFormat = remember(now, timeFmt) { timeFmt.format(now) }
    val dateFormat = remember(now, dateFmt) { dateFmt.format(now) }

    val statusUpdatesState = rememberStatusUpdatesState(
        announcements = announcements,
        todayClasses = todayTimetables,
        currentTimeStr = currentTimeStr,
        universityLabel = profile.university,
        onMarkAnnouncementRead = { announcementId ->
            viewModel.markAnnouncementRead(announcementId)
        }
    )

    val heroState by remember(timetables, currentDayOfWeek, currentTimeStr) {
        derivedStateOf {
            ScheduleStateHelper.computeHeroState(
                allTimetables = timetables,
                currentDayOfWeek = currentDayOfWeek,
                currentTimeStr = currentTimeStr
            )
        }
    }

    val displayName = profile.name.ifBlank { strings.studentDefault }
    val groupSummary = if (profile.groupName == "ALL") {
        strings.all
    } else {
        strings.groupLabel(profile.groupName.removePrefix("G"))
    }
    val greetingMessage = remember(category, displayName, strings.languageCode) {
        TimeThemeEngine.getRandomGreeting(category, displayName, strings.languageCode)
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
        // 1. Personal Welcome Header with Three-Dots Quick Actions Menu + Sign Out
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
                            contentDescription = strings.navPersonalise,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.avatar_student),
                            contentDescription = strings.navPersonalise,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.helloUser(displayName, category.icon),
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

                // Three-Dots Quick Actions Shortcut Menu (replaces old bell button)
                Box {
                    IconButton(
                        onClick = { showQuickActionsMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.cardBackground)
                            .testTag("dashboard_more_actions_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = strings.quickActionsMenuDesc,
                            tint = palette.primary
                        )
                    }
                    if (statusUpdatesState.unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00B894))
                        )
                    }

                    DropdownMenu(
                        expanded = showQuickActionsMenu,
                        onDismissRequest = { showQuickActionsMenu = false },
                        modifier = Modifier
                            .background(palette.surface)
                            .widthIn(min = 220.dp)
                    ) {
                        QuickMenuItem(
                            emoji = "📢",
                            label = strings.navStatusUpdates,
                            badge = if (statusUpdatesState.unreadCount > 0) "${statusUpdatesState.unreadCount}" else null,
                            textColor = palette.textPrimary,
                            badgeColor = Color(0xFF00B894),
                            onClick = {
                                showQuickActionsMenu = false
                                showStatusUpdatesDialog = true
                            }
                        )
                        QuickMenuItem(
                            emoji = "🎯",
                            label = strings.navFocus,
                            badge = if (focusState.isRunning || focusState.isPaused) "LIVE" else null,
                            textColor = palette.textPrimary,
                            badgeColor = palette.primary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.FOCUS)
                            }
                        )
                        QuickMenuItem(
                            emoji = "📅",
                            label = strings.navTimetable,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.TIMETABLE)
                            }
                        )
                        QuickMenuItem(
                            emoji = "🎒",
                            label = strings.navPreparation,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.PREPARATION)
                            }
                        )
                        QuickMenuItem(
                            emoji = "🔔",
                            label = strings.navReminders,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.REMINDERS)
                            }
                        )
                        QuickMenuItem(
                            emoji = "⏰",
                            label = strings.navRoutine,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.ROUTINE)
                            }
                        )
                        QuickMenuItem(
                            emoji = "📆",
                            label = strings.navCalendar,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.CALENDAR)
                            }
                        )
                        QuickMenuItem(
                            emoji = "📈",
                            label = strings.navProgress,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.PROGRESS)
                            }
                        )
                        QuickMenuItem(
                            emoji = "🎨",
                            label = strings.navPersonalise,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.PERSONALISATION)
                            }
                        )
                        QuickMenuItem(
                            emoji = "⚙️",
                            label = strings.navSettings,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.SETTINGS)
                            }
                        )
                        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.25f))
                        QuickMenuItem(
                            emoji = if (hasAppUpdateAvailable) "🚀" else "✨",
                            label = strings.navAppUpdates,
                            badge = if (hasAppUpdateAvailable) strings.appUpdatesBadgeUpdate else null,
                            textColor = palette.textPrimary,
                            badgeColor = Color(0xFF00B894),
                            onClick = {
                                showQuickActionsMenu = false
                                showAppUpdatesDialog = true
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { showSignOutDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .testTag("dashboard_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = strings.signOutTitle,
                        tint = Color(0xFFD63031)
                    )
                }
            }
        }

        // 2. Slim News & Live Schedule Ticker Banner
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

        // 3. Quick Stream & Group Switcher + Timetable Access Bar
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
                                text = "${profile.university} • ${profile.campus} • ${strings.yearLabel(profile.yearLevel)}",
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
                                text = if (isSyncing) strings.syncingText else strings.changeStreamBtn,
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
                                text = strings.viewTimetableBtn,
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

        // 4. Greeting Banner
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

        // 5. Today's Overview Grid
        item(key = "overview") {
            Text(
                text = strings.todaysOverviewTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewStatCard(strings.statLectures, "$lecturesCount", "📖", Modifier.weight(1f))
                OverviewStatCard(strings.statTutLab, "$tutorialsCount", "🎓", Modifier.weight(1f))
                OverviewStatCard(strings.statTasks, "$pendingRemindersCount", "📋", Modifier.weight(1f))
                OverviewStatCard(strings.statDone, "$doneCount", "✅", Modifier.weight(1f))
            }
        }

        // 6. Smart Hero Card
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
                                        text = if (state.isLiveNow) strings.cardLiveNow else strings.cardNextUp,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = localizedSessionType(currentNext.type, strings),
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
                                    text = strings.lecturerPrefix(currentNext.lecturer),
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
                                            text = "${strings.cardAllDoneToday} 🎉",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = strings.wellDoneToday(displayName),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onPrimaryContainer
                                    )
                                    Text(
                                        text = strings.allDoneBody(state.completedTodayCount),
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
                                        text = strings.nextScheduledLine(
                                            localizedDayName(state.nextScheduledDayName.orEmpty(), strings),
                                            nextUp.startTime,
                                            nextUp.courseName
                                        ),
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
                                            text = strings.freeDayBadge,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = strings.freeDayHeadline,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onPrimaryContainer
                                    )
                                    Text(
                                        text = strings.freeDaySubBody,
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
                                        text = strings.upNextLine(
                                            localizedDayName(state.nextScheduledDayName.orEmpty(), strings),
                                            nextUp.startTime,
                                            nextUp.courseName
                                        ),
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

        // 7. Cute Animated Study Focus Mode Card (directly below Next Up / Hero Card)
        item(key = "study_focus_card") {
            StudyFocusDashboardCard(
                focusState = focusState,
                reducedMotion = profile.reducedMotion,
                onClick = { viewModel.navigateTo(AppScreen.FOCUS) }
            )
        }

        // 8. Quick Actions Grid (includes Status Updates card with unread badge & Focus Mode)
        item(key = "quick_actions") {
            Text(
                text = strings.quickActionsTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
             Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Row 1: Status, Focus, Timetable (3 cards)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusUpdatesQuickActionCard(
                        unreadCount = statusUpdatesState.unreadCount,
                        modifier = Modifier.weight(1f),
                        onClick = { showStatusUpdatesDialog = true }
                    )
                    QuickActionButton(
                        icon = "🎯",
                        title = strings.navFocus,
                        badgeText = if (focusState.isRunning || focusState.isPaused) "LIVE" else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_focus")
                    ) { viewModel.navigateTo(AppScreen.FOCUS) }
                    QuickActionButton(
                        icon = "📅",
                        title = strings.navTimetable,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_timetable")
                    ) { viewModel.navigateTo(AppScreen.TIMETABLE) }
                }
                // Row 2: Free Venue Finder, App Updates, Settings (3 cards)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FreeVenuesQuickActionCard(
                        activeUsersCount = activeUsersCount,
                        targetGoal = 400,
                        modifier = Modifier.weight(1f),
                        onClick = { showFreeVenuesDialog = true }
                    )
                    AppUpdatesQuickActionCard(
                        hasUpdateAvailable = hasAppUpdateAvailable,
                        modifier = Modifier.weight(1f),
                        onClick = { showAppUpdatesDialog = true }
                    )
                    QuickActionButton(
                        icon = "⚙️",
                        title = strings.navSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_settings")
                    ) { viewModel.navigateTo(AppScreen.SETTINGS) }
                }
                // Row 3: Report Error, Dev Support (2 remaining cards occupying space neatly 50/50)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportErrorQuickActionCard(
                        profile = profile,
                        modifier = Modifier.weight(1f)
                    )
                    DeveloperSupportQuickActionCard(
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 9. Today's Academic Timeline Header
        item(key = "timeline_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.todaysTimelineTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                TextButton(onClick = { viewModel.navigateTo(AppScreen.TIMETABLE) }) {
                    Text(strings.viewFullWeek, color = palette.primary, fontSize = 13.sp)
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
                            text = strings.emptyTimelineBody,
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

        // 10. One-Tap WhatsApp Developer Contact Footer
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
                Text(strings.switchProgrammeTitle, fontWeight = FontWeight.Bold, color = palette.textPrimary)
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
                    Text(strings.switchAndView, color = Color.White)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showSwitchGroupDialog = false }) {
                        Text(strings.cancel, color = palette.textSecondary)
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
                        Text(strings.applyLabel, color = palette.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                Text(strings.signOutTitle, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            },
            text = {
                val accountLabel = profile.phoneNumber.ifBlank { profile.email }.ifBlank { strings.studentDefault }
                Text(
                    text = strings.signOutConfirmBody(accountLabel),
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
                    Text(strings.signOutTitle, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(strings.cancel, color = palette.textSecondary)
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
            activeUsersCount = activeUsersCount,
            targetGoal = 400,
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

    if (showStatusUpdatesDialog) {
        StatusUpdatesCategoryDialog(
            state = statusUpdatesState,
            hasAppUpdateAvailable = hasAppUpdateAvailable,
            reducedMotion = profile.reducedMotion,
            onMarkAllAnnouncementsRead = { viewModel.markAllAnnouncementsRead() },
            onOpenNewsSheet = {
                showNewsSheet = true
                viewModel.markAllAnnouncementsRead()
            },
            onOpenAppUpdates = { showAppUpdatesDialog = true },
            onOpenTimetable = { viewModel.navigateTo(AppScreen.TIMETABLE) },
            onDismiss = { showStatusUpdatesDialog = false }
        )
    }
}

@Composable
private fun QuickMenuItem(
    emoji: String,
    label: String,
    textColor: Color,
    badge: String? = null,
    badgeColor: Color = Color(0xFF00B894),
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = emoji, fontSize = 16.sp)
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                if (badge != null) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        onClick = onClick
    )
}

@Composable
private fun StudyFocusDashboardCard(
    focusState: FocusUiState,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isActive = focusState.isRunning || focusState.isPaused

    val minsLeft = (focusState.remainingSeconds / 60).coerceAtLeast(0)
    val secsLeft = (focusState.remainingSeconds % 60).coerceAtLeast(0)
    val formattedRemaining = remember(minsLeft, secsLeft) {
        String.format(Locale.getDefault(), "%02d:%02d", minsLeft, secsLeft)
    }

    val pulseTransition = rememberInfiniteTransition(label = "focus_card_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (!reducedMotion && (focusState.isRunning || !isActive)) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "focus_emblem_scale"
    )

    val subtitleText = when {
        focusState.isRunning -> strings.studyFocusCardRunningSub(formattedRemaining)
        focusState.isPaused -> strings.studyFocusCardPausedSub(formattedRemaining)
        else -> strings.studyFocusCardIdleSub
    }
    val ctaText = when {
        focusState.isRunning -> strings.studyFocusOpenMode
        focusState.isPaused -> strings.studyFocusResumeNow
        else -> strings.studyFocusStartNow
    }
    val accentColor = if (focusState.isRunning) Color(0xFF00B894) else palette.primary

    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = 1.2.dp,
            color = accentColor.copy(alpha = if (isActive) 0.55f else 0.30f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_study_focus_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.14f),
                            palette.cardBackground,
                            palette.secondary.copy(alpha = 0.10f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(58.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.5.dp, accentColor.copy(alpha = 0.45f), CircleShape)
                ) {
                    if (isActive) {
                        Text(
                            text = formattedRemaining,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                    } else {
                        Text(text = "🎯", fontSize = 26.sp)
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.studyFocusCardTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.textPrimary
                        )
                        if (focusState.linkedCourseName.isNotBlank() && isActive) {
                            Surface(
                                color = accentColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = focusState.linkedCourseCode.ifBlank { focusState.linkedCourseName },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subtitleText,
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    color = accentColor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 40.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = ctaText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FreeVenuesQuickActionCard(
    activeUsersCount: Int,
    targetGoal: Int = 400,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val hasMetGoal = activeUsersCount >= targetGoal
    val badgeColor = if (hasMetGoal) Color(0xFF00B894) else palette.primary

    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
        shape = RoundedCornerShape(16.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(
                listOf(badgeColor.copy(alpha = 0.45f), badgeColor.copy(alpha = 0.2f))
            )
        ),
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("quick_action_free_venues")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = badgeColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
            ) {
                Text(
                    text = if (hasMetGoal) "GOAL MET" else "$activeUsersCount/$targetGoal",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 10.dp, horizontal = 6.dp)
            ) {
                Text(text = "🏛️", fontSize = 22.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (strings.languageCode == "sw") "Kumbi Huria" else "Free Venues",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
    val strings = LocalAppStrings.current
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
                            text = localizedSessionType(item.type, strings),
                            fontSize = 10.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                val metaLine = listOfNotNull(
                    item.room.takeIf { it.isNotBlank() }?.let { strings.roomPrefix(it) },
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
                        contentDescription = strings.notifActionRateClass,
                        tint = Color(0xFF00B894)
                    )
                }
            }

            IconButton(onClick = onCheckPreparation) {
                Icon(
                    imageVector = Icons.Default.CheckCircleOutline,
                    contentDescription = strings.navPreparation,
                    tint = palette.primary
                )
            }
        }
    }
}

private fun localizedSessionType(type: String, strings: AppStrings): String {
    return when {
        type.equals("Lecture", ignoreCase = true) || type.equals("Theory", ignoreCase = true) -> strings.typeLecture
        type.equals("Tutorial", ignoreCase = true) || type.equals("Seminar", ignoreCase = true) -> strings.typeTutorial
        type.contains("Practical", ignoreCase = true) -> strings.typePractical
        type.equals("Self Study", ignoreCase = true) -> strings.typeSelfStudy
        else -> type
    }
}

private fun localizedDayName(dayName: String, strings: AppStrings): String {
    return when (dayName.lowercase()) {
        "today" -> strings.today
        "tomorrow" -> strings.tomorrow
        "monday" -> strings.monday
        "tuesday" -> strings.tuesday
        "wednesday" -> strings.wednesday
        "thursday" -> strings.thursday
        "friday" -> strings.friday
        "saturday" -> strings.saturday
        "sunday" -> strings.sunday
        else -> dayName
    }
}
