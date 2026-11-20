package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalTimeThemePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsAndPrivacySheet(
    showAcceptButton: Boolean,
    onAcceptAndClose: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PrivacyTip,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Terms & Privacy Conditions",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Timetable Reminder • Effective November 2026",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                item {
                    PolicySection(
                        title = "1. Academic Timetable Disclaimer",
                        body = "Schedules, venues, and lecturer assignments are synced from official published drafts for your convenience. Always check campus noticeboards and live in-app announcements for sudden venue or time changes."
                    )
                }
                item {
                    PolicySection(
                        title = "2. Phone Number & Legacy Email Accounts",
                        body = "New students register using their phone number and password solely to identify their account and sync timetables, preferences, and personal daily routines across devices. Previously registered students may continue signing in with their email address. Phone numbers are never sold or shared for marketing."
                    )
                }
                item {
                    PolicySection(
                        title = "3. Offline Cache & Cloud Synchronization",
                        body = "Your timetable, custom routines, reminders, and campus news banners are stored locally on your device for offline access and synced over encrypted HTTPS connections when you are online."
                    )
                }
                item {
                    PolicySection(
                        title = "4. Notifications & Exact Alarms",
                        body = "When enabled, local Android alarms and notifications alert you before lectures, tutorials, and personal routines. You can customize, mute, or adjust battery optimization preferences anytime inside Settings."
                    )
                }
                item {
                    PolicySection(
                        title = "5. Your Data Control",
                        body = "You own your custom routines, reminders, and lecture check-ins and can edit or delete them anytime inside the app. By creating an account, you agree to use the service responsibly and respect campus notice guidelines."
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("terms_close_button")
                ) {
                    Text("Close", color = palette.textPrimary)
                }
                if (showAcceptButton) {
                    Button(
                        onClick = onAcceptAndClose,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("terms_accept_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Accept & Close", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicySection(
    title: String,
    body: String
) {
    val palette = LocalTimeThemePalette.current
    Surface(
        color = palette.cardBackground,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primary
            )
            Text(
                text = body,
                fontSize = 12.sp,
                color = palette.textSecondary,
                lineHeight = 18.sp
            )
        }
    }
}
