package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.cloud.CloudAuthResult
import com.example.cloud.CloudSyncClient
import com.example.cloud.CloudTimetableRow
import com.example.data.CatalogTimetableEntry
import com.example.data.UniversityTimetablesCatalog
import com.example.ui.MainViewModel
import com.example.ui.theme.LocalTimeThemePalette
import kotlinx.coroutines.launch

private const val ADMIN_PIN = "2552"

@Composable
fun AdminPortalDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val profile by viewModel.userProfile.collectAsState()
    val scope = rememberCoroutineScope()

    var pinUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    var adminToken by remember(profile.accessToken, profile.role) {
        mutableStateOf(if (profile.role == "admin") profile.accessToken else "")
    }
    var adminEmail by remember { mutableStateOf(profile.email) }
    var adminPassword by remember { mutableStateOf("") }

    var selectedStream by remember { mutableStateOf("BEF 2A") }
    var selectedGroup by remember { mutableStateOf("ALL") }
    var cloudRows by remember { mutableStateOf<List<CloudTimetableRow>>(emptyList()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    // Add session fields
    var showAddRowForm by remember { mutableStateOf(false) }
    var newDay by remember { mutableIntStateOf(1) }
    var newStart by remember { mutableStateOf("09:00") }
    var newEnd by remember { mutableStateOf("11:00") }
    var newType by remember { mutableStateOf("Lecture") }
    var newCode by remember { mutableStateOf("AFU 07303") }
    var newName by remember { mutableStateOf("Corporate Finance") }
    var newRoom by remember { mutableStateOf("TH_L") }
    var newLecturer by remember { mutableStateOf("") }

    // Version bump & app release control
    var updateSummary by remember { mutableStateOf("Updated lecture rooms and tutorial slots") }
    var latestAppVersionText by remember { mutableStateOf(BuildConfig.VERSION_CODE.toString()) }
    var updateUrlText by remember { mutableStateOf("") }

    fun loadStreamRows() {
        if (adminToken.isBlank()) return
        scope.launch {
            isBusy = true
            cloudRows = CloudSyncClient.adminFetchStreamRows(selectedStream, adminToken)
            isBusy = false
        }
    }

    LaunchedEffect(pinUnlocked, adminToken, selectedStream) {
        if (pinUnlocked && adminToken.isNotBlank()) {
            loadStreamRows()
        }
    }

    if (!pinUnlocked) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text("Developer Access", fontWeight = FontWeight.Bold, color = palette.textPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter administrator PIN to continue.",
                        fontSize = 13.sp,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it
                            pinError = null
                        },
                        label = { Text("Access PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError != null) {
                        Text(pinError!!, color = Color(0xFFD63031), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput == ADMIN_PIN) {
                            pinUnlocked = true
                        } else {
                            pinError = "Incorrect PIN."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Unlock", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
        return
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
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Admin Timetable Portal",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Publish timetables & push updates to all users",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (statusMessage != null) {
                    Surface(
                        color = palette.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = statusMessage!!,
                            fontSize = 12.sp,
                            color = palette.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (adminToken.isBlank()) {
                    // Admin Account Sign-In
                    Card(
                        colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Sign in with your Admin account",
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            OutlinedTextField(
                                value = adminEmail,
                                onValueChange = { adminEmail = it },
                                label = { Text("Admin Email") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = adminPassword,
                                onValueChange = { adminPassword = it },
                                label = { Text("Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        when (val res = CloudSyncClient.signIn(adminEmail, adminPassword)) {
                                            is CloudAuthResult.Success -> {
                                                if (res.profile.role == "admin") {
                                                    adminToken = res.profile.accessToken
                                                    statusMessage = "Authenticated as Administrator."
                                                } else {
                                                    statusMessage = "Signed in, but this account does not have role='admin' in profiles."
                                                }
                                            }
                                            is CloudAuthResult.Error -> statusMessage = res.message
                                            is CloudAuthResult.EmailConfirmationRequired -> statusMessage = res.message
                                        }
                                        isBusy = false
                                    }
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isBusy) "Verifying..." else "Sign In as Admin", color = Color.White)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. One-tap Publish All 4 PDFs
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.primaryContainer.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Master Sync (BEF 2A, 2B, 2C, 2D)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = palette.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Uploads all 124 sessions across Streams A–D (Groups 1–4) and notifies users on next sync.",
                                        fontSize = 11.sp,
                                        color = palette.onPrimaryContainer.copy(alpha = 0.85f),
                                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                                    )
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                isBusy = true
                                                val result = CloudSyncClient.adminSeedAllFourStreams(adminToken)
                                                result.onSuccess { count ->
                                                    statusMessage = "Published $count sessions across BEF 2A–2D!"
                                                    loadStreamRows()
                                                }.onFailure { err ->
                                                    statusMessage = err.message ?: "Upload failed."
                                                }
                                                isBusy = false
                                            }
                                        },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isBusy) "Publishing..." else "Publish All 4 Streams to Cloud",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Push Update & App Version Control
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Push Schedule / App Update ($selectedStream)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary
                                    )
                                    OutlinedTextField(
                                        value = updateSummary,
                                        onValueChange = { updateSummary = it },
                                        label = { Text("Update Notification Message") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = latestAppVersionText,
                                            onValueChange = { latestAppVersionText = it },
                                            label = { Text("Latest APK Code") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = updateUrlText,
                                            onValueChange = { updateUrlText = it },
                                            label = { Text("APK / Play URL") },
                                            modifier = Modifier.weight(2f)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                isBusy = true
                                                val current = CloudSyncClient.fetchVersionInfo(selectedStream, adminToken)?.version ?: 0
                                                val appVer = latestAppVersionText.toIntOrNull() ?: BuildConfig.VERSION_CODE
                                                val res = CloudSyncClient.adminUpsertStreamVersion(
                                                    accessToken = adminToken,
                                                    stream = selectedStream,
                                                    newVersion = current + 1,
                                                    summary = updateSummary,
                                                    latestAppVersion = appVer,
                                                    updateUrl = updateUrlText.trim()
                                                )
                                                statusMessage = if (res.isSuccess) {
                                                    "Pushed v${current + 1} update to all $selectedStream devices!"
                                                } else {
                                                    res.exceptionOrNull()?.message ?: "Failed to push update."
                                                }
                                                isBusy = false
                                            }
                                        },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Bump $selectedStream Version & Sync All Apps", color = Color.White)
                                    }
                                }
                            }
                        }

                        // 3. Stream & Group Filter + Add Row Toggle
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UniversityTimetablesCatalog.STREAMS.forEach { s ->
                                    FilterChip(
                                        selected = selectedStream == s,
                                        onClick = { selectedStream = s },
                                        label = { Text(s, fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (listOf("ALL") + UniversityTimetablesCatalog.GROUPS).forEach { g ->
                                    FilterChip(
                                        selected = selectedGroup == g,
                                        onClick = { selectedGroup = g },
                                        label = { Text(g, fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Cloud Sessions ($selectedStream • $selectedGroup)",
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                TextButton(onClick = { showAddRowForm = !showAddRowForm }) {
                                    Text(if (showAddRowForm) "Hide Form" else "+ Add Session", color = palette.primary)
                                }
                            }
                        }

                        if (showAddRowForm) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = newCode,
                                                onValueChange = { newCode = it },
                                                label = { Text("Code") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = newName,
                                                onValueChange = { newName = it },
                                                label = { Text("Course") },
                                                modifier = Modifier.weight(2f)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = newStart,
                                                onValueChange = { newStart = it },
                                                label = { Text("Start") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = newEnd,
                                                onValueChange = { newEnd = it },
                                                label = { Text("End") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = newRoom,
                                                onValueChange = { newRoom = it },
                                                label = { Text("Room") },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = newDay.toString(),
                                                onValueChange = { newDay = it.toIntOrNull()?.coerceIn(1, 5) ?: 1 },
                                                label = { Text("Day 1-5") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = newLecturer,
                                                onValueChange = { newLecturer = it },
                                                label = { Text("Lecturer") },
                                                modifier = Modifier.weight(2f)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    isBusy = true
                                                    val res = CloudSyncClient.adminInsertTimetableRow(
                                                        accessToken = adminToken,
                                                        entry = CatalogTimetableEntry(
                                                            stream = selectedStream,
                                                            groupName = selectedGroup,
                                                            dayOfWeek = newDay,
                                                            startTime = newStart.trim(),
                                                            endTime = newEnd.trim(),
                                                            type = newType,
                                                            courseCode = newCode.trim(),
                                                            courseName = newName.trim(),
                                                            room = newRoom.trim(),
                                                            lecturer = newLecturer.trim(),
                                                            colorHex = "#6C5CE7"
                                                        )
                                                    )
                                                    if (res.isSuccess) {
                                                        statusMessage = "Session added to $selectedStream ($selectedGroup)."
                                                        showAddRowForm = false
                                                        loadStreamRows()
                                                    } else {
                                                        statusMessage = res.exceptionOrNull()?.message
                                                    }
                                                    isBusy = false
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Save Session to Cloud", color = Color.White)
                                        }
                                    }
                                }
                            }
                        }

                        val filtered = cloudRows.filter { it.groupName == selectedGroup }
                        items(filtered, key = { it.id }) { row ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Day ${row.dayOfWeek} • ${row.startTime}-${row.endTime} • ${row.type}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primary
                                        )
                                        Text(
                                            text = "${row.courseName} (${row.courseCode})",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Room: ${row.room} • ${row.lecturer}",
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                isBusy = true
                                                CloudSyncClient.adminDeleteTimetableRow(adminToken, row.id)
                                                loadStreamRows()
                                                isBusy = false
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFD63031))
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
