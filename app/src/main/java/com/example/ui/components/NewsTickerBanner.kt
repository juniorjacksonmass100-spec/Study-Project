package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnnouncementEntity
import com.example.data.model.TimetableItem
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.LocalTimeThemePalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NewsTickerBanner(
    announcements: List<AnnouncementEntity>,
    todayClasses: List<TimetableItem>,
    currentTimeStr: String,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current

    val hasUrgent = announcements.any { it.priority.equals("URGENT", ignoreCase = true) }
    val hasUnread = announcements.any { !it.isRead }
    val hasLiveClass = todayClasses.any { it.startTime <= currentTimeStr && currentTimeStr < it.endTime }

    val badgeLabel = when {
        hasUrgent -> strings.urgentBadge
        announcements.isNotEmpty() -> strings.noticeBadge
        hasLiveClass -> strings.statusInProgress.uppercase()
        else -> strings.today.uppercase()
    }

    val badgeColor = when {
        hasUrgent -> Color(0xFFD63031)
        announcements.isNotEmpty() -> palette.primary
        hasLiveClass -> Color(0xFF00B894)
        else -> Color(0xFF0984E3)
    }

    val headlineSegments = remember(announcements, todayClasses, currentTimeStr, strings.languageCode) {
        buildList {
            announcements.forEach { ann ->
                val prefix = if (ann.priority.equals("URGENT", true)) strings.notifUrgentPrefix else ""
                val detail = if (ann.message.isNotBlank() && ann.message != ann.title) {
                    " — ${ann.message}"
                } else ""
                add("$prefix${ann.title}$detail")
            }
            todayClasses.forEach { session ->
                val statusTag = when {
                    session.startTime <= currentTimeStr && currentTimeStr < session.endTime -> strings.statusInProgress.uppercase()
                    session.startTime > currentTimeStr -> session.startTime
                    else -> "${strings.statusCompleted}: ${session.startTime}"
                }
                val roomPart = session.room.takeIf { it.isNotBlank() }?.let { " • ${strings.roomPrefix(it)}" } ?: ""
                add("$statusTag: ${session.courseName} (${session.type})$roomPart")
            }
            if (isEmpty()) {
                add(strings.tickerFreeDayLine)
            }
        }
    }

    val tickerLine = remember(headlineSegments) {
        headlineSegments.joinToString(separator = "   •   ")
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ticker_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    var reducedIndex by remember(headlineSegments) { mutableIntStateOf(0) }
    LaunchedEffect(reducedMotion, headlineSegments) {
        if (reducedMotion && headlineSegments.size > 1) {
            while (true) {
                delay(4000L)
                reducedIndex = (reducedIndex + 1) % headlineSegments.size
            }
        }
    }

    Surface(
        color = palette.cardBackground,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .border(
                width = if (hasUrgent || hasUnread) 1.3.dp else 1.dp,
                color = if (hasUrgent) badgeColor.copy(alpha = 0.65f) else palette.cardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("home_news_ticker_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Surface(
                color = badgeColor,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    if (hasUnread || hasUrgent || hasLiveClass) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(if (reducedMotion) 1f else dotAlpha)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = badgeLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (reducedMotion) {
                    AnimatedContent(
                        targetState = headlineSegments[reducedIndex.coerceIn(headlineSegments.indices)],
                        transitionSpec = {
                            fadeIn(tween(240)) togetherWith fadeOut(tween(240))
                        },
                        label = "reduced_ticker_text"
                    ) { line ->
                        Text(
                            text = line,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = tickerLine,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                velocity = 36.dp
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = strings.tickerTapToRead,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusNewsBottomSheet(
    announcements: List<AnnouncementEntity>,
    todayClasses: List<TimetableItem>,
    currentTimeStr: String,
    streamName: String,
    onDismiss: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val locale = if (strings.languageCode == "sw") Locale("sw", "TZ") else Locale.getDefault()
    val timeFmt = remember(strings.languageCode) { SimpleDateFormat("MMM d, HH:mm", locale) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = strings.campusNewsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "$streamName • ${strings.tapToViewUpdates}",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            if (announcements.isNotEmpty()) {
                item {
                    Text(
                        text = strings.adminAnnouncementsHeader,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary
                    )
                }
                items(announcements, key = { it.id }) { ann ->
                    val isUrgent = ann.priority.equals("URGENT", true)
                    Surface(
                        color = if (isUrgent) Color(0xFFD63031).copy(alpha = 0.12f)
                        else palette.cardBackground,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isUrgent) Color(0xFFD63031).copy(alpha = 0.45f) else palette.cardBorder,
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = if (isUrgent) Color(0xFFD63031) else palette.primary,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (isUrgent) strings.urgentBadge else strings.noticeBadge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = timeFmt.format(Date(ann.createdAtMillis)),
                                    fontSize = 11.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Text(
                                text = ann.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            if (ann.message.isNotBlank()) {
                                Text(
                                    text = ann.message,
                                    fontSize = 13.sp,
                                    color = palette.textSecondary,
                                    lineHeight = 19.sp
                                )
                            }
                            Text(
                                text = if (ann.targetStream == "ALL") strings.audienceAllStudents else strings.audienceStream(ann.targetStream),
                                fontSize = 11.sp,
                                color = palette.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        color = palette.cardBackground,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noAnnouncementsEmpty,
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.todaysLecturesHeader,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }

            if (todayClasses.isEmpty()) {
                item {
                    Surface(
                        color = palette.cardBackground,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.cardNoClassesToday,
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(todayClasses, key = { "feed_${it.id}" }) { session ->
                    val status = when {
                        session.startTime <= currentTimeStr && currentTimeStr < session.endTime -> strings.statusInProgress
                        session.startTime > currentTimeStr -> strings.statusUpcoming
                        else -> strings.statusCompleted
                    }
                    Surface(
                        color = palette.cardBackground,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (status == strings.statusCompleted) Icons.Default.EventAvailable else Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (status == strings.statusInProgress) Color(0xFF00B894) else palette.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${session.courseName} • ${session.type}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${session.startTime}–${session.endTime} • ${strings.roomPrefix(session.room)}",
                                    fontSize = 11.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Text(
                                text = status,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (status == strings.statusInProgress) Color(0xFF00B894) else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FreeVenuesComingSoonDialog(
    activeUsersCount: Int = 0,
    targetGoal: Int = 400,
    onDismiss: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"
    val context = LocalContext.current
    val hasMetGoal = activeUsersCount >= targetGoal
    val remainingToGoal = (targetGoal - activeUsersCount).coerceAtLeast(0)
    val progress = if (targetGoal > 0) (activeUsersCount.toFloat() / targetGoal.toFloat()).coerceIn(0f, 1f) else 0f

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = palette.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = "🏛️", fontSize = 28.sp)
                }
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isSw) "Kitafuta Kumbi Huria (IFM)" else "Free Venue Finder (IFM)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = if (isSw) "Jumuiya ya Wanafunzi IFM" else "IFM Student Community Goal",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardBackground,
                    border = BorderStroke(1.dp, palette.cardBorder.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isSw) "Wanafunzi Walio Hewani Hivi Sasa" else "Live Active Students In App",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "$activeUsersCount",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (hasMetGoal) Color(0xFF00B894) else palette.primary
                            )
                            Text(
                                text = " / $targetGoal",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (hasMetGoal) Color(0xFF00B894) else palette.primary,
                            trackColor = palette.primary.copy(alpha = 0.16f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (hasMetGoal) {
                                if (isSw) "🎯 Lengo la Wanafunzi 400+ Limetimia!" else "🎯 400+ Students Threshold Reached!"
                            } else {
                                if (isSw) "Bado wanafunzi $remainingToGoal kufikia lengo!" else "Only $remainingToGoal students remaining to unlock!"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasMetGoal) Color(0xFF00B894) else palette.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasMetGoal) Color(0xFF00B894).copy(alpha = 0.12f) else palette.primary.copy(alpha = 0.08f),
                    border = BorderStroke(
                        1.dp,
                        if (hasMetGoal) Color(0xFF00B894).copy(alpha = 0.3f) else palette.primary.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = if (hasMetGoal) "⏳" else "💡", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (hasMetGoal) {
                                if (isSw) {
                                    "Inasubiri idhini ya msimamizi (Waiting for Admin approval) ili kuanza kuonyesha kumbi zilizo wazi kwa wakati halisi."
                                } else {
                                    "Waiting for Admin approval to activate and publish verified real-time free lecture rooms & seminar halls."
                                }
                            } else {
                                if (isSw) {
                                    "Kipengele hiki kitafunguka kiotomatiki tukiwa na wanafunzi 400+ hewani. Waalike wenzako wa IFM wajiunge ili kionyeshwe mapema!"
                                } else {
                                    "Free Venue Finder goes live once we cross 400+ active students on campus. Invite your IFM classmates to speed up the unlock!"
                                }
                            },
                            fontSize = 12.sp,
                            color = palette.textPrimary,
                            lineHeight = 17.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isSw) "Idadi ya wanafunzi pekee ndiyo inayohesabiwa • Faragha na usalama 100%" else "Only verified student count is displayed • 100% private & secure",
                    fontSize = 10.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
            ) {
                Text(if (isSw) "Nimeelewa" else "Got It", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Join me on Timetable Reminder app! Once we hit 400+ active IFM students, the Free Venue Finder will go live to find empty lecture rooms: https://studysync.app"
                        )
                    }
                    try {
                        context.startActivity(Intent.createChooser(shareIntent, "Invite Classmates"))
                    } catch (_: Exception) {}
                }
            ) {
                Text(if (isSw) "Alika Wenzako 📲" else "Invite Classmates 📲", color = palette.primary)
            }
        }
    )
}
