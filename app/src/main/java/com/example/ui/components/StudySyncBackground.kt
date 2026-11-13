package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.UserProfile
import com.example.ui.theme.LocalTimeThemePalette
import com.example.ui.theme.TimeCategory
import java.io.File
import kotlin.random.Random

@Composable
fun StudySyncBackground(
    profile: UserProfile,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalTimeThemePalette.current
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize()) {
        val customBg = profile.customBackgroundUri
        if (!customBg.isNullOrEmpty()) {
            val bgFile = remember(customBg) { File(customBg) }
            val colorFilter = remember(profile.backgroundBrightness) {
                ColorFilter.colorMatrix(
                    ColorMatrix().apply {
                        setToScale(
                            profile.backgroundBrightness,
                            profile.backgroundBrightness,
                            profile.backgroundBrightness,
                            1f
                        )
                    }
                )
            }
            val blurModifier = if (profile.backgroundBlur > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(profile.backgroundBlur.dp)
            } else {
                Modifier
            }

            when {
                customBg == "bg_twilight_campus" -> {
                    Image(
                        painter = painterResource(id = R.drawable.bg_twilight_campus),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize().then(blurModifier)
                    )
                }
                customBg == "bg_morning_sunrise" -> {
                    Image(
                        painter = painterResource(id = R.drawable.bg_morning_sunrise),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize().then(blurModifier)
                    )
                }
                bgFile.exists() -> {
                    val request = remember(bgFile.absolutePath) {
                        ImageRequest.Builder(context)
                            .data(bgFile)
                            .crossfade(false)
                            .size(1080, 1920)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = "Custom Background",
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize().then(blurModifier)
                    )
                }
                else -> {
                    AtmosphericGradientBackground(
                        gradientBrush = palette.gradientBrush,
                        category = palette.category,
                        reducedMotion = profile.reducedMotion
                    )
                }
            }
        } else {
            AtmosphericGradientBackground(
                gradientBrush = palette.gradientBrush,
                category = palette.category,
                reducedMotion = profile.reducedMotion
            )
        }

        // Single-pass legibility scrim
        val scrimColor = remember(customBg, palette.isDark) {
            val alpha = if (customBg.isNullOrEmpty()) {
                if (palette.isDark) 0.30f else 0.12f
            } else {
                if (palette.isDark) 0.60f else 0.42f
            }
            if (palette.isDark) Color.Black.copy(alpha = alpha)
            else Color.White.copy(alpha = alpha)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
        )

        content()
    }
}

@Composable
private fun AtmosphericGradientBackground(
    gradientBrush: Brush,
    category: TimeCategory,
    reducedMotion: Boolean
) {
    val stars = remember {
        val rng = Random(42)
        List(32) {
            Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat() * 2f + 1.2f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
            .drawWithCache {
                val isNightOrDawn = category == TimeCategory.NIGHT || category == TimeCategory.DAWN
                val sunBrush = if (!isNightOrDawn) {
                    Brush.radialGradient(
                        colors = listOf(Color(0x33FFEAA7), Color(0x0EFFD3B6), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.65f
                    )
                } else null

                onDrawBehind {
                    if (!reducedMotion) {
                        if (isNightOrDawn) {
                            val w = size.width
                            val h = size.height * 0.55f
                            stars.forEach { (rx, ry, r) ->
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.65f),
                                    radius = r,
                                    center = Offset(rx * w, ry * h)
                                )
                            }
                        } else if (sunBrush != null) {
                            drawCircle(
                                brush = sunBrush,
                                radius = size.width * 0.65f,
                                center = Offset(size.width * 0.85f, size.height * 0.12f)
                            )
                        }
                    }
                }
            }
    )
}
