package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppScreen
import com.example.ui.theme.LocalTimeThemePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudySyncBottomBar(
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    var showMoreSheet by remember { mutableStateOf(false) }

    val mainTabs = listOf(
        AppScreen.DASHBOARD,
        AppScreen.TIMETABLE,
        AppScreen.PREPARATION,
        AppScreen.REMINDERS
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Surface(
            color = palette.cardBackground,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                mainTabs.forEach { screen ->
                    val isSelected = currentScreen == screen && !showMoreSheet
                    NavigationItem(
                        screen = screen,
                        isSelected = isSelected,
                        onClick = {
                            showMoreSheet = false
                            onNavigate(screen)
                        }
                    )
                }

                // "More" button
                val isMoreSelected = (currentScreen !in mainTabs) || showMoreSheet
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .testTag("nav_tab_more")
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showMoreSheet = !showMoreSheet }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isMoreSelected) palette.primary.copy(alpha = 0.25f)
                                else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⋯",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isMoreSelected) palette.primary else palette.textSecondary
                        )
                    }
                    Text(
                        text = "More",
                        fontSize = 11.sp,
                        fontWeight = if (isMoreSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isMoreSelected) palette.primary else palette.textSecondary
                    )
                }
            }
        }
    }

    // Modal Sheet for additional screens (Routine, Calendar, Progress, Personalisation, Settings)
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = palette.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Application Sections",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                val moreScreens = listOf(
                    AppScreen.ROUTINE to "Daily routine, sleep, devotion & habits",
                    AppScreen.CALENDAR to "Monthly & weekly academic view",
                    AppScreen.PROGRESS to "Attendance & academic stats",
                    AppScreen.PERSONALISATION to "Profile photo & custom background",
                    AppScreen.SETTINGS to "Automatic notifications & sound options"
                )

                moreScreens.forEach { (screen, desc) ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (currentScreen == screen) palette.primaryContainer
                            else palette.cardBackground
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showMoreSheet = false
                                onNavigate(screen)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = screen.icon,
                                fontSize = 24.sp,
                                modifier = Modifier.padding(end = 16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = screen.title,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = if (currentScreen == screen) palette.onPrimaryContainer
                                    else palette.textPrimary
                                )
                                Text(
                                    text = desc,
                                    fontSize = 12.sp,
                                    color = if (currentScreen == screen) palette.onPrimaryContainer.copy(alpha = 0.8f)
                                    else palette.textSecondary
                                )
                            }
                            if (currentScreen == screen) {
                                Text("✓", color = palette.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun NavigationItem(
    screen: AppScreen,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalTimeThemePalette.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .testTag("nav_tab_${screen.name.lowercase()}")
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) palette.primary.copy(alpha = 0.2f)
                    else Color.Transparent
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = screen.icon,
                fontSize = 18.sp
            )
        }
        Text(
            text = screen.title,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) palette.primary else palette.textSecondary
        )
    }
}
