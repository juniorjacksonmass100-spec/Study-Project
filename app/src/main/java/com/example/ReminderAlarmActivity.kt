package com.example

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundPlayer
import com.example.data.AppDatabase
import com.example.data.Repository
import com.example.i18n.LanguagePrefs
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.theme.StudySyncTheme
import com.example.ui.theme.TimeThemeEngine
import com.example.ui.theme.getThemePaletteForTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReminderAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenDisplay()

        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val message = intent.getStringExtra(EXTRA_MESSAGE).orEmpty()
        val category = intent.getStringExtra(EXTRA_CATEGORY).orEmpty()
        val priority = intent.getStringExtra(EXTRA_PRIORITY).orEmpty()

        val lang = LanguagePrefs.getLanguage(this)
        val strings = stringsFor(lang)
        val palette = getThemePaletteForTime(TimeThemeEngine.getCurrentCategory(), isDark = true)

        setContent {
            CompositionLocalProvider(LocalAppStrings provides strings) {
                StudySyncTheme(palette = palette) {
                    ReminderAlarmScreen(
                        title = title.ifBlank { strings.remindersTitle },
                        message = message,
                        category = category,
                        priority = priority,
                        onSnooze = { minutes ->
                            stopAlarmAndNotification(notificationId)
                            if (reminderId > 0L) {
                                CoroutineScope(Dispatchers.IO).launch {
                                    val repo = Repository(AppDatabase.getInstance(applicationContext).appDao(), applicationContext)
                                    repo.snoozeReminder(reminderId, minutes)
                                }
                            }
                            Toast.makeText(this, strings.alarmSnoozedToast(minutes), Toast.LENGTH_SHORT).show()
                            finish()
                        },
                        onStop = {
                            stopAlarmAndNotification(notificationId)
                            finish()
                        },
                        onDismissComplete = {
                            stopAlarmAndNotification(notificationId)
                            if (reminderId > 0L) {
                                CoroutineScope(Dispatchers.IO).launch {
                                    val repo = Repository(AppDatabase.getInstance(applicationContext).appDao(), applicationContext)
                                    repo.completeOrAdvanceReminder(reminderId)
                                }
                            }
                            finish()
                        }
                    )
                }
            }
        }
    }

    private fun configureLockScreenDisplay() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
    }

    private fun stopAlarmAndNotification(notificationId: Int) {
        SoundPlayer.stopAlarmLoop(applicationContext)
        if (notificationId != -1) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notificationId)
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "alarm_reminder_id"
        const val EXTRA_NOTIFICATION_ID = "alarm_notification_id"
        const val EXTRA_TITLE = "alarm_title"
        const val EXTRA_MESSAGE = "alarm_message"
        const val EXTRA_CATEGORY = "alarm_category"
        const val EXTRA_PRIORITY = "alarm_priority"
        const val EXTRA_SOUND_KEY = "alarm_sound_key"
    }
}

@Composable
private fun ReminderAlarmScreen(
    title: String,
    message: String,
    category: String,
    priority: String,
    onSnooze: (Int) -> Unit,
    onStop: () -> Unit,
    onDismissComplete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val infiniteTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val timeText = remember {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF100E24)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF281B4A),
                            Color(0xFF131129),
                            Color(0xFF0A0918)
                        )
                    )
                )
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Badge & Clock
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = Color(0xFF6C5CE7).copy(alpha = 0.28f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = strings.alarmScreenBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD6CCFF),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = timeText,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                // Center Pulsing Alarm Icon & Reminder Details
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(Color(0xFFFF6B81).copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF6B81)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = strings.alarmScreenBadge,
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    if (message.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFD5D2EA),
                            textAlign = TextAlign.Center
                        )
                    }

                    if (category.isNotBlank() || priority.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (category.isNotBlank()) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = category,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            if (priority.isNotBlank()) {
                                Surface(
                                    color = Color(0xFFFFB84D).copy(alpha = 0.24f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = priority,
                                        color = Color(0xFFFFD68A),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Snooze + Stop + Complete Controls
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            5 to strings.alarmSnooze5,
                            10 to strings.alarmSnooze10,
                            15 to strings.alarmSnooze15
                        ).forEach { (mins, label) ->
                            OutlinedButton(
                                onClick = { onSnooze(mins) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("alarm_snooze_${mins}m"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Snooze,
                                    contentDescription = label,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onStop,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("alarm_stop_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFF6B81),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.AlarmOff, contentDescription = strings.alarmStop)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.alarmStop, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onDismissComplete,
                            modifier = Modifier
                                .weight(1.15f)
                                .height(56.dp)
                                .testTag("alarm_dismiss_done_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF00B894),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = strings.alarmDismissDone)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.alarmDismissDone, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
