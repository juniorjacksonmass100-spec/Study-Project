package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.i18n.LocalAppStrings
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.LocalTimeThemePalette
import java.io.File

@Composable
fun PersonalisationScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalTimeThemePalette.current
    val strings = LocalAppStrings.current
    val isSw = strings.languageCode == "sw"
    val context = LocalContext.current
    val profile by viewModel.userProfile.collectAsState()

    var activeTab by remember { mutableStateOf("Profile") } // "Profile" or "Background"
    var editableName by remember(profile.name) { mutableStateOf(profile.name) }
    var blurValue by remember(profile.backgroundBlur) { mutableFloatStateOf(profile.backgroundBlur) }
    var brightnessValue by remember(profile.backgroundBrightness) { mutableFloatStateOf(profile.backgroundBrightness) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setAvatarUri(uri)
        }
    }

    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setCustomBackground(uri)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenBackHeader(
                title = "${strings.personaliseTitle} 🎨",
                subtitle = strings.personaliseSubtitle,
                onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) }
            )
        }

        // Segmented Tabs: Profile vs Background
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Profile" to strings.personaliseTabProfile,
                    "Background" to strings.personaliseTabBackground
                ).forEach { (tabKey, tabLabel) ->
                    val isSelected = activeTab == tabKey
                    FilterChip(
                        selected = isSelected,
                        onClick = { activeTab = tabKey },
                        label = { Text(tabLabel, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (activeTab == "Profile") {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(CircleShape)
                                .border(3.dp, palette.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            val avatarPath = profile.avatarUri
                            val avatarFile = remember(avatarPath) { avatarPath?.let { File(it) } }
                            if (avatarFile != null && avatarFile.exists()) {
                                AsyncImage(
                                    model = remember(avatarFile.absolutePath, context) {
                                        ImageRequest.Builder(context)
                                            .data(avatarFile)
                                            .size(300, 300)
                                            .build()
                                    },
                                    contentDescription = strings.personaliseTabProfile,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.avatar_student),
                                    contentDescription = strings.personaliseTabProfile,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("button_change_photo")
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.personaliseChangePhoto, color = Color.White, maxLines = 1)
                            }

                            if (!profile.avatarUri.isNullOrEmpty()) {
                                OutlinedButton(
                                    onClick = { viewModel.removeAvatar() },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(strings.reset, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = strings.personaliseDisplayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = strings.personaliseDisplayNameSub,
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = editableName,
                                onValueChange = { editableName = it },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("input_edit_name")
                            )
                            Button(
                                onClick = { viewModel.updateName(editableName.trim()) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.save, color = Color.White)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = strings.personaliseWallpaperTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (isSw) {
                                "Chagua picha yoyote kutoka kwenye simu yako au tumia mandhari zilizopo."
                            } else {
                                "Select any picture from your gallery or choose pre-bundled aesthetic wallpapers."
                            },
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                        )

                        Button(
                            onClick = {
                                bgPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("button_upload_background")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.personaliseChooseGallery, color = Color.White)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = strings.personaliseBuiltinWallpapers,
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(90.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setBuiltinBackground("bg_twilight_campus") }
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.bg_twilight_campus),
                                    contentDescription = if (isSw) "Mandhari ya Jioni" else "Twilight Campus",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Card(
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(90.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setBuiltinBackground("bg_morning_sunrise") }
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.bg_morning_sunrise),
                                    contentDescription = if (isSw) "Mandhari ya Alfajiri" else "Morning Sunrise",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedButton(
                            onClick = { viewModel.resetBackgroundToDefault() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(strings.personaliseResetWallpaper)
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.cardBackground),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = if (isSw) "Marekebisho ya Mwonekano" else "Background Effects & Legibility",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.textPrimary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "${strings.personaliseBlurLabel}: ${blurValue.toInt()} dp",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                        Slider(
                            value = blurValue,
                            onValueChange = {
                                blurValue = it
                                viewModel.updateBackgroundEffects(blur = it, brightness = brightnessValue)
                            },
                            valueRange = 0f..20f,
                            steps = 20
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "${strings.personaliseBrightnessLabel}: ${(brightnessValue * 100).toInt()}%",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                        Slider(
                            value = brightnessValue,
                            onValueChange = {
                                brightnessValue = it
                                viewModel.updateBackgroundEffects(blur = blurValue, brightness = it)
                            },
                            valueRange = 0.4f..1.3f,
                            steps = 18
                        )
                    }
                }
            }
        }
    }
}
