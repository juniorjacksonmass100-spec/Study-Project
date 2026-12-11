package com.example.ui.screens

import android.content.Intent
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
import com.example.data.AppReleaseCatalog
import com.example.data.HeroScheduleState
import com.example.data.ScheduleStateHelper
import com.example.data.model.AssignmentEntity
import com.example.data.model.TimetableItem
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.FocusUiState
import com.example.ui.MainViewModel
import com.example.ui.components.AppUpdatesDialog
import com.example.ui.components.CampusNewsBottomSheet
import com.example.ui.components.CascadingProgramSelector
import com.example.ui.components.CompactStreakBar
import com.example.ui.components.DeveloperContactCard
import com.example.ui.components.EndOfDayCompanion
import com.example.data.FreeVenuesFinder
import com.example.ui.components.FreeVenuesDialog
import com.example.ui.components.NewsTickerBanner
import com.example.ui.components.ReportErrorDialog
import com.example.ui.components.StatusUpdatesCategoryDialog
import com.example.ui.components.StreakDetailsDialog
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
    val assignments by viewModel.allAssignments.collectAsState()
    val completedTodayIds by viewModel.todayCompletedSessionIds.collectAsState()
    val announcements by viewModel.activeAnnouncements.collectAsState()
    val category by viewModel.currentCategory.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()
    val appReleases by viewModel.appReleases.collectAsState()
    val latestUpdateCandidate by viewModel.latestUpdateCandidate.collectAsState()
    val availableUpdate by viewModel.availableUpdate.collectAsState()
    val focusState by viewModel.focusUiState.collectAsState()
    val appStreakState by viewModel.appStreakState.collectAsState()
    val latestStreakOutcome by viewModel.latestStreakOutcome.collectAsState()
    val openNewsSheetRequested by viewModel.openNewsSheetRequested.collectAsState()
    val ifmCampusTimetables by viewModel.ifmCampusTimetables.collectAsState()
    val isSyncingIfmVenues by viewModel.isSyncingIfmVenues.collectAsState()
    val isIfmUser = remember(profile.university) {
        FreeVenuesFinder.isSupportedForUniversity(profile.university)
    }

    var showQuickActionsMenu by remember { mutableStateOf(false) }
    var showSwitchGroupDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showNewsSheet by remember { mutableStateOf(false) }
    var showAppUpdatesDialog by remember { mutableStateOf(false) }
    var showStatusUpdatesDialog by remember { mutableStateOf(false) }
    var showStreakDetailsDialog by remember { mutableStateOf(false) }
    var showReportErrorDialog by remember { mutableStateOf(false) }
    var showFreeVenuesDialog by remember { mutableStateOf(false) }
    var assignmentQuickAddTarget by remember { mutableStateOf<TimetableItem?>(null) }

    val hasAppUpdateAvailable = remember(appReleases, latestUpdateCandidate, availableUpdate) {
        val newestRemoteCode = maxOf(
            latestUpdateCandidate?.latestAppVersion ?: 0,
            availableUpdate?.latestAppVersion ?: 0,
            appReleases.firstOrNull()?.versionCode ?: 0
        )
        newestRemoteCode > BuildConfig.VERSION_CODE
    }

    LaunchedEffect(openNewsSheetRequested) {
        if (openNewsSheetRequested) {
            showNewsSheet = true
            viewModel.markAllAnnouncementsRead()
            viewModel.consumeOpenNewsSheet()
        }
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
    val pendingAssignmentsCount by remember(assignments) {
        derivedStateOf { assignments.count { !it.isCompleted } }
    }
    val pendingTasksCount by remember(reminders, assignments) {
        derivedStateOf { reminders.count { !it.isCompleted } + assignments.count { !it.isCompleted } }
    }
    val doneCount by remember(todayTimetables, completedTodayIds) {
        derivedStateOf { todayTimetables.count { it.id in completedTodayIds } }
    }
    val upcomingOfficialTests by remember(assignments, category, profile.isTimetableSuspended, profile.officialTestsEnabled) {
        derivedStateOf {
            if (profile.isTimetableSuspended || !profile.officialTestsEnabled) {
                emptyList()
            } else {
                val cutoff = System.currentTimeMillis() - 2L * 3_600_000L
                assignments
                    .filter { it.officialKey.isNotBlank() && !it.isCompleted && it.dueDateTimeMillis >= cutoff }
                    .sortedBy { it.dueDateTimeMillis }
            }
        }
    }
    val nextOfficialTest = upcomingOfficialTests.firstOrNull()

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
                            emoji = "📝",
                            label = strings.navAssignments,
                            badge = if (pendingAssignmentsCount > 0) "$pendingAssignmentsCount" else null,
                            textColor = palette.textPrimary,
                            badgeColor = palette.primary,
                            onClick = {
                                showQuickActionsMenu = false
                                viewModel.navigateTo(AppScreen.ASSIGNMENTS)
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
                        if (isIfmUser) {
                            QuickMenuItem(
                                emoji = "🏛️",
                                label = strings.freeVenuesTitle,
                                badge = strings.comingSoonBadge,
                                textColor = palette.textPrimary,
                                badgeColor = Color(0xFF00B894),
                                onClick = {
                                    showQuickActionsMenu = false
                                    showFreeVenuesDialog = true
                                }
                            )
                        }
                        QuickMenuItem(
                            emoji = "📲",
                            label = strings.inviteClassmatesTitle,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                val shareText = AppReleaseCatalog.buildInviteShareText(profile.stream, isSw)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, strings.appName)
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, strings.inviteClassmatesTitle))
                            }
                        )
                        QuickMenuItem(
                            emoji = "🛠️",
                            label = strings.reportErrorCardLabel,
                            textColor = palette.textPrimary,
                            onClick = {
                                showQuickActionsMenu = false
                                showReportErrorDialog = true
                            }
                        )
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

        // 2b. Compact Animated Daily App Visit Streak Bar (tap to open full 7-day breakdown)
        item(key = "daily_app_streak") {
            CompactStreakBar(
                streakState = appStreakState,
                latestOutcome = latestStreakOutcome,
                reducedMotion = profile.reducedMotion,
                onClick = { showStreakDetailsDialog = true }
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

        // 3b. Remote Suspension / Technical Issue Notice Card (keeps offline custom items clear)
        if (profile.isTimetableSuspended) {
            item(key = "timetable_suspended_banner") {
                val warnColor = Color(0xFFE17055)
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, warnColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_timetable_suspended_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(warnColor.copy(alpha = 0.08f))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = strings.timetableSuspendedTitle,
                                tint = warnColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.timetableSuspendedTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = warnColor
                            )
                        }
                        Text(
                            text = profile.timetableSuspensionMessage.ifBlank { strings.timetableSuspendedDefaultBody },
                            fontSize = 12.sp,
                            color = palette.textPrimary,
                            lineHeight = 17.sp
                        )
                        Text(
                            text = strings.timetableSuspendedHint,
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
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
                OverviewStatCard(strings.statTasks, "$pendingTasksCount", "📋", Modifier.weight(1f))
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

        // 8. Compact Official Dec 12–21 IFM Test Countdown Banner (auto-hides when done/expired)
        if (nextOfficialTest != null) {
            item(key = "official_test_banner") {
                NextOfficialTestBanner(
                    test = nextOfficialTest,
                    totalRemaining = upcomingOfficialTests.size,
                    isSw = isSw,
                    onClick = { viewModel.openAssignmentsWithFilter("EXAM") }
                )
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
                val pendingForCourse = remember(assignments, item.courseCode, item.courseName) {
                    assignments.count { asg ->
                        !asg.isCompleted && (
                            (item.courseCode.isNotBlank() && asg.courseCode.equals(item.courseCode, ignoreCase = true)) ||
                                asg.courseName.equals(item.courseName, ignoreCase = true)
                            )
                    }
                }
                ClassTimelineCard(
                    item = item,
                    isEnded = item.endTime <= currentTimeStr,
                    isSessionCompleted = item.id in completedTodayIds,
                    pendingCourseAssignmentsCount = pendingForCourse,
                    onToggleDone = { viewModel.toggleSessionCompleted(item) },
                    onQuickAddAssignment = { assignmentQuickAddTarget = item }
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

    if (showStreakDetailsDialog) {
        StreakDetailsDialog(
            streakState = appStreakState,
            reducedMotion = profile.reducedMotion,
            onDismiss = { showStreakDetailsDialog = false }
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

    if (showReportErrorDialog) {
        ReportErrorDialog(
            profile = profile,
            onDismiss = { showReportErrorDialog = false }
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
            initialDayOfWeek = currentDayOfWeek,
            onDismiss = { showFreeVenuesDialog = false }
        )
    }

    assignmentQuickAddTarget?.let { target ->
        AddEditAssignmentDialog(
            viewModel = viewModel,
            timetables = timetables,
            initialCourseCode = target.courseCode,
            initialCourseName = target.courseName,
            initialLecturer = target.lecturer,
            onDismiss = { assignmentQuickAddTarget = null },
            onSave = { title, courseCode, courseName, lecturer, dueMillis, notes, n3d, n1d, n6h, n1h, nDue, sound, itemCategory, venue, n7d, n2h ->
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
                assignmentQuickAddTarget = null
            }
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
private fun NextOfficialTestBanner(
    test: AssignmentEntity,
    totalRemaining: Int,
    isSw: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val locale = remember(isSw) { if (isSw) Locale.forLanguageTag("sw-TZ") else Locale.getDefault() }
    val dateStr = remember(test.dueDateTimeMillis, locale) {
        SimpleDateFormat("EEE d MMM • HH:mm", locale).format(Date(test.dueDateTimeMillis))
    }
    val nowMillis = System.currentTimeMillis()
    val diff = test.dueDateTimeMillis - nowMillis
    val countdownLabel = remember(diff, strings) {
        when {
            diff < 0 -> strings.countdownToday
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
    val venueTokens = remember(test.venue) {
        test.venue.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
    val compactVenue = remember(venueTokens, strings) {
        when {
            venueTokens.isEmpty() -> ""
            venueTokens.size == 1 -> venueTokens.first()
            else -> strings.officialVenuesMore(venueTokens.first(), venueTokens.size - 1)
        }
    }
    val accent = Color(0xFFE17055)

    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_official_test_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.12f),
                            palette.cardBackground
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${strings.officialBadge} • ${strings.nextOfficialTestTitle}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = palette.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "⏱ $countdownLabel",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = listOf(test.courseCode, test.courseName)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" • "),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subParts = buildList {
                    add(dateStr)
                    if (compactVenue.isNotBlank()) add(compactVenue)
                    if (totalRemaining > 1) add("$totalRemaining ${strings.assignmentsFilterExams}")
                }
                Text(
                    text = subParts.joinToString(" • "),
                    fontSize = 11.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = strings.tapForTestsAndVenues,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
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
private fun ClassTimelineCard(
    item: TimetableItem,
    isEnded: Boolean,
    isSessionCompleted: Boolean,
    pendingCourseAssignmentsCount: Int,
    onToggleDone: () -> Unit,
    onQuickAddAssignment: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val doneGreen = Color(0xFF00B894)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSessionCompleted) {
                palette.cardBackground.copy(alpha = 0.85f)
            } else {
                palette.cardBackground
            }
        ),
        border = if (isSessionCompleted) BorderStroke(1.dp, doneGreen.copy(alpha = 0.45f)) else null,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_class_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                        .background(
                            if (isSessionCompleted) doneGreen.copy(alpha = 0.14f)
                            else palette.primary.copy(alpha = 0.15f)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.startTime,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (isSessionCompleted) doneGreen else palette.primary
                    )
                    Text(
                        text = item.endTime,
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.courseName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f, fill = false)
                        )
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
                        if (isSessionCompleted) {
                            Surface(
                                color = doneGreen.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "✓ ${strings.sessionCompletedBadge}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = doneGreen,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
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

                IconButton(
                    onClick = onToggleDone,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("session_done_toggle_${item.id}")
                ) {
                    Icon(
                        imageVector = if (isSessionCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = strings.sessionDoneToggle,
                        tint = if (isSessionCompleted) doneGreen else palette.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            if (isEnded) {
                HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.22f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onQuickAddAssignment)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("finished_class_assignment_toggle_${item.id}")
                ) {
                    Text(
                        text = if (pendingCourseAssignmentsCount > 0) {
                            "📝 ${strings.finishedPendingAssignmentsPrompt(pendingCourseAssignmentsCount)}"
                        } else {
                            "📝 ${strings.finishedAddAssignmentPrompt}"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = palette.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = strings.assignmentsAddButton,
                                tint = palette.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = strings.add,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary
                            )
                        }
                    }
                }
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
