package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AuthUiState
import com.example.ui.MainViewModel
import com.example.ui.components.CascadingProgramSelector
import com.example.ui.components.DeveloperContactCard
import com.example.ui.components.ProgramSelection
import com.example.ui.theme.LocalTimeThemePalette

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuthScreen(
    viewModel: MainViewModel,
    onRequestAdminPortal: () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val authState by viewModel.authUiState.collectAsState()
    val programs by viewModel.allPrograms.collectAsState()

    var isCreateAccountMode by remember { mutableStateOf(true) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var selection by remember {
        mutableStateOf(
            ProgramSelection(
                university = "IFM",
                campus = "Main Campus",
                course = "BEF",
                yearLevel = 2,
                stream = "BEF 2A",
                groupName = "G1"
            )
        )
    }

    var logoTapCount by remember { mutableIntStateOf(0) }

    val isLoading = authState is AuthUiState.Loading
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // App Emblem
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(palette.primary.copy(alpha = 0.2f))
                .border(2.dp, palette.primary, CircleShape)
                .clickable {
                    logoTapCount++
                    if (logoTapCount >= 5) {
                        logoTapCount = 0
                        onRequestAdminPortal()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_studysync),
                contentDescription = "Timetable Reminder",
                modifier = Modifier.size(66.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Timetable Reminder ✨",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Text(
            text = "Welcome — Born to Shine ✨",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.primary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = "Plan • Prepare • Achieve",
            fontSize = 13.sp,
            color = palette.textSecondary,
            modifier = Modifier.padding(top = 2.dp, bottom = 20.dp)
        )

        // Sign In / Create Account Toggle Card
        Card(
            colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceVariant.copy(alpha = 0.6f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabModifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    Box(
                        modifier = tabModifier
                            .background(if (!isCreateAccountMode) palette.primary else Color.Transparent)
                            .clickable(enabled = !isLoading) {
                                isCreateAccountMode = false
                                viewModel.clearAuthStatus()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sign In",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (!isCreateAccountMode) Color.White else palette.textPrimary
                        )
                    }
                    Box(
                        modifier = tabModifier
                            .background(if (isCreateAccountMode) palette.primary else Color.Transparent)
                            .clickable(enabled = !isLoading) {
                                isCreateAccountMode = true
                                viewModel.clearAuthStatus()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Create Account",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (isCreateAccountMode) Color.White else palette.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (isCreateAccountMode) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        placeholder = { Text("e.g. Junior Massawe") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_input_name")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    placeholder = { Text("name@example.com") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_input_email")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_input_password")
                )

                if (isCreateAccountMode) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Academic Programme",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    CascadingProgramSelector(
                        programs = programs,
                        selection = selection,
                        onSelectionChange = { selection = it },
                        enabled = !isLoading
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = palette.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val grpDesc = if (selection.groupName == "ALL") {
                            "all sessions"
                        } else {
                            "Group ${selection.groupName.removePrefix("G")} tutorials"
                        }
                        Text(
                            text = "Your ${selection.university} (${selection.campus}) • ${selection.stream} lectures & $grpDesc will be configured automatically.",
                            fontSize = 12.sp,
                            color = palette.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                // Status / Error / Info Feedback (never exposes backend provider names)
                when (val state = authState) {
                    is AuthUiState.Error -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = Color(0xFFFF7675).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.message,
                                fontSize = 12.sp,
                                color = Color(0xFFD63031),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is AuthUiState.Info -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = palette.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.message,
                                fontSize = 12.sp,
                                color = palette.onPrimaryContainer,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is AuthUiState.Loading -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = palette.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = state.message,
                                fontSize = 13.sp,
                                color = palette.textPrimary
                            )
                        }
                    }
                    AuthUiState.Idle -> Unit
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (isCreateAccountMode) {
                            viewModel.signUp(
                                fullName = fullName,
                                email = email,
                                password = password,
                                university = selection.university,
                                campus = selection.campus,
                                course = selection.course,
                                yearLevel = selection.yearLevel,
                                stream = selection.stream,
                                groupName = selection.groupName
                            )
                        } else {
                            viewModel.signIn(email = email, password = password)
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_submit_button")
                ) {
                    Text(
                        text = if (isCreateAccountMode) "Create Account & Setup Schedule" else "Sign In",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Developer Contact Card (tap opens WhatsApp 0695 119 136; long-press opens Admin Portal)
        DeveloperContactCard(onLongClick = onRequestAdminPortal)
    }
}
