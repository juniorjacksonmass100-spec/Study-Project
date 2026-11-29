package com.example.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AnnouncementEntity
import com.example.data.model.TimetableItem
import com.example.ui.theme.LocalTimeThemePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val STATUS_PREFS_NAME = "notification_status_prefs"
private const val KEY_TODAY_VIEWED_DATE = "today_classes_viewed_date"
private const val STORY_DURATION_MS = 6500L

@Immutable
data class StatusSlide(
    val id: String,
    val announcementId: String?,
    val badgeText: String,
    val title: String,
    val body: String,
    val metaLine: String,
    val secondaryMetaLine: String = "",
    val timestampLabel: String,
    val isViewed: Boolean,
    val isTodaySchedule: Boolean = false,
    val isAppUpdate: Boolean = false
)

@Immutable
data class StatusCategoryGroup(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val ringColors: List<Color>,
    val backdropColors: List<Color>,
    val slides: List<StatusSlide>
) {
    val unreadCount: Int get() = slides.count { !it.isViewed }
    val allViewed: Boolean get() = slides.isNotEmpty() && unreadCount == 0
}

@Composable
fun NotificationStatusStrip(
    announcements: List<AnnouncementEntity>,
    todayClasses: List<TimetableItem>,
    currentTimeStr: String,
    universityLabel: String,
    hasAppUpdateAvailable: Boolean,
    reducedMotion: Boolean,
    onMarkAnnouncementRead: (String) -> Unit,
    onOpenNewsSheet: () -> Unit,
    onOpenAppUpdates: () -> Unit,
    onOpenTimetable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(STATUS_PREFS_NAME, Context.MODE_PRIVATE)
    }
    val todayDateKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
    var todayClassesViewed by remember(todayDateKey) {
        mutableStateOf(prefs.getString(KEY_TODAY_VIEWED_DATE, "") == todayDateKey)
    }

    val categories = remember(
        announcements,
        todayClasses,
        currentTimeStr,
        universityLabel,
        todayClassesViewed
    ) {
        buildStatusCategories(
            announcements = announcements,
            todayClasses = todayClasses,
            currentTimeStr = currentTimeStr,
            universityLabel = universityLabel,
            todayClassesViewed = todayClassesViewed
        )
    }

    var activeCategoryIndex by remember { mutableIntStateOf(-1) }
    var activeAnchorCenter by remember { mutableStateOf<Offset?>(null) }
    val bubbleCenters = remember { mutableMapOf<String, Offset>() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("notification_status_strip"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Status Updates",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                val totalUnread = categories.sumOf { it.unreadCount }
                if (totalUnread > 0) {
                    Surface(
                        color = palette.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "$totalUnread new",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = "Tap to view",
                fontSize = 11.sp,
                color = palette.textSecondary
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(
                items = categories,
                key = { _, item -> item.id }
            ) { index, category ->
                StatusCategoryBubble(
                    category = category,
                    mutedRingColor = palette.textSecondary.copy(alpha = 0.28f),
                    cardBg = palette.cardBackground,
                    textColor = palette.textPrimary,
                    badgeBg = palette.primary,
                    onCenterMeasured = { center ->
                        bubbleCenters[category.id] = center
                    },
                    onClick = {
                        activeAnchorCenter = bubbleCenters[category.id]
                        activeCategoryIndex = index
                    }
                )
            }
        }
    }

    if (activeCategoryIndex in categories.indices) {
        StatusStoryViewerDialog(
            categories = categories,
            initialCategoryIndex = activeCategoryIndex,
            anchorCenter = activeAnchorCenter,
            hasAppUpdateAvailable = hasAppUpdateAvailable,
            reducedMotion = reducedMotion,
            onMarkSlideViewed = { slide ->
                if (slide.announcementId != null && !slide.isViewed) {
                    onMarkAnnouncementRead(slide.announcementId)
                } else if (slide.isTodaySchedule && !todayClassesViewed) {
                    todayClassesViewed = true
                    prefs.edit().putString(KEY_TODAY_VIEWED_DATE, todayDateKey).apply()
                }
            },
            onOpenNewsSheet = onOpenNewsSheet,
            onOpenAppUpdates = onOpenAppUpdates,
            onOpenTimetable = onOpenTimetable,
            onDismiss = {
                activeCategoryIndex = -1
            }
        )
    }
}

@Composable
private fun StatusCategoryBubble(
    category: StatusCategoryGroup,
    mutedRingColor: Color,
    cardBg: Color,
    textColor: Color,
    badgeBg: Color,
    onCenterMeasured: (Offset) -> Unit,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bubble_press_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .scale(pressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("status_bubble_${category.id}")
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .onGloballyPositioned { coords ->
                    val bounds = coords.boundsInWindow()
                    onCenterMeasured(bounds.center)
                },
            contentAlignment = Alignment.Center
        ) {
            // WhatsApp-style segmented status ring (one arc per slide; unviewed=gradient, viewed=muted)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 3.2.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = androidx.compose.ui.geometry.Size(
                    width = size.width - strokePx,
                    height = size.height - strokePx
                )
                val count = category.slides.size.coerceAtLeast(1)
                if (count == 1) {
                    val isUnviewed = !category.slides.first().isViewed
                    if (isUnviewed) {
                        drawArc(
                            brush = Brush.sweepGradient(category.ringColors),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    } else {
                        drawArc(
                            color = mutedRingColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                } else {
                    val gapDegrees = if (count <= 5) 11f else 8f
                    val step = 360f / count
                    val sweep = (step - gapDegrees).coerceAtLeast(10f)
                    val activeBrush = Brush.linearGradient(category.ringColors)
                    category.slides.forEachIndexed { idx, slide ->
                        val start = -90f + idx * step + gapDegrees / 2f
                        if (!slide.isViewed) {
                            drawArc(
                                brush = activeBrush,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        } else {
                            drawArc(
                                color = mutedRingColor,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }

            // Inner circle avatar/icon
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        if (!category.allViewed) {
                            Brush.linearGradient(category.ringColors)
                        } else {
                            Brush.linearGradient(listOf(cardBg, cardBg))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.label,
                    tint = if (!category.allViewed) Color.White else category.ringColors.first(),
                    modifier = Modifier.size(25.dp)
                )
            }

            // Unread counter pill on top-right edge
            if (category.unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(category.ringColors.first().takeIf { category.id == "urgent" } ?: badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = category.unreadCount.coerceAtMost(9).toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = category.label,
            fontSize = 11.sp,
            fontWeight = if (category.unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
            color = if (category.unreadCount > 0) textColor else textColor.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StatusStoryViewerDialog(
    categories: List<StatusCategoryGroup>,
    initialCategoryIndex: Int,
    anchorCenter: Offset?,
    hasAppUpdateAvailable: Boolean,
    reducedMotion: Boolean,
    onMarkSlideViewed: (StatusSlide) -> Unit,
    onOpenNewsSheet: () -> Unit,
    onOpenAppUpdates: () -> Unit,
    onOpenTimetable: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val scope = rememberCoroutineScope()
        val density = LocalDensity.current
        val dismissThresholdPx = with(density) { 130.dp.toPx() }
        val swipeHorizThresholdPx = with(density) { 75.dp.toPx() }

        var categoryIdx by remember {
            mutableIntStateOf(initialCategoryIndex.coerceIn(0, categories.lastIndex))
        }
        val currentCategory = categories[categoryIdx]

        // Start on the first unviewed slide in the tapped category (or index 0 if all viewed)
        var slideIdx by remember(categoryIdx) {
            mutableIntStateOf(
                currentCategory.slides.indexOfFirst { !it.isViewed }.let { if (it >= 0) it else 0 }
            )
        }
        val safeSlideIdx = slideIdx.coerceIn(0, currentCategory.slides.lastIndex)
        val currentSlide = currentCategory.slides[safeSlideIdx]

        var isPaused by remember { mutableStateOf(false) }
        var isClosing by remember { mutableStateOf(false) }
        var dragOffsetY by remember { mutableFloatStateOf(0f) }
        var dragOffsetX by remember { mutableFloatStateOf(0f) }

        val openProgress = remember { Animatable(0f) }
        val slideProgress = remember { Animatable(0f) }

        fun animateAndDismiss() {
            if (isClosing) return
            isClosing = true
            scope.launch {
                openProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (reducedMotion) 130 else 220,
                        easing = FastOutSlowInEasing
                    )
                )
                onDismiss()
            }
        }

        fun goNext() {
            if (safeSlideIdx < currentCategory.slides.lastIndex) {
                slideIdx = safeSlideIdx + 1
            } else if (categoryIdx < categories.lastIndex) {
                categoryIdx += 1
            } else {
                animateAndDismiss()
            }
        }

        fun goPrevious() {
            if (safeSlideIdx > 0) {
                slideIdx = safeSlideIdx - 1
            } else if (categoryIdx > 0) {
                val prevIdx = categoryIdx - 1
                categoryIdx = prevIdx
                slideIdx = categories[prevIdx].slides.lastIndex
            } else {
                scope.launch { slideProgress.snapTo(0f) }
            }
        }

        BackHandler(enabled = !isClosing) {
            animateAndDismiss()
        }

        // Smooth opening spring animation
        LaunchedEffect(Unit) {
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = if (reducedMotion) {
                    tween(durationMillis = 150)
                } else {
                    spring(
                        dampingRatio = 0.84f,
                        stiffness = 380f
                    )
                }
            )
        }

        // Persist viewed status offline as soon as a slide is displayed
        LaunchedEffect(currentCategory.id, currentSlide.id) {
            onMarkSlideViewed(currentSlide)
        }

        // Story timer with hold-to-pause support
        LaunchedEffect(categoryIdx, safeSlideIdx, isPaused, isClosing) {
            if (isClosing) return@LaunchedEffect
            slideProgress.snapTo(0f)
            val tickMs = 40L
            val step = tickMs.toFloat() / STORY_DURATION_MS.toFloat()
            while (isActive && slideProgress.value < 1f && !isClosing) {
                delay(tickMs)
                if (!isPaused && openProgress.value > 0.6f) {
                    val nextVal = (slideProgress.value + step).coerceAtMost(1f)
                    slideProgress.snapTo(nextVal)
                }
            }
            if (isActive && slideProgress.value >= 1f && !isPaused && !isClosing) {
                goNext()
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (0.94f * openProgress.value).coerceIn(0f, 1f)))
                .testTag("status_story_viewer")
        ) {
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            val originX = anchorCenter?.x?.let { (it / widthPx).coerceIn(0.08f, 0.92f) } ?: 0.5f
            val originY = anchorCenter?.y?.let { (it / heightPx).coerceIn(0.08f, 0.92f) } ?: 0.2f

            val p = openProgress.value.coerceIn(0f, 1f)
            val dragFactor = (1f - (dragOffsetY / (heightPx * 0.6f))).coerceIn(0.84f, 1f)
            val animatedScale = (0.18f + 0.82f * p) * dragFactor
            val animatedCorner = ((1f - p) * 56f + (dragOffsetY / dismissThresholdPx) * 28f).coerceAtLeast(0f).dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                    .graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale
                        alpha = p
                        transformOrigin = TransformOrigin(originX, originY)
                    }
                    .clip(RoundedCornerShape(animatedCorner))
                    .background(Brush.verticalGradient(currentCategory.backdropColors))
                    .pointerInput(categoryIdx, safeSlideIdx) {
                        detectTapGestures(
                            onPress = {
                                isPaused = true
                                try {
                                    awaitRelease()
                                } finally {
                                    isPaused = false
                                }
                            },
                            onTap = { tapOffset ->
                                if (tapOffset.x < size.width * 0.32f) {
                                    goPrevious()
                                } else {
                                    goNext()
                                }
                            }
                        )
                    }
                    .pointerInput(categoryIdx) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY > dismissThresholdPx) {
                                    animateAndDismiss()
                                } else {
                                    scope.launch {
                                        val resetAnim = Animatable(dragOffsetY)
                                        resetAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        ) {
                                            dragOffsetY = value
                                        }
                                    }
                                }
                            },
                            onDragCancel = { dragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                val next = dragOffsetY + dragAmount
                                dragOffsetY = next.coerceAtLeast(0f)
                            }
                        )
                    }
                    .pointerInput(categoryIdx, categories.size) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                when {
                                    dragOffsetX < -swipeHorizThresholdPx && categoryIdx < categories.lastIndex -> {
                                        categoryIdx += 1
                                    }
                                    dragOffsetX > swipeHorizThresholdPx && categoryIdx > 0 -> {
                                        categoryIdx -= 1
                                    }
                                }
                                dragOffsetX = 0f
                            },
                            onDragCancel = { dragOffsetX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                dragOffsetX += dragAmount
                            }
                        )
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .align(Alignment.Center)
                ) {
                    // Top Chrome (Segmented Progress + Header)
                    AnimatedVisibility(
                        visible = !isPaused,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // WhatsApp-style segmented progress bars
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                currentCategory.slides.forEachIndexed { idx, _ ->
                                    val barFill = when {
                                        idx < safeSlideIdx -> 1f
                                        idx == safeSlideIdx -> slideProgress.value
                                        else -> 0f
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color.White.copy(alpha = 0.28f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(barFill)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color.White)
                                        )
                                    }
                                }
                            }

                            // Category Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(currentCategory.ringColors)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = currentCategory.icon,
                                        contentDescription = currentCategory.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentCategory.label,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${currentSlide.timestampLabel} • ${safeSlideIdx + 1}/${currentCategory.slides.size}",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }

                                IconButton(
                                    onClick = { animateAndDismiss() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("status_viewer_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close Status",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Center Story Content Card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    color = currentCategory.ringColors.first(),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = currentSlide.badgeText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = currentSlide.title,
                                    fontSize = 23.sp,
                                    lineHeight = 29.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )

                                Text(
                                    text = currentSlide.body,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = Color.White.copy(alpha = 0.92f)
                                )

                                if (currentSlide.metaLine.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (currentSlide.isTodaySchedule) {
                                                Icons.Filled.MeetingRoom
                                            } else {
                                                Icons.Filled.Schedule
                                            },
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = currentSlide.metaLine,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }

                                if (currentSlide.secondaryMetaLine.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = currentSlide.secondaryMetaLine,
                                            fontSize = 13.sp,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action Footer
                    AnimatedVisibility(
                        visible = !isPaused,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            when {
                                currentSlide.isAppUpdate && hasAppUpdateAvailable -> {
                                    Button(
                                        onClick = {
                                            animateAndDismiss()
                                            onOpenAppUpdates()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = currentCategory.backdropColors.first()
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Text("Open App Updates", fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null
                                        )
                                    }
                                }
                                currentSlide.isTodaySchedule -> {
                                    Button(
                                        onClick = {
                                            animateAndDismiss()
                                            onOpenTimetable()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = currentCategory.backdropColors.first()
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Text("View Full Timetable", fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null
                                        )
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = {
                                            animateAndDismiss()
                                            onOpenNewsSheet()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White.copy(alpha = 0.18f),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("View All News & Details", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            Text(
                                text = "Tap edges to navigate • Hold to pause • Swipe down to close",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.65f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildStatusCategories(
    announcements: List<AnnouncementEntity>,
    todayClasses: List<TimetableItem>,
    currentTimeStr: String,
    universityLabel: String,
    todayClassesViewed: Boolean
): List<StatusCategoryGroup> {
    val dateFmt = SimpleDateFormat("EEE, d MMM • h:mm a", Locale.getDefault())
    fun formatTs(millis: Long): String = dateFmt.format(Date(millis))

    fun isUpdateNotice(ann: AnnouncementEntity): Boolean {
        val t = ann.title.lowercase()
        val id = ann.id.lowercase()
        val m = ann.message.lowercase()
        return id.startsWith("update_") ||
            t.contains("update") ||
            t.contains("v1.") ||
            m.contains("app updates")
    }

    val urgent = mutableListOf<AnnouncementEntity>()
    val updates = mutableListOf<AnnouncementEntity>()
    val universityNews = mutableListOf<AnnouncementEntity>()
    val generalNews = mutableListOf<AnnouncementEntity>()

    announcements.forEach { ann ->
        when {
            ann.priority.equals("URGENT", ignoreCase = true) -> urgent.add(ann)
            isUpdateNotice(ann) -> updates.add(ann)
            !ann.targetUniversity.equals("ALL", ignoreCase = true) ||
                !ann.targetStream.equals("ALL", ignoreCase = true) -> universityNews.add(ann)
            else -> generalNews.add(ann)
        }
    }

    fun AnnouncementEntity.toSlide(badge: String, isUpdate: Boolean = false): StatusSlide {
        val targetLabel = when {
            !targetStream.equals("ALL", true) -> targetStream
            !targetUniversity.equals("ALL", true) -> "$targetUniversity Students"
            else -> "All Universities"
        }
        return StatusSlide(
            id = "ann_$id",
            announcementId = id,
            badgeText = badge,
            title = title,
            body = message.ifBlank { title },
            metaLine = "Audience: $targetLabel",
            timestampLabel = formatTs(createdAtMillis),
            isViewed = isRead,
            isAppUpdate = isUpdate
        )
    }

    return buildList {
        if (urgent.isNotEmpty()) {
            add(
                StatusCategoryGroup(
                    id = "urgent",
                    label = "Urgent",
                    icon = Icons.Filled.Warning,
                    ringColors = listOf(Color(0xFFFF4757), Color(0xFFFF7F50)),
                    backdropColors = listOf(Color(0xFF8B1D24), Color(0xFF280F13)),
                    slides = urgent.map { it.toSlide("URGENT ALERT") }
                )
            )
        }

        if (updates.isNotEmpty()) {
            add(
                StatusCategoryGroup(
                    id = "updates",
                    label = "App Updates",
                    icon = Icons.Filled.SystemUpdate,
                    ringColors = listOf(Color(0xFF6C5CE7), Color(0xFFA29BFE)),
                    backdropColors = listOf(Color(0xFF2F2670), Color(0xFF151233)),
                    slides = updates.map { it.toSlide("APP UPDATE", isUpdate = true) }
                )
            )
        }

        if (universityNews.isNotEmpty()) {
            val uniShort = universityLabel.ifBlank { "Campus" }
            add(
                StatusCategoryGroup(
                    id = "university",
                    label = "$uniShort News",
                    icon = Icons.Filled.School,
                    ringColors = listOf(Color(0xFF00B894), Color(0xFF00CEC9)),
                    backdropColors = listOf(Color(0xFF0B5345), Color(0xFF092421)),
                    slides = universityNews.map { it.toSlide("$uniShort NOTICE") }
                )
            )
        }

        if (generalNews.isNotEmpty()) {
            add(
                StatusCategoryGroup(
                    id = "general",
                    label = "Campus News",
                    icon = Icons.Filled.Campaign,
                    ringColors = listOf(Color(0xFFFF9F43), Color(0xFFEE5A24)),
                    backdropColors = listOf(Color(0xFF6D3511), Color(0xFF231309)),
                    slides = generalNews.map { it.toSlide("CAMPUS NEWS") }
                )
            )
        }

        val todaySlides = if (todayClasses.isNotEmpty()) {
            todayClasses.take(8).map { session ->
                val stateLabel = when {
                    session.startTime <= currentTimeStr && currentTimeStr < session.endTime -> "LIVE NOW"
                    session.startTime > currentTimeStr -> "UPCOMING"
                    else -> "COMPLETED"
                }
                val codePrefix = session.courseCode.takeIf {
                    it.isNotBlank() && !it.equals(session.courseName, ignoreCase = true)
                }?.let { "$it • " } ?: ""
                StatusSlide(
                    id = "today_${session.id}_${session.startTime}",
                    announcementId = null,
                    badgeText = "$stateLabel • ${session.type.uppercase()}",
                    title = session.courseName,
                    body = "${codePrefix}${session.startTime} – ${session.endTime}",
                    metaLine = if (session.room.isNotBlank()) "Room: ${session.room}" else "Venue: TBA",
                    secondaryMetaLine = if (session.lecturer.isNotBlank()) "Lecturer: ${session.lecturer}" else "",
                    timestampLabel = "Today • ${session.startTime}",
                    isViewed = todayClassesViewed,
                    isTodaySchedule = true
                )
            }
        } else {
            listOf(
                StatusSlide(
                    id = "today_free",
                    announcementId = null,
                    badgeText = "TODAY'S SCHEDULE",
                    title = "No Classes Today",
                    body = "You have a free schedule today. Your offline timetable and announcements remain cached and ready anytime.",
                    metaLine = "Offline schedule active",
                    timestampLabel = "Today",
                    isViewed = todayClassesViewed,
                    isTodaySchedule = true
                )
            )
        }

        add(
            StatusCategoryGroup(
                id = "today",
                label = "Today",
                icon = Icons.Filled.EventAvailable,
                ringColors = listOf(Color(0xFF0984E3), Color(0xFF00CEC9)),
                backdropColors = listOf(Color(0xFF0C3E6E), Color(0xFF0B1A2B)),
                slides = todaySlides
            )
        )
    }
}
